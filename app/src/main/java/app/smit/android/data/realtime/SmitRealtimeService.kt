package app.smit.android.data.realtime

import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.annotations.SupabaseExperimental
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.filter.FilterOperation
import io.github.jan.supabase.postgrest.query.filter.FilterOperator
import io.github.jan.supabase.realtime.selectAsFlow
import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import javax.inject.Inject
import javax.inject.Singleton

/**
 * SMIT Supabase Realtime stream.
 *
 * 구독 대상:
 *   - temp_chats (INSERT) — 임시 채팅 메시지
 *   - meetups (UPDATE) — 약속 상태 변경 (proposed → confirmed → active → done)
 */
@Singleton
class SmitRealtimeService @Inject constructor(
    private val client: SupabaseClient,
) {

    @Serializable
    data class TempChatRow(
        val id: String,
        @SerialName("meetup_id") val meetupId: String,
        @SerialName("sender_id") val senderId: String,
        val message: String,
        @SerialName("sent_at") val sentAt: String? = null,
        @SerialName("expires_at") val expiresAt: String? = null,
    )

    @Serializable
    data class MeetupRow(
        val id: String,
        @SerialName("match_id") val matchId: String,
        @SerialName("proposed_by") val proposedBy: String? = null,
        val preset: String? = null,
        val location: String? = null,
        @SerialName("location_lat") val locationLat: Double? = null,
        @SerialName("location_lng") val locationLng: Double? = null,
        @SerialName("meetup_time") val meetupTime: String? = null,
        val status: String,
        @SerialName("confirmed_at") val confirmedAt: String? = null,
        @SerialName("created_at") val createdAt: String? = null,
    )

    @Serializable
    data class MatchRow(
        val id: String,
        @SerialName("user_a") val userA: String,
        @SerialName("user_b") val userB: String,
        val status: String,
        @SerialName("created_at") val createdAt: String? = null,
    )

    /** 특정 meetupId 의 임시 채팅 메시지 스트림. */
    @OptIn(SupabaseExperimental::class)
    fun tempChatsFlow(meetupId: String): Flow<List<TempChatRow>> =
        client.from("temp_chats").selectAsFlow(
            primaryKey = TempChatRow::id,
            filter = FilterOperation("meetup_id", FilterOperator.EQ, meetupId),
        )

    /** 특정 meetupId 의 약속 상태 변경 스트림. */
    @OptIn(SupabaseExperimental::class)
    fun meetupStatusFlow(meetupId: String): Flow<List<MeetupRow>> =
        client.from("meetups").selectAsFlow(
            primaryKey = MeetupRow::id,
            filter = FilterOperation("id", FilterOperator.EQ, meetupId),
        )

    /** 본인이 user_a 인 매칭 스트림. */
    @OptIn(SupabaseExperimental::class)
    fun matchesAsUserAFlow(myUserId: String): Flow<List<MatchRow>> =
        client.from("matches").selectAsFlow(
            primaryKey = MatchRow::id,
            filter = FilterOperation("user_a", FilterOperator.EQ, myUserId),
        )

    /** 본인이 user_b 인 매칭 스트림. */
    @OptIn(SupabaseExperimental::class)
    fun matchesAsUserBFlow(myUserId: String): Flow<List<MatchRow>> =
        client.from("matches").selectAsFlow(
            primaryKey = MatchRow::id,
            filter = FilterOperation("user_b", FilterOperator.EQ, myUserId),
        )
}
