package app.smit.android.ui.history

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.smit.android.data.SupabaseClientProvider
import app.smit.android.ui.theme.SmitCharcoal
import app.smit.android.ui.theme.SmitCharcoalSoft
import app.smit.android.ui.theme.SmitCream
import app.smit.android.ui.theme.SmitGray
import app.smit.android.ui.theme.SmitGreen
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.from
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
private data class MeetupHistoryRow(
    val id: String,
    @SerialName("match_id") val matchId: String,
    val preset: String? = null,
    val location: String? = null,
    @SerialName("meetup_time") val meetupTime: String? = null,
    val status: String,
    @SerialName("created_at") val createdAt: String? = null,
)

/**
 * 만남 이력 화면 — 본인 만남만 표시 (개수 비공개).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MeetupsHistoryScreen(onBack: () -> Unit) {
    var items by remember { mutableStateOf<List<MeetupHistoryRow>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        if (!SupabaseClientProvider.isConfigured) {
            items = listOf(
                MeetupHistoryRow(id = "h1", matchId = "m1", preset = "nearby_cafe", location = "근처 카페", meetupTime = "2025-05-10T15:00:00+09:00", status = "done"),
            )
            isLoading = false
            return@LaunchedEffect
        }
        CoroutineScope(Dispatchers.IO).launch {
            runCatching {
                val client = SupabaseClientProvider.client
                val uid = client.auth.currentUserOrNull()?.id ?: return@launch
                client.from("meetups").select {
                    filter { eq("proposed_by", uid) }
                    order("created_at", io.github.jan.supabase.postgrest.query.Order.DESCENDING)
                }.decodeList<MeetupHistoryRow>()
            }.fold(
                onSuccess = { rows ->
                    items = rows
                    isLoading = false
                },
                onFailure = { isLoading = false },
            )
        }
    }

    Scaffold(
        containerColor = SmitCharcoal,
        topBar = {
            TopAppBar(
                title = { Text("만남 이력", color = SmitCream, fontWeight = FontWeight.SemiBold) },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "뒤로", tint = SmitCream) }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = SmitCharcoal),
            )
        },
    ) { padding ->
        if (items.isEmpty() && !isLoading) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                Text("아직 만남 이력이 없어요", color = SmitGray)
            }
            return@Scaffold
        }
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding).background(SmitCharcoal).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            items(items, key = { it.id }) { meetup ->
                Surface(color = SmitCharcoalSoft, shape = MaterialTheme.shapes.medium) {
                    Row(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(meetup.preset?.replace("_", " ") ?: "약속", color = SmitCream, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                            meetup.meetupTime?.let { Text(it.take(10), color = SmitGray, style = MaterialTheme.typography.bodySmall) }
                        }
                        val (label, color) = when (meetup.status) {
                            "done" -> "완료" to SmitGreen
                            "confirmed" -> "확정" to SmitGreen
                            "no_show" -> "노쇼" to MaterialTheme.colorScheme.error
                            "cancelled" -> "취소" to SmitGray
                            else -> meetup.status to SmitGray
                        }
                        Text(label, color = color, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
