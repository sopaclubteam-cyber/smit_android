package app.smit.android.ui.report

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import app.smit.android.ui.theme.SmitRed

private val REPORT_REASONS = listOf(
    "no_show" to "노쇼",
    "inappropriate" to "부적절한 행동",
    "hate" to "혐오 발언",
    "scam" to "사기",
    "fake" to "허위 프로필",
    "other" to "기타",
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportSheet(
    targetUserId: String,
    onDismiss: () -> Unit,
    vm: ReportViewModel = hiltViewModel(),
) {
    val state by vm.state.collectAsStateWithLifecycle()
    var selectedReason by remember { mutableStateOf("") }
    var detail by remember { mutableStateOf("") }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    LaunchedEffect(state) {
        if (state is ReportViewModel.ReportState.Done) {
            vm.block(targetUserId)
            onDismiss()
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = SmitCharcoal,
    ) {
        Column(modifier = Modifier.padding(horizontal = 20.dp).padding(bottom = 32.dp)) {
            Text("신고하기", style = MaterialTheme.typography.titleMedium, color = SmitCream, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(16.dp))

            REPORT_REASONS.forEach { (code, label) ->
                TextButton(
                    onClick = { selectedReason = code },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        label,
                        color = if (selectedReason == code) SmitMint else SmitGray,
                        fontWeight = if (selectedReason == code) FontWeight.Bold else FontWeight.Normal,
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            OutlinedTextField(
                value = detail,
                onValueChange = { detail = it },
                label = { Text("추가 설명 (선택)", color = SmitGray) },
                modifier = Modifier.fillMaxWidth(),
                maxLines = 3,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = SmitCream,
                    unfocusedTextColor = SmitCream,
                    focusedBorderColor = SmitMint,
                    unfocusedBorderColor = SmitGray,
                    cursorColor = SmitMint,
                ),
            )

            Spacer(Modifier.height(16.dp))

            Button(
                onClick = { vm.report(targetUserId, selectedReason, detail) },
                enabled = selectedReason.isNotBlank() && state !is ReportViewModel.ReportState.Loading,
                modifier = Modifier.fillMaxWidth().height(48.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = SmitRed,
                    contentColor = SmitCream,
                    disabledContainerColor = SmitCharcoalSoft,
                    disabledContentColor = SmitGray,
                ),
                shape = MaterialTheme.shapes.large,
            ) {
                Text("신고 제출 + 차단", fontWeight = FontWeight.SemiBold)
            }

            (state as? ReportViewModel.ReportState.Error)?.let { err ->
                Spacer(Modifier.height(8.dp))
                Text(err.message, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}
