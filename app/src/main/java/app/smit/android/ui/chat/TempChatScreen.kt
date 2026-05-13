package app.smit.android.ui.chat

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.smit.android.ui.theme.SmitCharcoal
import app.smit.android.ui.theme.SmitCharcoalSoft
import app.smit.android.ui.theme.SmitCream
import app.smit.android.ui.theme.SmitGray
import app.smit.android.ui.theme.SmitMint

/**
 * 임시 채팅 — 약속 30분 전 ~ 만남 후 24h.
 * Supabase Realtime (temp_chats INSERT).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TempChatScreen(
    meetupId: String,
    onFeedback: (targetUserId: String) -> Unit,
    onBack: () -> Unit,
    vm: TempChatViewModel = hiltViewModel(),
) {
    val state by vm.state.collectAsStateWithLifecycle()
    val listState = rememberLazyListState()

    LaunchedEffect(meetupId) { vm.init(meetupId) }
    LaunchedEffect(state.messages.size) {
        if (state.messages.isNotEmpty()) listState.animateScrollToItem(state.messages.size - 1)
    }

    Scaffold(
        containerColor = SmitCharcoal,
        topBar = {
            TopAppBar(
                title = { Text("임시 채팅", color = SmitCream, fontWeight = FontWeight.SemiBold) },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "뒤로", tint = SmitCream) }
                },
                actions = {
                    TextButton(onClick = { onFeedback("unknown") }) {
                        Text("피드백", color = SmitMint, style = MaterialTheme.typography.labelLarge)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = SmitCharcoal),
            )
        },
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding).imePadding()) {
            LazyColumn(
                state = listState,
                modifier = Modifier.weight(1f).padding(horizontal = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item { Spacer(Modifier.height(8.dp)) }
                items(state.messages, key = { it.id }) { msg ->
                    val isMe = msg.senderId == state.myUserId
                    MessageBubble(text = msg.message, isMe = isMe)
                }
                item { Spacer(Modifier.height(8.dp)) }
            }

            // 입력 창
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(SmitCharcoalSoft)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedTextField(
                    value = state.inputText,
                    onValueChange = vm::setInput,
                    placeholder = { Text("메시지 입력", color = SmitGray) },
                    modifier = Modifier.weight(1f),
                    maxLines = 3,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = SmitCream,
                        unfocusedTextColor = SmitCream,
                        focusedBorderColor = SmitMint,
                        unfocusedBorderColor = SmitGray,
                        cursorColor = SmitMint,
                    ),
                )
                IconButton(
                    onClick = { vm.sendMessage(meetupId) },
                    enabled = state.inputText.trim().isNotBlank() && !state.isSending,
                ) {
                    Icon(Icons.AutoMirrored.Filled.Send, "전송", tint = if (state.inputText.isNotBlank()) SmitMint else SmitGray)
                }
            }
        }
    }
}

@Composable
private fun MessageBubble(text: String, isMe: Boolean) {
    Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = if (isMe) Alignment.CenterEnd else Alignment.CenterStart,
    ) {
        Surface(
            color = if (isMe) SmitMint else SmitCharcoalSoft,
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier.widthIn(max = 260.dp),
        ) {
            Text(
                text = text,
                color = if (isMe) SmitCharcoal else SmitCream,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            )
        }
    }
}
