package app.smit.android.ui.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.smit.android.data.SupabaseClientProvider
import app.smit.android.data.auth.AuthRepository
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
class MyProfileViewModel @Inject constructor(
    private val supabase: SupabaseClient,
    private val authRepository: AuthRepository,
) : ViewModel() {

    @Serializable
    data class ProfileRow(
        @SerialName("user_id") val userId: String,
        val nickname: String? = null,
        val age: Int? = null,
        val city: String? = null,
        val bio: String? = null,
        @SerialName("style_tags") val styleTags: List<String> = emptyList(),
        @SerialName("profile_image") val profileImage: String? = null,
        @SerialName("trust_score") val trustScore: Int? = null,
        @SerialName("verified_status") val verifiedStatus: String? = null,
    )

    data class UiState(
        val profile: ProfileRow? = null,
        val isLoading: Boolean = true,
        val signedOut: Boolean = false,
    )

    private val _state = MutableStateFlow(UiState())
    val state: StateFlow<UiState> = _state.asStateFlow()

    init { loadProfile() }

    private fun loadProfile() {
        viewModelScope.launch {
            if (!SupabaseClientProvider.isConfigured) {
                _state.value = UiState(
                    profile = ProfileRow(userId = "mock", nickname = "테스트", age = 25, city = "서울", trustScore = 75),
                    isLoading = false,
                )
                return@launch
            }
            runCatching {
                val uid = supabase.auth.currentUserOrNull()?.id ?: return@launch
                supabase.from("profiles").select { filter { eq("user_id", uid) }; limit(1) }
                    .decodeList<ProfileRow>().firstOrNull()
            }.fold(
                onSuccess = { _state.value = UiState(profile = it, isLoading = false) },
                onFailure = { _state.value = UiState(isLoading = false) },
            )
        }
    }

    fun signOut() {
        viewModelScope.launch {
            authRepository.signOut()
            _state.value = _state.value.copy(signedOut = true)
        }
    }

    fun deleteAccount(onDone: () -> Unit) {
        viewModelScope.launch {
            authRepository.deleteAccount()
            onDone()
        }
    }
}
