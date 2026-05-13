package app.smit.android.ui.shop

import android.app.Activity
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.smit.android.ui.theme.SmitCharcoal
import app.smit.android.ui.theme.SmitCharcoalDeep
import app.smit.android.ui.theme.SmitCharcoalSoft
import app.smit.android.ui.theme.SmitCream
import app.smit.android.ui.theme.SmitGray
import app.smit.android.ui.theme.SmitGreen
import app.smit.android.ui.theme.SmitMint
import app.smit.android.ui.theme.SmitWhite

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShopScreen(
    onBack: () -> Unit,
    vm: ShopViewModel = hiltViewModel(),
) {
    val state by vm.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val activity = context as? Activity

    LaunchedEffect(state.purchaseState) {
        vm.consumePurchaseStateToast()?.let { Toast.makeText(context, it, Toast.LENGTH_SHORT).show() }
    }
    LaunchedEffect(state.notice) {
        state.notice?.let { Toast.makeText(context, it, Toast.LENGTH_LONG).show() }
    }

    Scaffold(
        containerColor = SmitCharcoal,
        topBar = {
            TopAppBar(
                title = { Text("상점", color = SmitCream, fontWeight = FontWeight.SemiBold) },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "뒤로", tint = SmitCream) }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = SmitCharcoal),
            )
        },
    ) { padding ->
        if (state.loading) {
            Box(Modifier.fillMaxSize().padding(padding).background(SmitCharcoal), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = SmitMint)
            }
            return@Scaffold
        }
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding).background(SmitCharcoal).padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(state.items, key = { it.code }) { item ->
                val isLoading = (state.purchaseState as? ShopViewModel.PurchaseState.Loading)?.productId == item.code
                ShopItemRow(
                    item = item,
                    isAvailable = state.productDetails.containsKey(item.code),
                    isLoading = isLoading,
                    premiumActive = if (item.recurring) state.premiumActive else null,
                    onBuy = { activity?.let { vm.purchase(it, item.code) } },
                )
            }
            item {
                Spacer(Modifier.height(16.dp))
                Text(
                    "결제는 Google Play Billing 으로 처리됩니다. 환불 · 정지 정책은 약관을 따릅니다.",
                    color = SmitGray,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
    }
}

@Composable
private fun ShopItemRow(
    item: ShopViewModel.ShopItem,
    isAvailable: Boolean,
    isLoading: Boolean,
    premiumActive: Boolean?,
    onBuy: () -> Unit,
) {
    Surface(color = SmitCharcoalDeep, shape = MaterialTheme.shapes.medium) {
        Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(item.title, color = SmitCream, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                Text("${"%,d".format(item.priceKrw)}원${if (item.recurring) "/월" else ""}", color = SmitMint, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(4.dp))
            Text(item.description, color = SmitGray, style = MaterialTheme.typography.bodyMedium)
            if (premiumActive == true) {
                Spacer(Modifier.height(8.dp))
                Surface(color = SmitCharcoalSoft, shape = MaterialTheme.shapes.small) {
                    Text("현재 활성 — 매월 자동 갱신", color = SmitGreen, style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
                }
            }
            Spacer(Modifier.height(12.dp))
            Button(
                onClick = onBuy,
                enabled = isAvailable && !isLoading,
                modifier = Modifier.fillMaxWidth().height(44.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = SmitMint,
                    contentColor = SmitCharcoal,
                    disabledContainerColor = SmitCharcoalSoft,
                    disabledContentColor = SmitGray,
                ),
                shape = MaterialTheme.shapes.large,
            ) {
                when {
                    isLoading -> CircularProgressIndicator(color = SmitWhite, modifier = Modifier.height(20.dp), strokeWidth = 2.dp)
                    !isAvailable -> Text("Play Console 등록 필요", fontWeight = FontWeight.SemiBold)
                    premiumActive == true -> Text("구독 중", fontWeight = FontWeight.SemiBold)
                    else -> Text("구매", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}
