package app.smit.android.ui.discover

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.smit.android.data.SupabaseClientProvider
import app.smit.android.service.EventLogger
import app.smit.android.service.SmitEvent
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import javax.inject.Inject

@HiltViewModel
class DiscoverViewModel @Inject constructor(
    private val supabase: SupabaseClient,
    private val eventLogger: EventLogger,
) : ViewModel() {

    @Serializable
    data class DiscoverProfile(
        @SerialName("user_id") val userId: String,
        val nickname: String,
        val age: Int? = null,
        val city: String? = null,
        val bio: String? = null,
        @SerialName("style_tags") val styleTags: List<String> = emptyList(),
        @SerialName("profile_image") val profileImage: String? = null,
        @SerialName("trust_score") val trustScore: Int? = null,
    )

    @Serializable
    private data class MeetIntentInsert(
        @SerialName("from_user") val fromUser: String,
        @SerialName("to_user") val toUser: String,
    )

    data class UiState(
        val profiles: List<DiscoverProfile> = emptyList(),
        val currentIndex: Int = 0,
        val isLoading: Boolean = true,
        val sentIntent: Boolean = false,
        val error: String? = null,
    )

    private val _state = MutableStateFlow(UiState())
    val state: StateFlow<UiState> = _state.asStateFlow()

    val currentProfile: DiscoverProfile?
        get() = _state.value.profiles.getOrNull(_state.value.currentIndex)

    init { loadProfiles() }

    private fun loadProfiles() {
        _state.value = _state.value.copy(isLoading = true)
        viewModelScope.launch {
            if (!SupabaseClientProvider.isConfigured) {
                _state.value = _state.value.copy(
                    profiles = mockProfiles(),
                    isLoading = false,
                )
                return@launch
            }
            runCatching {
                val myId = supabase.auth.currentUserOrNull()?.id ?: return@launch
                supabase.from("profiles").select {
                    filter {
                        neq("user_id", myId)
                        eq("is_dummy", false)
                    }
                    limit(20)
                }.decodeList<DiscoverProfile>()
            }.fold(
                onSuccess = { _state.value = _state.value.copy(profiles = it, isLoading = false) },
                onFailure = { _state.value = _state.value.copy(isLoading = false, error = it.message) },
            )
        }
    }

    /** "만나자" 버튼 — meet_intent INSERT. */
    fun sendMeetIntent(toUserId: String) {
        viewModelScope.launch {
            eventLogger.log(SmitEvent.MeetIntentSent, mapOf("to_user" to toUserId))
            if (!SupabaseClientProvider.isConfigured) {
                _state.value = _state.value.copy(sentIntent = true)
                return@launch
            }
            runCatching {
                val myId = supabase.auth.currentUserOrNull()?.id ?: return@launch
                supabase.from("meet_intents").upsert(
                    MeetIntentInsert(fromUser = myId, toUser = toUserId)
                ) { onConflict = "from_user,to_user" }
                _state.value = _state.value.copy(sentIntent = true, currentIndex = _state.value.currentIndex + 1)
            }.onFailure { _state.value = _state.value.copy(error = it.message) }
        }
    }

    fun nextProfile() {
        _state.value = _state.value.copy(
            currentIndex = _state.value.currentIndex + 1,
            sentIntent = false,
        )
    }

    fun clearError() { _state.value = _state.value.copy(error = null) }

    private fun mockProfiles() = listOf(
        DiscoverProfile(userId = "mock-1", nickname = "민지", age = 24, city = "서울", bio = "산책 좋아해요", styleTags = listOf("미니멀", "캐주얼")),
        DiscoverProfile(userId = "mock-2", nickname = "현준", age = 27, city = "서울", bio = "커피 한 잔 해요", styleTags = listOf("포멀")),
    )
}
