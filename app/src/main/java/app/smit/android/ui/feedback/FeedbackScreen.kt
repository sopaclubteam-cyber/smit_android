package app.smit.android.ui.feedback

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import app.smit.android.ui.theme.SmitMint

private val FEEDBACK_TAGS = listOf(
    "comfortable" to "편안함",
    "on_time" to "시간엄수",
    "low_pressure" to "부담없음",
    "natural" to "대화자연",
    "mannered" to "매너",
)

/**
 * 만남 후 피드백 — 추상화 태그 5개 + would_meet_again.
 * 신원 보호를 위해 구체적 평가 없음.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun FeedbackScreen(
    meetupId: String,
    targetUserId: String,
    onDone: () -> Unit,
    vm: FeedbackViewModel = hiltViewModel(),
) {
    val state by vm.state.collectAsStateWithLifecycle()
    var wouldMeetAgain by remember { mutableStateOf(false) }

    LaunchedEffect(state.submitted) { if (state.submitted) onDone() }

    Scaffold(
        containerColor = SmitCharcoal,
        topBar = {
            TopAppBar(
                title = { Text("만남 피드백", color = SmitCream, fontWeight = FontWeight.SemiBold) },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = SmitCharcoal),
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 20.dp, vertical = 16.dp),
        ) {
            Text("오늘 만남이 어떠셨나요?", style = MaterialTheme.typography.titleMedium, color = SmitCream, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            Text("선택한 태그만 전달됩니다 — 구체적 내용은 공유되지 않아요.", style = MaterialTheme.typography.bodySmall, color = SmitGray)
            Spacer(Modifier.height(20.dp))

            // 태그 5개
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                FEEDBACK_TAGS.forEach { (code, label) ->
                    FilterChip(
                        selected = state.selectedTags.contains(code),
                        onClick = { vm.toggleTag(code) },
                        label = { Text(label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = SmitMint,
                            selectedLabelColor = SmitCharcoal,
                            containerColor = SmitCharcoalSoft,
                            labelColor = SmitGray,
                        ),
                    )
                }
            }

            Spacer(Modifier.height(24.dp))

            // would_meet_again
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("다시 만나고 싶어요", color = SmitCream, style = MaterialTheme.typography.bodyLarge)
                Switch(
                    checked = wouldMeetAgain,
                    onCheckedChange = { wouldMeetAgain = it },
                    colors = SwitchDefaults.colors(checkedThumbColor = SmitCharcoal, checkedTrackColor = SmitMint),
                )
            }

            state.error?.let { err ->
                Spacer(Modifier.height(8.dp))
                Text(err, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }

            Spacer(Modifier.weight(1f))

            Button(
                onClick = { vm.submit(meetupId = meetupId, targetUserId = targetUserId, wouldMeetAgain = wouldMeetAgain) },
                enabled = !state.isLoading,
                modifier = Modifier.fillMaxWidth().height(52.dp),
                colors = ButtonDefaults.buttonColors(containerColor = SmitMint, contentColor = SmitCharcoal),
                shape = MaterialTheme.shapes.large,
            ) {
                Text("피드백 제출", fontWeight = FontWeight.Bold)
            }
        }
    }
}
