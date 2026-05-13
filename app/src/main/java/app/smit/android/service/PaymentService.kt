package app.smit.android.service

import android.app.Activity
import android.content.Context
import app.smit.android.BuildConfig
import com.android.billingclient.api.AcknowledgePurchaseParams
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.ConsumeParams
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.PurchasesUpdatedListener
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams
import com.android.billingclient.api.queryProductDetails
import com.android.billingclient.api.queryPurchasesAsync
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.functions.functions
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.serialization.Serializable
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume

/**
 * Google Play Billing 7 — SMIT 5 상품 (master spec §6).
 *
 * INAPP (consume — 1회 소모):
 *   - meetup_confirm_single     2,000원   약속 확정 unlock (1회)
 *   - meetup_confirm_pack       8,900원   약속 확정 unlock (5회)
 *   - safe_meetup_single        1,500원   안전 귀가 알림 (1회)
 *
 * SUBS (acknowledge — 월정액):
 *   - premium_recommend_monthly  9,900원/월   프리미엄 추천
 *   - priority_match_monthly    14,900원/월   우선 매칭 노출
 *
 * 검증 함수: `purchase-verify` Edge Function (Google Play Developer API server-side).
 */
@Singleton
class PaymentService @Inject constructor(
    @ApplicationContext private val context: Context,
    private val supabase: SupabaseClient,
    private val eventLogger: EventLogger,
) {

    @Serializable
    data class VerifyRequest(
        val purchaseToken: String,
        val productId: String,
        val type: String,
        val platform: String = "play",
    )

    @Serializable
    data class VerifyResponse(
        val valid: Boolean,
        val entitlement: String? = null,
    )

    sealed interface PurchaseEvent {
        data class Success(val productId: String, val entitlement: String?) : PurchaseEvent
        data class Failure(val message: String) : PurchaseEvent
        data object UserCanceled : PurchaseEvent
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _events = MutableSharedFlow<PurchaseEvent>(extraBufferCapacity = 4)
    val events: SharedFlow<PurchaseEvent> = _events.asSharedFlow()

    private val purchasesUpdatedListener = PurchasesUpdatedListener { result, purchases ->
        when (result.responseCode) {
            BillingClient.BillingResponseCode.OK -> {
                purchases?.forEach { purchase -> handlePurchase(purchase) }
            }
            BillingClient.BillingResponseCode.USER_CANCELED -> {
                _events.tryEmit(PurchaseEvent.UserCanceled)
            }
            else -> {
                _events.tryEmit(PurchaseEvent.Failure("Billing error: ${result.responseCode}"))
            }
        }
    }

    private val billingClient: BillingClient = BillingClient.newBuilder(context)
        .setListener(purchasesUpdatedListener)
        .enablePendingPurchases(
            PendingPurchasesParams.newBuilder().enableOneTimeProducts().build()
        )
        .build()

    suspend fun start(): Result<Unit> = runCatching {
        suspendCancellableCoroutine { cont ->
            billingClient.startConnection(object : BillingClientStateListener {
                override fun onBillingSetupFinished(result: BillingResult) {
                    if (cont.isActive) cont.resume(Unit)
                }
                override fun onBillingServiceDisconnected() { /* 자동 재연결 */ }
            })
        }
    }

    suspend fun queryProductDetails(
        productIds: List<String>,
        productType: String,
    ): Result<List<ProductDetails>> = runCatching {
        val params = QueryProductDetailsParams.newBuilder()
            .setProductList(
                productIds.map { id ->
                    QueryProductDetailsParams.Product.newBuilder()
                        .setProductId(id)
                        .setProductType(productType)
                        .build()
                }
            )
            .build()
        billingClient.queryProductDetails(params).productDetailsList.orEmpty()
    }

    suspend fun restorePurchases(): Result<List<String>> = runCatching {
        val restored = mutableListOf<String>()
        val subsResult = billingClient.queryPurchasesAsync(
            QueryPurchasesParams.newBuilder().setProductType(BillingClient.ProductType.SUBS).build()
        )
        val inappResult = billingClient.queryPurchasesAsync(
            QueryPurchasesParams.newBuilder().setProductType(BillingClient.ProductType.INAPP).build()
        )
        (subsResult.purchasesList + inappResult.purchasesList)
            .filter { it.purchaseState == Purchase.PurchaseState.PURCHASED }
            .forEach { purchase ->
                handlePurchase(purchase)
                purchase.products.firstOrNull()?.let { restored += it }
            }
        restored
    }

    fun launchPurchase(activity: Activity, productDetails: ProductDetails) {
        val offerToken = productDetails.subscriptionOfferDetails
            ?.firstOrNull()
            ?.offerToken
        val productDetailsParams = BillingFlowParams.ProductDetailsParams.newBuilder()
            .setProductDetails(productDetails)
            .apply { if (offerToken != null) setOfferToken(offerToken) }
            .build()
        val flowParams = BillingFlowParams.newBuilder()
            .setProductDetailsParamsList(listOf(productDetailsParams))
            .build()
        billingClient.launchBillingFlow(activity, flowParams)
    }

    private fun handlePurchase(purchase: Purchase) {
        if (purchase.purchaseState != Purchase.PurchaseState.PURCHASED) return
        val productId = purchase.products.firstOrNull() ?: return
        val isSubscription = SUBS_PRODUCT_IDS.contains(productId)
        val type = if (isSubscription) "subs" else "inapp"

        scope.launch {
            runCatching {
                supabase.functions.invoke(
                    function = BuildConfig.PURCHASE_VERIFY_FUNCTION,
                    body = VerifyRequest(
                        purchaseToken = purchase.purchaseToken,
                        productId = productId,
                        type = type,
                        platform = "play",
                    ),
                )
            }
            eventLogger.log(
                SmitEvent.PurchaseComplete,
                mapOf(
                    "product_id" to productId,
                    "price_krw" to (PRODUCT_PRICE_KRW[productId]?.toString() ?: "0"),
                    "platform" to "play",
                ),
            )
            if (isSubscription) {
                if (!purchase.isAcknowledged) {
                    val params = AcknowledgePurchaseParams.newBuilder()
                        .setPurchaseToken(purchase.purchaseToken)
                        .build()
                    billingClient.acknowledgePurchase(params) { }
                }
            } else {
                val params = ConsumeParams.newBuilder()
                    .setPurchaseToken(purchase.purchaseToken)
                    .build()
                billingClient.consumeAsync(params) { _, _ -> }
            }
            _events.tryEmit(PurchaseEvent.Success(productId, entitlement = null))
        }
    }

    companion object {
        /** master spec §6 — 5 상품 ID. */
        const val PRODUCT_MEETUP_CONFIRM_SINGLE = "meetup_confirm_single"
        const val PRODUCT_MEETUP_CONFIRM_PACK = "meetup_confirm_pack"
        const val PRODUCT_PREMIUM_RECOMMEND_MONTHLY = "premium_recommend_monthly"
        const val PRODUCT_SAFE_MEETUP_SINGLE = "safe_meetup_single"
        const val PRODUCT_PRIORITY_MATCH_MONTHLY = "priority_match_monthly"

        val INAPP_PRODUCT_IDS = listOf(
            PRODUCT_MEETUP_CONFIRM_SINGLE,
            PRODUCT_MEETUP_CONFIRM_PACK,
            PRODUCT_SAFE_MEETUP_SINGLE,
        )

        val SUBS_PRODUCT_IDS = listOf(
            PRODUCT_PREMIUM_RECOMMEND_MONTHLY,
            PRODUCT_PRIORITY_MATCH_MONTHLY,
        )

        val PRODUCT_PRICE_KRW = mapOf(
            PRODUCT_MEETUP_CONFIRM_SINGLE to 2_000,
            PRODUCT_MEETUP_CONFIRM_PACK to 8_900,
            PRODUCT_PREMIUM_RECOMMEND_MONTHLY to 9_900,
            PRODUCT_SAFE_MEETUP_SINGLE to 1_500,
            PRODUCT_PRIORITY_MATCH_MONTHLY to 14_900,
        )
    }
}
