package app.smit.android.ui.report

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.smit.android.data.SupabaseClientProvider
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.from
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import javax.inject.Inject

@HiltViewModel
class ReportViewModel @Inject constructor(
    private val supabase: SupabaseClient,
) : ViewModel() {

    @Serializable
    private data class ReportInsert(
        @SerialName("reporter_id") val reporterId: String,
        @SerialName("target_user_id") val targetUserId: String,
        val reason: String,
        val detail: String?,
    )

    @Serializable
    private data class BlockInsert(
        @SerialName("blocker_id") val blockerId: String,
        @SerialName("blocked_user_id") val blockedUserId: String,
    )

    sealed interface ReportState {
        data object Idle : ReportState
        data object Loading : ReportState
        data object Done : ReportState
        data class Error(val message: String) : ReportState
    }

    private val _state = MutableStateFlow<ReportState>(ReportState.Idle)
    val state: StateFlow<ReportState> = _state.asStateFlow()

    fun report(targetUserId: String, reason: String, detail: String?) {
        _state.value = ReportState.Loading
        viewModelScope.launch {
            if (!SupabaseClientProvider.isConfigured) { _state.value = ReportState.Done; return@launch }
            runCatching {
                val uid = supabase.auth.currentUserOrNull()?.id ?: error("로그인 필요")
                supabase.from("reports").insert(
                    ReportInsert(reporterId = uid, targetUserId = targetUserId, reason = reason, detail = detail?.takeIf { it.isNotBlank() })
                )
            }.fold(
                onSuccess = { _state.value = ReportState.Done },
                onFailure = { _state.value = ReportState.Error(it.message ?: "신고 실패") },
            )
        }
    }

    fun block(targetUserId: String) {
        viewModelScope.launch {
            if (!SupabaseClientProvider.isConfigured) return@launch
            runCatching {
                val uid = supabase.auth.currentUserOrNull()?.id ?: return@launch
                supabase.from("blocks").upsert(
                    BlockInsert(blockerId = uid, blockedUserId = targetUserId)
                ) { onConflict = "blocker_id,blocked_user_id" }
            }
        }
    }
}
