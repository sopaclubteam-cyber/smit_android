package app.smit.android.ui.auth

import androidx.browser.customtabs.CustomTabsIntent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.smit.android.ui.theme.SmitCharcoal
import app.smit.android.ui.theme.SmitCream
import app.smit.android.ui.theme.SmitGray
import app.smit.android.ui.theme.SmitMint

/**
 * 로그인 — Kakao / Apple / Google + 약관 동의 chip.
 * 만 19+ 체크박스 포함.
 */
@Composable
fun LoginScreen(
    onSignedInNew: () -> Unit,
    onSignedInExisting: () -> Unit,
) {
    val vm: LoginViewModel = hiltViewModel()
    val state by vm.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var agreed by remember { mutableStateOf(false) }
    val isLoading = state is LoginViewModel.SignInState.Loading

    LaunchedEffect(state) {
        when (state) {
            is LoginViewModel.SignInState.SuccessExisting -> onSignedInExisting()
            is LoginViewModel.SignInState.SuccessNew -> onSignedInNew()
            else -> {}
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(SmitCharcoal)
            .padding(horizontal = 32.dp, vertical = 64.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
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
                textAlign = TextAlign.Center,
            )

            Spacer(Modifier.height(64.dp))

            AgreeChip(checked = agreed, onToggle = { agreed = !agreed })

            Spacer(Modifier.height(24.dp))

            SmitSocialButton(
                label = if (isLoading) "로그인 중…" else "카카오로 시작하기",
                background = Color(0xFFFEE500),
                textColor = Color(0xFF1A1A1A),
                enabled = agreed && !isLoading,
                onClick = { vm.signInWithKakao(context) },
            )
            Spacer(Modifier.height(12.dp))
            SmitSocialButton(
                label = "Apple 로 시작하기",
                background = Color(0xFF000000),
                textColor = SmitCream,
                enabled = agreed && !isLoading,
                onClick = {
                    val tabs = CustomTabsIntent.Builder().build()
                    tabs.launchUrl(context, vm.appleSignInUrl().toUri())
                },
            )
            Spacer(Modifier.height(12.dp))
            SmitSocialButton(
                label = if (isLoading) "로그인 중…" else "Google 로 시작하기",
                background = SmitCream,
                textColor = SmitCharcoal,
                enabled = agreed && !isLoading,
                onClick = { vm.signInWithGoogle(context) },
            )

            Spacer(Modifier.height(20.dp))

            (state as? LoginViewModel.SignInState.Error)?.let { err ->
                Text(
                    text = err.message,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(12.dp))
            }

            Text(
                text = "만 19세 이상만 가입할 수 있어요",
                style = MaterialTheme.typography.bodySmall,
                color = SmitGray,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun AgreeChip(checked: Boolean, onToggle: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(999.dp))
            .background(if (checked) SmitMint.copy(alpha = 0.15f) else SmitCream.copy(alpha = 0.06f))
            .clickable(onClick = onToggle)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            modifier = Modifier
                .size(22.dp)
                .clip(CircleShape)
                .background(if (checked) SmitMint else SmitGray.copy(alpha = 0.3f)),
            contentAlignment = Alignment.Center,
        ) {
            if (checked) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = "동의됨",
                    tint = SmitCharcoal,
                    modifier = Modifier.size(14.dp),
                )
            }
        }
        Text(
            text = "이용약관 · 개인정보처리방침에 동의합니다 (만 19+)",
            style = MaterialTheme.typography.bodyMedium,
            color = if (checked) SmitCream else SmitGray,
        )
    }
}

@Composable
private fun SmitSocialButton(
    label: String,
    background: Color,
    textColor: Color,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = background,
            contentColor = textColor,
            disabledContainerColor = background.copy(alpha = 0.35f),
            disabledContentColor = textColor.copy(alpha = 0.5f),
        ),
        shape = MaterialTheme.shapes.large,
    ) {
        Text(text = label, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
    }
}
