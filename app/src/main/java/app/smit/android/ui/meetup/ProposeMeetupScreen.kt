package app.smit.android.ui.meetup

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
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
import app.smit.android.ui.theme.SmitMint

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ProposeMeetupScreen(
    matchId: String,
    onProposed: (meetupId: String) -> Unit,
    onBack: () -> Unit,
    vm: MeetupViewModel = hiltViewModel(),
) {
    val state by vm.proposeState.collectAsStateWithLifecycle()

    LaunchedEffect(state.proposedMeetupId) {
        state.proposedMeetupId?.let { onProposed(it) }
    }

    Scaffold(
        containerColor = SmitCharcoal,
        topBar = {
            TopAppBar(
                title = { Text("약속 제안", color = SmitCream, fontWeight = FontWeight.SemiBold) },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "뒤로", tint = SmitCream) }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = SmitCharcoal),
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 20.dp, vertical = 16.dp),
        ) {
            Text("어떤 약속을 제안할까요?", style = MaterialTheme.typography.titleMedium, color = SmitCream)
            Spacer(Modifier.height(16.dp))

            // 4 프리셋 칩
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                MeetupPreset.entries.filter { it != MeetupPreset.CUSTOM }.forEach { preset ->
                    FilterChip(
                        selected = state.selectedPreset == preset,
                        onClick = { vm.selectPreset(preset) },
                        label = { Text(preset.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = SmitMint,
                            selectedLabelColor = SmitCharcoal,
                            containerColor = SmitCharcoalSoft,
                            labelColor = SmitGray,
                        ),
                    )
                }
            }

            Spacer(Modifier.height(16.dp))

            // 장소 입력
            OutlinedTextField(
                value = state.customLocation,
                onValueChange = vm::setLocation,
                label = { Text("장소 (선택 — 프리셋 이름이 기본값)", color = SmitGray) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = SmitCream,
                    unfocusedTextColor = SmitCream,
                    focusedBorderColor = SmitMint,
                    unfocusedBorderColor = SmitGray,
                    cursorColor = SmitMint,
                ),
            )

            Spacer(Modifier.height(12.dp))

            OutlinedTextField(
                value = state.meetupTime,
                onValueChange = vm::setMeetupTime,
                label = { Text("날짜/시간 (ISO-8601, 선택 — 기본: 2시간 후)", color = SmitGray) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = SmitCream,
                    unfocusedTextColor = SmitCream,
                    focusedBorderColor = SmitMint,
                    unfocusedBorderColor = SmitGray,
                    cursorColor = SmitMint,
                ),
            )

            state.error?.let { err ->
                Spacer(Modifier.height(8.dp))
                Text(err, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }

            Spacer(Modifier.weight(1f))

            Button(
                onClick = { vm.proposeMeetup(matchId) },
                enabled = state.selectedPreset != null && !state.isLoading,
                modifier = Modifier.fillMaxWidth().height(52.dp),
                colors = ButtonDefaults.buttonColors(containerColor = SmitMint, contentColor = SmitCharcoal),
                shape = MaterialTheme.shapes.large,
            ) {
                if (state.isLoading) CircularProgressIndicator(color = SmitCharcoal, modifier = Modifier.height(20.dp), strokeWidth = 2.dp)
                else Text("약속 제안하기", fontWeight = FontWeight.Bold)
            }
        }
    }
}
