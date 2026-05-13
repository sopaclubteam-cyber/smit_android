package app.smit.android.service

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import app.smit.android.MainActivity
import app.smit.android.data.SupabaseClientProvider
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.from
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.serialization.Serializable

/**
 * FCM 수신 서비스 (룩팅/AFTER 패턴 mirror).
 *
 * 알림 카테고리:
 *   - match        매칭 성사 (상호 만나자)
 *   - meetup       약속 제안 / 확정 / 30분 전
 *   - chat         임시 채팅 메시지
 *   - feedback     피드백 요청
 *   - system       시스템 공지
 *   - marketing    마케팅 (opt-out 가능)
 */
@Serializable
private data class FcmTokenUpdate(val fcm_token: String)

class SmitMessagingService : FirebaseMessagingService() {

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        ensureChannels()
        if (!SupabaseClientProvider.isConfigured) return
        CoroutineScope(Dispatchers.IO).launch {
            runCatching {
                val client = SupabaseClientProvider.client
                val uid = client.auth.currentUserOrNull()?.id ?: return@launch
                client.from("profiles").update(FcmTokenUpdate(fcm_token = token)) {
                    filter { eq("user_id", uid) }
                }
            }
        }
    }

    override fun onMessageReceived(message: RemoteMessage) {
        super.onMessageReceived(message)
        ensureChannels()
        val data = message.data
        val category = data["category"] ?: "system"
        val title = message.notification?.title ?: data["title"] ?: "스밋"
        val body = message.notification?.body ?: data["body"] ?: ""
        val channelId = channelIdFor(category)

        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra("category", category)
            putExtra("payload", data["payload"])
        }
        val pending = PendingIntent.getActivity(
            this, 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val builder = NotificationCompat.Builder(this, channelId)
            .setContentTitle(title)
            .setContentText(body)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setAutoCancel(true)
            .setContentIntent(pending)

        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.notify(message.messageId.hashCode(), builder.build())
    }

    private fun channelIdFor(category: String): String = when (category) {
        "match" -> "smit_match"
        "meetup" -> "smit_meetup"
        "chat" -> "smit_chat"
        "feedback" -> "smit_feedback"
        "marketing" -> "smit_marketing"
        else -> "smit_system"
    }

    private fun ensureChannels() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        listOf(
            "smit_match" to "매칭",
            "smit_meetup" to "약속",
            "smit_chat" to "채팅",
            "smit_feedback" to "피드백",
            "smit_marketing" to "마케팅",
            "smit_system" to "시스템",
        ).forEach { (id, name) ->
            if (nm.getNotificationChannel(id) == null) {
                nm.createNotificationChannel(
                    NotificationChannel(id, name, NotificationManager.IMPORTANCE_DEFAULT),
                )
            }
        }
    }

    companion object {
        suspend fun syncTokenToProfile(): Boolean {
            if (!SupabaseClientProvider.isConfigured) return false
            return runCatching {
                val token = com.google.firebase.messaging.FirebaseMessaging
                    .getInstance().token.await()
                val client = SupabaseClientProvider.client
                val uid = client.auth.currentUserOrNull()?.id ?: return@runCatching false
                client.from("profiles").update(FcmTokenUpdate(fcm_token = token)) {
                    filter { eq("user_id", uid) }
                }
                true
            }.getOrElse {
                android.util.Log.w("SmitMessagingService", "syncTokenToProfile failed: ${it.message}")
                false
            }
        }
    }
}
