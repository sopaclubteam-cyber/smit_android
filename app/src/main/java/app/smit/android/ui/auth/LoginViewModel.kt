package app.smit.android.ui.auth

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.smit.android.data.SupabaseClientProvider
import app.smit.android.data.auth.AuthRepository
import app.smit.android.service.EventLogger
import app.smit.android.service.SmitEvent
import app.smit.android.service.SmitMessagingService
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.status.SessionStatus
import io.github.jan.supabase.postgrest.from
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import javax.inject.Inject

@HiltViewModel
class LoginViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val supabase: SupabaseClient,
    private val eventLogger: EventLogger,
) : ViewModel() {

    sealed interface SignInState {
        data object Idle : SignInState
        data object Loading : SignInState
        data object SuccessNew : SignInState
        data object SuccessExisting : SignInState
        data class Error(val message: String) : SignInState
    }

    @Serializable
    private data class ProfileLookup(
        val user_id: String,
        val nickname: String? = null,
    )

    private val _state = MutableStateFlow<SignInState>(SignInState.Idle)
    val state: StateFlow<SignInState> = _state.asStateFlow()

    init {
        if (SupabaseClientProvider.isConfigured) {
            supabase.auth.sessionStatus
                .onEach { status ->
                    if (status is SessionStatus.Authenticated &&
                        _state.value !is SignInState.SuccessNew &&
                        _state.value !is SignInState.SuccessExisting
                    ) {
                        val uid = supabase.auth.currentUserOrNull()?.id ?: return@onEach
                        val existing = resolvePostSignIn(uid)
                        syncFcmToken()
                        _state.value = if (existing) SignInState.SuccessExisting else SignInState.SuccessNew
                    }
                }
                .launchIn(viewModelScope)
        }
    }

    private fun syncFcmToken() {
        viewModelScope.launch {
            val synced = SmitMessagingService.syncTokenToProfile()
            eventLogger.log(SmitEvent.FcmTokenSynced, mapOf("has_fcm_token" to synced.toString()))
        }
    }

    private suspend fun resolvePostSignIn(uid: String): Boolean {
        if (!SupabaseClientProvider.isConfigured) return false
        return runCatching {
            val rows = supabase.from("profiles")
                .select { filter { eq("user_id", uid) }; limit(1) }
                .decodeList<ProfileLookup>()
            rows.firstOrNull()?.nickname?.isNotBlank() ?: false
        }.getOrElse { false }
    }

    fun signInWithGoogle(context: Context) {
        if (_state.value is SignInState.Loading) return
        if (!SupabaseClientProvider.isConfigured) { _state.value = SignInState.SuccessNew; return }
        _state.value = SignInState.Loading
        viewModelScope.launch {
            authRepository.signInWithGoogle(context).onSuccess { session ->
                val uid = session.user?.id ?: return@onSuccess
                val existing = resolvePostSignIn(uid)
                syncFcmToken()
                _state.value = if (existing) SignInState.SuccessExisting else SignInState.SuccessNew
            }.onFailure {
                _state.value = SignInState.Error(it.message ?: "Google 로그인 실패")
            }
        }
    }

    fun signInWithKakao(context: Context) {
        if (_state.value is SignInState.Loading) return
        if (!SupabaseClientProvider.isConfigured) { _state.value = SignInState.SuccessNew; return }
        _state.value = SignInState.Loading
        viewModelScope.launch {
            authRepository.signInWithKakao(context).onSuccess { session ->
                val uid = session.user?.id ?: return@onSuccess
                val existing = resolvePostSignIn(uid)
                syncFcmToken()
                _state.value = if (existing) SignInState.SuccessExisting else SignInState.SuccessNew
            }.onFailure {
                _state.value = SignInState.Error(it.message ?: "Kakao 로그인 실패")
            }
        }
    }

    fun appleSignInUrl(): String = authRepository.appleSignInUrl()
}
