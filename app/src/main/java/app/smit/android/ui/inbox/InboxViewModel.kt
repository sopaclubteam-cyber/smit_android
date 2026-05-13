package app.smit.android.ui.inbox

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
class InboxViewModel @Inject constructor(
    private val supabase: SupabaseClient,
) : ViewModel() {

    @Serializable
    data class MatchItem(
        val id: String,
        @SerialName("user_a") val userA: String,
        @SerialName("user_b") val userB: String,
        val status: String,
        @SerialName("created_at") val createdAt: String? = null,
        // joined profiles
        val partnerNickname: String? = null,
        val partnerAge: Int? = null,
        val partnerImage: String? = null,
    )

    data class UiState(
        val matches: List<MatchItem> = emptyList(),
        val isLoading: Boolean = true,
        val error: String? = null,
    )

    private val _state = MutableStateFlow(UiState())
    val state: StateFlow<UiState> = _state.asStateFlow()

    init { loadMatches() }

    private fun loadMatches() {
        viewModelScope.launch {
            if (!SupabaseClientProvider.isConfigured) {
                _state.value = _state.value.copy(
                    matches = listOf(
                        MatchItem(id = "mock-match-1", userA = "me", userB = "mock-1", status = "active", partnerNickname = "민지", partnerAge = 24),
                    ),
                    isLoading = false,
                )
                return@launch
            }
            runCatching {
                val myId = supabase.auth.currentUserOrNull()?.id ?: return@launch
                supabase.from("matches").select {
                    filter {
                        or {
                            eq("user_a", myId)
                            eq("user_b", myId)
                        }
                        eq("status", "active")
                    }
                }.decodeList<MatchItem>()
            }.fold(
                onSuccess = { _state.value = _state.value.copy(matches = it, isLoading = false) },
                onFailure = { _state.value = _state.value.copy(isLoading = false, error = it.message) },
            )
        }
    }
}
