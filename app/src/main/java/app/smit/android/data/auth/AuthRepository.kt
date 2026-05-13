package app.smit.android.data.auth

import android.content.Context
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import app.smit.android.BuildConfig
import app.smit.android.data.SupabaseClientProvider
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.kakao.sdk.auth.model.OAuthToken
import com.kakao.sdk.user.UserApiClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.Google
import io.github.jan.supabase.auth.providers.builtin.IDToken
import io.github.jan.supabase.auth.user.UserSession
import io.github.jan.supabase.functions.functions
import io.ktor.client.statement.bodyAsText
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.net.URLEncoder
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * SMIT 인증 진입점 — Google (Credential Manager) / Kakao (Native SDK) / Apple (Supabase OAuth web).
 *
 * after_android AuthRepository 패턴 mirror. deep link scheme: smit://auth/...
 */
@Singleton
class AuthRepository @Inject constructor() {

    private val supabase get() = SupabaseClientProvider.client

    val currentSession: UserSession?
        get() = supabase.auth.currentSessionOrNull()

    val isSignedIn: Boolean
        get() = currentSession != null

    suspend fun signOut() {
        runCatching { supabase.auth.signOut() }
    }

    @Serializable
    private data class DeleteAccountRequest(val confirm: Boolean = true)

    suspend fun deleteAccount(): Result<Unit> = runCatching {
        runCatching {
            supabase.functions.invoke(
                function = "account-delete",
                body = DeleteAccountRequest(),
            )
        }
        runCatching { supabase.auth.signOut() }
        Unit
    }

    // ── Google: Credential Manager + Supabase IDToken ───────────────────
    suspend fun signInWithGoogle(context: Context): Result<UserSession> = runCatching {
        val cm = CredentialManager.create(context)
        val opt = GetSignInWithGoogleOption
            .Builder(serverClientId = BuildConfig.GOOGLE_WEB_CLIENT_ID)
            .build()
        val req = GetCredentialRequest.Builder().addCredentialOption(opt).build()
        val resp = cm.getCredential(context, req)
        val idTokenCred = GoogleIdTokenCredential.createFrom(resp.credential.data)
        supabase.auth.signInWith(IDToken) {
            this.idToken = idTokenCred.idToken
            this.provider = Google
        }
        supabase.auth.currentSessionOrNull() ?: error("Supabase session not established")
    }

    @Serializable
    private data class KakaoLoginRequest(val access_token: String)

    @Serializable
    private data class KakaoLoginResponse(
        val access_token: String,
        val refresh_token: String,
    )

    /** Kakao — Native SDK access_token → Edge Function `kakao-login` 교환. */
    suspend fun signInWithKakao(context: Context): Result<UserSession> = runCatching {
        val token = suspendCancellableCoroutine<OAuthToken> { cont ->
            val callback: (OAuthToken?, Throwable?) -> Unit = { t, e ->
                if (e != null) cont.resumeWithException(e)
                else if (t != null) cont.resume(t)
                else cont.resumeWithException(IllegalStateException("Kakao token null"))
            }
            if (UserApiClient.instance.isKakaoTalkLoginAvailable(context)) {
                UserApiClient.instance.loginWithKakaoTalk(context, callback = callback)
            } else {
                UserApiClient.instance.loginWithKakaoAccount(context, callback = callback)
            }
        }

        val response = supabase.functions.invoke(
            function = "kakao-login",
            body = KakaoLoginRequest(access_token = token.accessToken),
        )
        val text = response.bodyAsText()
        val parsed = Json { ignoreUnknownKeys = true }.decodeFromString(
            KakaoLoginResponse.serializer(),
            text,
        )
        supabase.auth.refreshSession(parsed.refresh_token)
        supabase.auth.currentSessionOrNull() ?: error("Kakao session not established")
    }

    /** Apple — Supabase OAuth hosted page URL (CustomTabs 로 caller 가 open). */
    fun appleSignInUrl(redirectTo: String = "smit://auth/callback"): String {
        val encoded = URLEncoder.encode(redirectTo, "UTF-8")
        return "${BuildConfig.SUPABASE_URL}/auth/v1/authorize?provider=apple&redirect_to=$encoded"
    }
}
