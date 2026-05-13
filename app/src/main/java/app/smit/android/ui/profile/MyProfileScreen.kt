package app.smit.android.ui.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.smit.android.ui.theme.SmitCharcoal
import app.smit.android.ui.theme.SmitCharcoalSoft
import app.smit.android.ui.theme.SmitCream
import app.smit.android.ui.theme.SmitGray
import app.smit.android.ui.theme.SmitGreen
import app.smit.android.ui.theme.SmitMint
import app.smit.android.ui.theme.SmitRed

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MyProfileScreen(
    onBack: () -> Unit,
    onHistory: () -> Unit,
    onShop: () -> Unit,
    onSignOut: () -> Unit,
    vm: MyProfileViewModel = hiltViewModel(),
) {
    val state by vm.state.collectAsStateWithLifecycle()

    LaunchedEffect(state.signedOut) { if (state.signedOut) onSignOut() }

    Scaffold(
        containerColor = SmitCharcoal,
        topBar = {
            TopAppBar(
                title = { Text("내 프로필", color = SmitCream, fontWeight = FontWeight.SemiBold) },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "뒤로", tint = SmitCream) }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = SmitCharcoal),
            )
        },
    ) { padding ->
        if (state.isLoading) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = SmitMint)
            }
            return@Scaffold
        }

        val profile = state.profile
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(Icons.Default.AccountCircle, contentDescription = null, tint = SmitGray, modifier = Modifier.size(96.dp))
            Spacer(Modifier.height(12.dp))
            Text(profile?.nickname ?: "닉네임 없음", style = MaterialTheme.typography.titleLarge, color = SmitCream, fontWeight = FontWeight.Bold)
            if (profile?.age != null) Text("${profile.age}세 · ${profile.city ?: ""}", color = SmitGray, style = MaterialTheme.typography.bodyMedium)

            Spacer(Modifier.height(16.dp))

            // trust_score
            Surface(color = SmitCharcoalSoft, shape = MaterialTheme.shapes.medium) {
                Row(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("신뢰 점수", color = SmitGray, style = MaterialTheme.typography.labelMedium)
                        Text("${profile?.trustScore ?: 50}", color = SmitMint, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    Column {
                        Text("인증 상태", color = SmitGray, style = MaterialTheme.typography.labelMedium)
                        val verifiedLabel = when (profile?.verifiedStatus) {
                            "phone" -> "전화 인증"
                            "id" -> "신분증 인증"
                            "workplace" -> "직장 인증"
                            else -> "미인증"
                        }
                        Text(verifiedLabel, color = if (profile?.verifiedStatus != null && profile.verifiedStatus != "none") SmitGreen else SmitGray, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            // 만남 이력 버튼
            OutlinedButton(
                onClick = onHistory,
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
            ) {
                Text("만남 이력 보기", color = SmitCream)
            }

            Spacer(Modifier.height(8.dp))

            OutlinedButton(
                onClick = onShop,
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
            ) {
                Text("상점", color = SmitMint)
            }

            Spacer(Modifier.weight(1f))

            OutlinedButton(
                onClick = { vm.signOut() },
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
            ) {
                Text("로그아웃", color = SmitGray)
            }

            Spacer(Modifier.height(8.dp))

            Button(
                onClick = { vm.deleteAccount(onSignOut) },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = SmitRed.copy(alpha = 0.15f), contentColor = SmitRed),
                shape = MaterialTheme.shapes.large,
            ) {
                Text("계정 삭제", fontWeight = FontWeight.SemiBold)
            }
        }
    }
}
