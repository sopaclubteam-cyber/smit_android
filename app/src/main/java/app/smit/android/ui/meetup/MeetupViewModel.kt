package app.smit.android.ui.meetup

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
import java.time.OffsetDateTime
import java.time.format.DateTimeFormatter
import javax.inject.Inject

enum class MeetupPreset(val label: String, val code: String) {
    AFTER_WORK("오늘 퇴근 후", "after_work"),
    WEEKEND_BRUNCH("주말 브런치", "weekend_brunch"),
    HAN_RIVER("한강 산책", "han_river"),
    NEARBY_CAFE("근처 카페", "nearby_cafe"),
    CUSTOM("직접 입력", "custom"),
}

@HiltViewModel
class MeetupViewModel @Inject constructor(
    private val supabase: SupabaseClient,
    private val eventLogger: EventLogger,
) : ViewModel() {

    @Serializable
    data class MeetupRow(
        val id: String,
        @SerialName("match_id") val matchId: String,
        @SerialName("proposed_by") val proposedBy: String? = null,
        val preset: String? = null,
        val location: String? = null,
        @SerialName("meetup_time") val meetupTime: String? = null,
        val status: String = "proposed",
        @SerialName("confirmed_at") val confirmedAt: String? = null,
        @SerialName("created_at") val createdAt: String? = null,
    )

    @Serializable
    private data class MeetupInsert(
        @SerialName("match_id") val matchId: String,
        @SerialName("proposed_by") val proposedBy: String,
        val preset: String,
        val location: String?,
        @SerialName("location_lat") val locationLat: Double?,
        @SerialName("location_lng") val locationLng: Double?,
        @SerialName("meetup_time") val meetupTime: String,
    )

    data class ProposeState(
        val selectedPreset: MeetupPreset? = null,
        val customLocation: String = "",
        val meetupTime: String = "",
        val isLoading: Boolean = false,
        val proposedMeetupId: String? = null,
        val error: String? = null,
    )

    data class DetailState(
        val meetup: MeetupRow? = null,
        val isLoading: Boolean = true,
        val chatUnlocked: Boolean = false,
        val error: String? = null,
    )

    private val _proposeState = MutableStateFlow(ProposeState())
    val proposeState: StateFlow<ProposeState> = _proposeState.asStateFlow()

    private val _detailState = MutableStateFlow(DetailState())
    val detailState: StateFlow<DetailState> = _detailState.asStateFlow()

    fun selectPreset(preset: MeetupPreset) { _proposeState.value = _proposeState.value.copy(selectedPreset = preset) }
    fun setLocation(v: String) { _proposeState.value = _proposeState.value.copy(customLocation = v) }
    fun setMeetupTime(v: String) { _proposeState.value = _proposeState.value.copy(meetupTime = v) }

    fun proposeMeetup(matchId: String) {
        val s = _proposeState.value
        val preset = s.selectedPreset ?: return
        _proposeState.value = s.copy(isLoading = true)
        viewModelScope.launch {
            eventLogger.log(SmitEvent.MeetupProposed, mapOf("preset" to preset.code, "match_id" to matchId))
            if (!SupabaseClientProvider.isConfigured) {
                _proposeState.value = s.copy(isLoading = false, proposedMeetupId = "mock-meetup-1")
                return@launch
            }
            runCatching {
                val myId = supabase.auth.currentUserOrNull()?.id ?: error("로그인 필요")
                val time = s.meetupTime.ifBlank {
                    OffsetDateTime.now().plusHours(2).format(DateTimeFormatter.ISO_OFFSET_DATE_TIME)
                }
                val resp = supabase.from("meetups").insert(
                    MeetupInsert(
                        matchId = matchId,
                        proposedBy = myId,
                        preset = preset.code,
                        location = s.customLocation.ifBlank { preset.label },
                        locationLat = null,
                        locationLng = null,
                        meetupTime = time,
                    )
                ) { select(); single() }.decodeSingle<MeetupRow>()
                resp.id
            }.fold(
                onSuccess = { id -> _proposeState.value = _proposeState.value.copy(isLoading = false, proposedMeetupId = id) },
                onFailure = { _proposeState.value = _proposeState.value.copy(isLoading = false, error = it.message) },
            )
        }
    }

    fun loadMeetupDetail(meetupId: String) {
        viewModelScope.launch {
            if (!SupabaseClientProvider.isConfigured) {
                _detailState.value = DetailState(
                    meetup = MeetupRow(id = meetupId, matchId = "mock", status = "confirmed", meetupTime = OffsetDateTime.now().plusHours(1).toString()),
                    isLoading = false,
                )
                return@launch
            }
            runCatching {
                supabase.from("meetups").select { filter { eq("id", meetupId) }; limit(1) }
                    .decodeList<MeetupRow>().firstOrNull()
            }.fold(
                onSuccess = { row ->
                    val chatUnlocked = row?.let { isChatUnlocked(it) } ?: false
                    _detailState.value = DetailState(meetup = row, isLoading = false, chatUnlocked = chatUnlocked)
                },
                onFailure = { _detailState.value = DetailState(isLoading = false, error = it.message) },
            )
        }
    }

    /** 채팅 잠금 해제: 약속 30분 전 또는 만남 후 24h. */
    private fun isChatUnlocked(meetup: MeetupRow): Boolean {
        val time = meetup.meetupTime ?: return false
        return runCatching {
            val meetupDt = OffsetDateTime.parse(time)
            val now = OffsetDateTime.now()
            now.isAfter(meetupDt.minusMinutes(30))
        }.getOrElse { false }
    }
}
