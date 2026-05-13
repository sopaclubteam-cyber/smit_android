package app.smit.android

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.navigation.compose.rememberNavController
import app.smit.android.data.SupabaseClientProvider
import app.smit.android.service.EventLogger
import app.smit.android.service.SmitEvent
import app.smit.android.ui.nav.SmitNavHost
import app.smit.android.ui.theme.SmitTheme
import com.google.firebase.messaging.FirebaseMessaging
import dagger.hilt.android.AndroidEntryPoint
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.handleDeeplinks
import io.github.jan.supabase.postgrest.from
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.serialization.Serializable
import javax.inject.Inject

@Serializable
private data class FcmTokenUpdate(val fcm_token: String)

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject lateinit var eventLogger: EventLogger
    @Inject lateinit var supabase: SupabaseClient

    private val notifPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* result ignored — 거부해도 앱 동작은 가능 */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // Apple OAuth callback (cold start): deep link → fragment 파싱 → 세션 set
        supabase.handleDeeplinks(intent)
        eventLogger.log(SmitEvent.AppOpened)
        requestNotificationPermissionIfNeeded()
        registerFcmToken()
        setContent {
            SmitTheme {
                val nav = rememberNavController()
                SmitNavHost(navController = nav)
            }
        }
    }

    /** Apple OAuth callback (warm start, singleTask) — 기존 인스턴스에 새 intent 전달. */
    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        supabase.handleDeeplinks(intent)
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
        val granted = ContextCompat.checkSelfPermission(
            this, Manifest.permission.POST_NOTIFICATIONS,
        ) == PackageManager.PERMISSION_GRANTED
        if (!granted) {
            notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    /** FCM 토큰 → Supabase profiles.fcm_token. */
    private fun registerFcmToken() {
        if (!SupabaseClientProvider.isConfigured) return
        CoroutineScope(Dispatchers.IO).launch {
            runCatching {
                val token = FirebaseMessaging.getInstance().token.await()
                val client = SupabaseClientProvider.client
                val uid = client.auth.currentUserOrNull()?.id ?: return@launch
                client.from("profiles").update(FcmTokenUpdate(fcm_token = token)) {
                    filter { eq("user_id", uid) }
                }
            }
        }
    }
}
