package app.smit.android.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.smit.android.data.SupabaseClientProvider
import app.smit.android.ui.theme.SmitCharcoal
import app.smit.android.ui.theme.SmitCream
import app.smit.android.ui.theme.SmitGray
import app.smit.android.ui.theme.SmitMint
import io.github.jan.supabase.auth.auth
import kotlinx.coroutines.delay

/**
 * 스플래시 — 로고 + 세션 복구.
 * Supabase 미설정 시 1초 딜레이 후 onNotSignedIn.
 */
@Composable
fun SplashScreen(
    onSignedIn: () -> Unit,
    onNotSignedIn: () -> Unit,
) {
    LaunchedEffect(Unit) {
        delay(800)
        if (!SupabaseClientProvider.isConfigured) {
            onNotSignedIn()
            return@LaunchedEffect
        }
        val session = runCatching {
            SupabaseClientProvider.client.auth.currentSessionOrNull()
        }.getOrNull()
        if (session != null) onSignedIn() else onNotSignedIn()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(SmitCharcoal),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "SMIT",
                style = MaterialTheme.typography.displayMedium,
                color = SmitMint,
                fontWeight = FontWeight.Bold,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "채팅 말고 만나세요",
                style = MaterialTheme.typography.bodyLarge,
                color = SmitCream,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "매칭 → 약속 → 실제 만남",
                style = MaterialTheme.typography.bodySmall,
                color = SmitGray,
            )
        }
    }
}
