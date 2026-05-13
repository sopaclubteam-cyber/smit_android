package app.smit.android.ui.meetup

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.smit.android.ui.theme.SmitAmber
import app.smit.android.ui.theme.SmitCharcoal
import app.smit.android.ui.theme.SmitCharcoalSoft
import app.smit.android.ui.theme.SmitCream
import app.smit.android.ui.theme.SmitGray
import app.smit.android.ui.theme.SmitGreen
import app.smit.android.ui.theme.SmitMint

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MeetupDetailScreen(
    meetupId: String,
    onChatOpen: () -> Unit,
    onBack: () -> Unit,
    vm: MeetupViewModel = hiltViewModel(),
) {
    val state by vm.detailState.collectAsStateWithLifecycle()

    LaunchedEffect(meetupId) { vm.loadMeetupDetail(meetupId) }

    Scaffold(
        containerColor = SmitCharcoal,
        topBar = {
            TopAppBar(
                title = { Text("약속 상세", color = SmitCream, fontWeight = FontWeight.SemiBold) },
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

        val meetup = state.meetup
        if (meetup == null) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                Text("약속을 불러올 수 없어요", color = SmitGray)
            }
            return@Scaffold
        }

        Column(modifier = Modifier.fillMaxSize().padding(padding).padding(20.dp)) {
            Surface(color = SmitCharcoalSoft, shape = MaterialTheme.shapes.large) {
                Column(modifier = Modifier.fillMaxWidth().padding(20.dp)) {
                    StatusBadge(status = meetup.status)
                    Spacer(Modifier.height(12.dp))

                    val presetLabel = MeetupPreset.entries.find { it.code == meetup.preset }?.label ?: meetup.preset ?: ""
                    InfoRow("약속 유형", presetLabel)
                    meetup.meetupTime?.let { InfoRow("시간", it.take(16).replace("T", " ")) }
                    InfoRow("장소", "장소 미정 (임시 채팅에서 조율)")
                }
            }

            Spacer(Modifier.height(16.dp))

            if (state.chatUnlocked) {
                Button(
                    onClick = onChatOpen,
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = SmitMint, contentColor = SmitCharcoal),
                    shape = MaterialTheme.shapes.large,
                ) {
                    Text("임시 채팅 열기", fontWeight = FontWeight.Bold)
                }
            } else {
                Surface(color = SmitCharcoalSoft, shape = MaterialTheme.shapes.medium) {
                    Box(Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
                        Text("임시 채팅은 만남 30분 전에 열려요", color = SmitAmber, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
    }
}

@Composable
private fun StatusBadge(status: String) {
    val (label, color) = when (status) {
        "proposed" -> "제안됨" to SmitAmber
        "confirmed" -> "확정됨" to SmitGreen
        "active" -> "진행 중" to SmitMint
        "done" -> "완료됨" to SmitGray
        "no_show" -> "노쇼" to MaterialTheme.colorScheme.error
        "cancelled" -> "취소됨" to SmitGray
        else -> status to SmitGray
    }
    Surface(color = SmitCharcoal, shape = MaterialTheme.shapes.small) {
        Text(label, color = color, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Column(modifier = Modifier.padding(vertical = 4.dp)) {
        Text(label, color = SmitGray, style = MaterialTheme.typography.labelMedium)
        Text(value, color = SmitCream, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
    }
}
