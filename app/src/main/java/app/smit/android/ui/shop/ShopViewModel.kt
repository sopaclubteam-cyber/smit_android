package app.smit.android.ui.shop

import android.app.Activity
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.smit.android.service.PaymentService
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.ProductDetails
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ShopViewModel @Inject constructor(
    private val paymentService: PaymentService,
) : ViewModel() {

    data class ShopItem(
        val code: String,
        val title: String,
        val description: String,
        val priceKrw: Int,
        val recurring: Boolean = false,
    )

    sealed interface PurchaseState {
        data object Idle : PurchaseState
        data class Loading(val productId: String) : PurchaseState
        data class Success(val productId: String) : PurchaseState
        data class Failed(val message: String) : PurchaseState
    }

    data class UiState(
        val items: List<ShopItem> = SHOP_ITEMS,
        val productDetails: Map<String, ProductDetails> = emptyMap(),
        val balances: Map<String, Int> = emptyMap(),
        val premiumActive: Boolean = false,
        val priorityActive: Boolean = false,
        val loading: Boolean = true,
        val purchaseState: PurchaseState = PurchaseState.Idle,
        val notice: String? = null,
    )

    private val _state = MutableStateFlow(UiState())
    val state: StateFlow<UiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            paymentService.start()
            loadProducts()
        }
        paymentService.events.onEach { event ->
            when (event) {
                is PaymentService.PurchaseEvent.Success -> _state.value = _state.value.copy(purchaseState = PurchaseState.Success(event.productId))
                is PaymentService.PurchaseEvent.Failure -> _state.value = _state.value.copy(purchaseState = PurchaseState.Failed(event.message))
                PaymentService.PurchaseEvent.UserCanceled -> _state.value = _state.value.copy(purchaseState = PurchaseState.Idle)
            }
        }.launchIn(viewModelScope)
    }

    private suspend fun loadProducts() {
        val inapp = paymentService.queryProductDetails(PaymentService.INAPP_PRODUCT_IDS, BillingClient.ProductType.INAPP)
        val subs = paymentService.queryProductDetails(PaymentService.SUBS_PRODUCT_IDS, BillingClient.ProductType.SUBS)
        val details = mutableMapOf<String, ProductDetails>()
        inapp.getOrNull()?.forEach { details[it.productId] = it }
        subs.getOrNull()?.forEach { details[it.productId] = it }
        _state.value = _state.value.copy(productDetails = details, loading = false)
    }

    fun purchase(activity: Activity, productId: String) {
        val details = _state.value.productDetails[productId] ?: run {
            _state.value = _state.value.copy(notice = "Play Console에 상품이 등록되지 않았어요")
            return
        }
        _state.value = _state.value.copy(purchaseState = PurchaseState.Loading(productId))
        paymentService.launchPurchase(activity, details)
    }

    fun consumePurchaseStateToast(): String? {
        val s = _state.value.purchaseState
        return when (s) {
            is PurchaseState.Success -> { _state.value = _state.value.copy(purchaseState = PurchaseState.Idle); "구매 완료!" }
            is PurchaseState.Failed -> { _state.value = _state.value.copy(purchaseState = PurchaseState.Idle); s.message }
            else -> null
        }
    }

    companion object {
        val SHOP_ITEMS = listOf(
            ShopItem(PaymentService.PRODUCT_MEETUP_CONFIRM_SINGLE, "약속 확정 unlock (1회)", "약속 한 건을 확정합니다", 2_000),
            ShopItem(PaymentService.PRODUCT_MEETUP_CONFIRM_PACK, "약속 확정 unlock (5회)", "1회당 1,780원", 8_900),
            ShopItem(PaymentService.PRODUCT_PREMIUM_RECOMMEND_MONTHLY, "프리미엄 추천 (월)", "매월 우선 추천 노출", 9_900, recurring = true),
            ShopItem(PaymentService.PRODUCT_SAFE_MEETUP_SINGLE, "안전 귀가 알림 (1회)", "만남 후 안전 확인 알림", 1_500),
            ShopItem(PaymentService.PRODUCT_PRIORITY_MATCH_MONTHLY, "우선 매칭 노출 (월)", "매칭 풀 상단 노출", 14_900, recurring = true),
        )
    }
}
