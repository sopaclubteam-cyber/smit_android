package app.smit.android.ui.auth

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.smit.android.data.SupabaseClientProvider
import app.smit.android.service.EventLogger
import app.smit.android.service.SmitEvent
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.storage.storage
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import javax.inject.Inject
import kotlin.time.Duration.Companion.seconds

/**
 * 온보딩 5단계 — NICKNAME → AGE_GENDER → CITY → STYLE_TAGS → PHOTO_BIO.
 * 만 19+ 약관 동의 (termsAcceptedAt) 포함.
 */
@HiltViewModel
class OnboardingViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val supabase: SupabaseClient,
    private val eventLogger: EventLogger,
) : ViewModel() {

    @Serializable
    private data class ProfileUpsert(
        val user_id: String,
        val nickname: String,
        val age: Int,
        val gender: String,
        val city: String,
        val style_tags: List<String>,
        val bio: String?,
        val profile_image: String?,
        val terms_accepted_at: String?,
    )

    data class Draft(
        val nickname: String = "",
        val age: Int = 0,
        val gender: String = "",
        val city: String = "",
        val styleTags: List<String> = emptyList(),
        val bio: String = "",
        val photoUrl: String? = null,
        val termsAcceptedAt: String? = null,
    )

    private val _draft = MutableStateFlow(Draft())
    val draft: StateFlow<Draft> = _draft.asStateFlow()

    sealed interface PhotoState {
        data object Idle : PhotoState
        data object Uploading : PhotoState
        data class Done(val url: String) : PhotoState
        data class Failed(val message: String) : PhotoState
    }

    private val _photo = MutableStateFlow<PhotoState>(PhotoState.Idle)
    val photo: StateFlow<PhotoState> = _photo.asStateFlow()

    fun setNickname(v: String) { _draft.value = _draft.value.copy(nickname = v) }
    fun setAge(v: Int) { _draft.value = _draft.value.copy(age = v) }
    fun setGender(v: String) { _draft.value = _draft.value.copy(gender = v) }
    fun setCity(v: String) { _draft.value = _draft.value.copy(city = v) }
    fun setStyleTags(v: List<String>) { _draft.value = _draft.value.copy(styleTags = v) }
    fun setBio(v: String) { _draft.value = _draft.value.copy(bio = v) }
    fun resetPhoto() { _photo.value = PhotoState.Idle }
    fun acceptTerms() {
        _draft.value = _draft.value.copy(termsAcceptedAt = java.time.Instant.now().toString())
    }

    fun uploadPhoto(uri: Uri) {
        if (_photo.value is PhotoState.Uploading) return
        _photo.value = PhotoState.Uploading
        viewModelScope.launch {
            if (!SupabaseClientProvider.isConfigured) {
                delay(900)
                val mockUrl = "mock://profile/$uri"
                _photo.value = PhotoState.Done(mockUrl)
                _draft.value = _draft.value.copy(photoUrl = mockUrl)
                return@launch
            }
            runCatching {
                val uid = supabase.auth.currentUserOrNull()?.id ?: error("로그인이 필요해요")
                val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                    ?: error("사진을 읽을 수 없어요")
                val path = "$uid/profile.jpg"
                supabase.storage.from("profile").upload(path = path, data = bytes) { upsert = true }
                supabase.storage.from("profile").createSignedUrl(path, 3600.seconds)
            }.fold(
                onSuccess = { url ->
                    _photo.value = PhotoState.Done(url)
                    _draft.value = _draft.value.copy(photoUrl = url)
                },
                onFailure = {
                    _photo.value = PhotoState.Failed(it.message ?: "업로드 실패")
                },
            )
        }
    }

    fun complete(onDone: () -> Unit) {
        val d = _draft.value
        eventLogger.log(SmitEvent.SignupComplete)
        if (!SupabaseClientProvider.isConfigured) { onDone(); return }
        viewModelScope.launch {
            runCatching {
                val uid = supabase.auth.currentUserOrNull()?.id ?: return@runCatching
                supabase.from("profiles").upsert(
                    ProfileUpsert(
                        user_id = uid,
                        nickname = d.nickname.trim(),
                        age = d.age,
                        gender = d.gender,
                        city = d.city.trim(),
                        style_tags = d.styleTags,
                        bio = d.bio.trim().takeIf { it.isNotBlank() },
                        profile_image = d.photoUrl,
                        terms_accepted_at = d.termsAcceptedAt,
                    ),
                ) { onConflict = "user_id" }
            }.onFailure { android.util.Log.w("OnboardingVM", "profiles upsert failed: ${it.message}") }
            onDone()
        }
    }
}
