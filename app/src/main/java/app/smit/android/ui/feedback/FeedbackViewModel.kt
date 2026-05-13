package app.smit.android.ui.feedback

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.smit.android.data.SupabaseClientProvider
import app.smit.android.service.EventLogger
import app.smit.android.service.SmitEvent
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
class FeedbackViewModel @Inject constructor(
    private val supabase: SupabaseClient,
    private val eventLogger: EventLogger,
) : ViewModel() {

    @Serializable
    private data class FeedbackInsert(
        @SerialName("meetup_id") val meetupId: String,
        @SerialName("from_user") val fromUser: String,
        @SerialName("to_user") val toUser: String,
        val tags: List<String>,
        @SerialName("would_meet_again") val wouldMeetAgain: Boolean,
    )

    data class UiState(
        val selectedTags: Set<String> = emptySet(),
        val isLoading: Boolean = false,
        val submitted: Boolean = false,
        val error: String? = null,
    )

    private val _state = MutableStateFlow(UiState())
    val state: StateFlow<UiState> = _state.asStateFlow()

    fun toggleTag(tag: String) {
        val current = _state.value.selectedTags
        _state.value = _state.value.copy(
            selectedTags = if (current.contains(tag)) current - tag else current + tag,
        )
    }

    fun submit(meetupId: String, targetUserId: String, wouldMeetAgain: Boolean) {
        _state.value = _state.value.copy(isLoading = true)
        viewModelScope.launch {
            eventLogger.log(SmitEvent.FeedbackSubmitted, mapOf("meetup_id" to meetupId, "would_meet_again" to wouldMeetAgain.toString()))
            if (!SupabaseClientProvider.isConfigured) {
                _state.value = _state.value.copy(isLoading = false, submitted = true)
                return@launch
            }
            runCatching {
                val uid = supabase.auth.currentUserOrNull()?.id ?: error("로그인 필요")
                supabase.from("feedbacks").upsert(
                    FeedbackInsert(
                        meetupId = meetupId,
                        fromUser = uid,
                        toUser = targetUserId,
                        tags = _state.value.selectedTags.toList(),
                        wouldMeetAgain = wouldMeetAgain,
                    )
                ) { onConflict = "meetup_id,from_user" }
            }.fold(
                onSuccess = { _state.value = _state.value.copy(isLoading = false, submitted = true) },
                onFailure = { _state.value = _state.value.copy(isLoading = false, error = it.message) },
            )
        }
    }
}
