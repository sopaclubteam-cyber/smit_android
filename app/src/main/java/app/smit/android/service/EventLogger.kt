package app.smit.android.service

import android.util.Log
import app.smit.android.BuildConfig
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.from
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import javax.inject.Inject
import javax.inject.Singleton

/**
 * SMIT 운영용 이벤트 로거 — 5축 이벤트 커널.
 *
 * 5 이벤트 축 (master spec §7 운영 KPI):
 *   signup / match / meetup_propose / meetup_done / purchase
 *
 * 정책:
 *   - userId 자동 첨부 (auth.uid()).
 *   - 실패 silent — UI 영향 없음.
 *   - SupervisorJob — 자식 코루틴 실패가 부모를 죽이지 않도록 (룩팅 패턴).
 */
@Singleton
class EventLogger @Inject constructor(
    private val supabase: SupabaseClient,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun log(
        event: SmitEvent,
        properties: Map<String, String> = emptyMap(),
        severity: SmitSeverity = event.defaultSeverity,
    ) {
        scope.launch {
            runCatching {
                val userId = supabase.auth.currentUserOrNull()?.id
                val payload = buildPayload(properties)

                supabase.from("app_events").insert(
                    AppEventRow(
                        userId = userId,
                        eventType = event.eventType.serial,
                        eventName = event.eventName,
                        severity = severity.serial,
                        payload = payload,
                        appVersion = BuildConfig.VERSION_NAME,
                        platform = "android",
                    ),
                )
                Log.d(TAG, "logged: ${event.eventName} severity=${severity.serial}")
            }.onFailure {
                Log.w(TAG, "log failed: ${event.eventName}", it)
            }
        }
    }

    private fun buildPayload(props: Map<String, String>): JsonElement? {
        if (props.isEmpty()) return null
        return JsonObject(props.mapValues { JsonPrimitive(it.value) })
    }

    companion object { private const val TAG = "SmitEventLogger" }
}

@Serializable
private data class AppEventRow(
    @SerialName("user_id") val userId: String?,
    @SerialName("event_type") val eventType: String,
    @SerialName("event_name") val eventName: String,
    val severity: String,
    val payload: JsonElement?,
    @SerialName("app_version") val appVersion: String,
    val platform: String,
)

/**
 * SMIT 핵심 이벤트 카탈로그.
 *
 * 5축: signup / match / meetup_propose / meetup_done / purchase
 */
enum class SmitEvent(
    val eventType: SmitEventType,
    val eventName: String,
    val defaultSeverity: SmitSeverity = SmitSeverity.INFO,
) {
    // ── App lifecycle
    AppOpened(SmitEventType.View, "app_opened"),
    FcmTokenSynced(SmitEventType.View, "fcm_token_synced"),

    // ── 축 1: 가입
    SignupComplete(SmitEventType.Signup, "signup_complete"),

    // ── 축 2: 매칭
    MeetIntentSent(SmitEventType.Match, "meet_intent_sent"),
    MatchCreated(SmitEventType.Match, "match_created"),

    // ── 축 3: 약속 제안
    MeetupProposed(SmitEventType.MeetupPropose, "meetup_proposed"),
    MeetupConfirmed(SmitEventType.MeetupPropose, "meetup_confirmed"),

    // ── 축 4: 만남 완료
    MeetupDone(SmitEventType.MeetupDone, "meetup_done"),
    FeedbackSubmitted(SmitEventType.MeetupDone, "feedback_submitted"),
    NoShowReported(SmitEventType.MeetupDone, "no_show_reported", SmitSeverity.WARNING),

    // ── 축 5: 결제
    PurchaseComplete(SmitEventType.Purchase, "purchase_complete"),

    // ── 일반 에러
    AppError(SmitEventType.Error, "app_error", SmitSeverity.ERROR),
}

enum class SmitEventType(val serial: String) {
    Signup("signup"),
    View("view"),
    Match("match"),
    MeetupPropose("meetup_propose"),
    MeetupDone("meetup_done"),
    Purchase("purchase"),
    Error("error"),
}

enum class SmitSeverity(val serial: String) {
    INFO("info"),
    WARNING("warning"),
    ERROR("error"),
    FATAL("fatal"),
}
