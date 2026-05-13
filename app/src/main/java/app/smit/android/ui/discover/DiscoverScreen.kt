package app.smit.android.ui.discover

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Mail
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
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
import coil.compose.AsyncImage

/**
 * Discover 화면 — 매칭 카드.
 * 좋아요/패스 없음 — "만나자" 버튼 하나만.
 */
@Composable
fun DiscoverScreen(
    onInboxClicked: () -> Unit,
    onProfileClicked: () -> Unit,
    onShopClicked: () -> Unit,
    vm: DiscoverViewModel = hiltViewModel(),
) {
    val state by vm.state.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SmitCharcoal)
            .padding(horizontal = 20.dp),
    ) {
        // 상단 바
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 52.dp, bottom = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("SMIT", style = MaterialTheme.typography.titleLarge, color = SmitMint, fontWeight = FontWeight.Bold)
            Row {
                IconButton(onClick = onInboxClicked) { Icon(Icons.Default.Mail, "매칭 받은 편지함", tint = SmitCream) }
                IconButton(onClick = onShopClicked) { Icon(Icons.Default.ShoppingCart, "상점", tint = SmitCream) }
                IconButton(onClick = onProfileClicked) { Icon(Icons.Default.AccountCircle, "프로필", tint = SmitCream) }
            }
        }

        Box(modifier = Modifier.weight(1f)) {
            when {
                state.isLoading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = SmitMint)
                }
                state.profiles.isEmpty() || state.currentIndex >= state.profiles.size -> EmptyState()
                else -> {
                    val profile = state.profiles[state.currentIndex]
                    ProfileCard(
                        profile = profile,
                        onMeetClicked = { vm.sendMeetIntent(profile.userId) },
                        sentIntent = state.sentIntent,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ProfileCard(
    profile: DiscoverViewModel.DiscoverProfile,
    onMeetClicked: () -> Unit,
    sentIntent: Boolean,
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = SmitCharcoalDeep,
        modifier = Modifier.fillMaxSize().padding(bottom = 24.dp),
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            // 사진
            if (profile.profileImage != null) {
                AsyncImage(
                    model = profile.profileImage,
                    contentDescription = "${profile.nickname} 사진",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(280.dp)
                        .clip(RoundedCornerShape(12.dp)),
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(280.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(SmitCharcoalSoft),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Default.AccountCircle, contentDescription = null, tint = SmitGray, modifier = Modifier.size(64.dp))
                }
            }

            Spacer(Modifier.height(16.dp))

            // 닉네임 + 나이 + 도시
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(profile.nickname, style = MaterialTheme.typography.titleMedium, color = SmitCream, fontWeight = FontWeight.Bold)
                Spacer(Modifier.width(8.dp))
                if (profile.age != null) Text("${profile.age}세", style = MaterialTheme.typography.bodyMedium, color = SmitGray)
                if (profile.city != null) {
                    Spacer(Modifier.width(8.dp))
                    Text("· ${profile.city}", style = MaterialTheme.typography.bodyMedium, color = SmitGray)
                }
            }

            // 스타일 태그
            if (profile.styleTags.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    profile.styleTags.forEach { tag ->
                        Surface(color = SmitCharcoalSoft, shape = RoundedCornerShape(20.dp)) {
                            Text(tag, color = SmitMint, style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
                        }
                    }
                }
            }

            // bio
            if (!profile.bio.isNullOrBlank()) {
                Spacer(Modifier.height(10.dp))
                Text(profile.bio, style = MaterialTheme.typography.bodyMedium, color = SmitGray)
            }

            Spacer(Modifier.weight(1f))

            // "만나자" 버튼
            Button(
                onClick = onMeetClicked,
                enabled = !sentIntent,
                modifier = Modifier.fillMaxWidth().height(54.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = SmitMint,
                    contentColor = SmitCharcoal,
                    disabledContainerColor = SmitGreen.copy(alpha = 0.5f),
                    disabledContentColor = SmitCharcoal,
                ),
                shape = MaterialTheme.shapes.large,
            ) {
                Text(
                    if (sentIntent) "만나자 전송됨" else "만나자",
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }
    }
}

@Composable
private fun EmptyState() {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("오늘 추천 인원을 모두 확인했어요", color = SmitGray, style = MaterialTheme.typography.bodyLarge)
            Spacer(Modifier.height(8.dp))
            Text("내일 다시 만나봐요", color = SmitGray, style = MaterialTheme.typography.bodyMedium)
        }
    }
}
