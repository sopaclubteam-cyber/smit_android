package app.smit.android.ui.chat

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.smit.android.data.SupabaseClientProvider
import app.smit.android.data.realtime.SmitRealtimeService
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.from
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import javax.inject.Inject

@HiltViewModel
class TempChatViewModel @Inject constructor(
    private val supabase: SupabaseClient,
    private val realtimeService: SmitRealtimeService,
) : ViewModel() {

    @Serializable
    private data class ChatInsert(
        @SerialName("meetup_id") val meetupId: String,
        @SerialName("sender_id") val senderId: String,
        val message: String,
    )

    data class UiState(
        val messages: List<SmitRealtimeService.TempChatRow> = emptyList(),
        val inputText: String = "",
        val isSending: Boolean = false,
        val myUserId: String? = null,
        val error: String? = null,
    )

    private val _state = MutableStateFlow(UiState())
    val state: StateFlow<UiState> = _state.asStateFlow()

    fun init(meetupId: String) {
        // 본인 userId 로드
        viewModelScope.launch {
            val uid = if (SupabaseClientProvider.isConfigured)
                supabase.auth.currentUserOrNull()?.id
            else "mock-me"
            _state.value = _state.value.copy(myUserId = uid)
        }

        // Realtime 구독
        viewModelScope.launch {
            realtimeService.tempChatsFlow(meetupId)
                .catch { _state.value = _state.value.copy(error = it.message) }
                .collect { msgs ->
                    _state.value = _state.value.copy(messages = msgs.sortedBy { it.sentAt })
                }
        }
    }

    fun setInput(text: String) { _state.value = _state.value.copy(inputText = text) }

    fun sendMessage(meetupId: String) {
        val text = _state.value.inputText.trim()
        if (text.isBlank() || _state.value.isSending) return
        _state.value = _state.value.copy(isSending = true, inputText = "")

        viewModelScope.launch {
            if (!SupabaseClientProvider.isConfigured) {
                val mock = SmitRealtimeService.TempChatRow(
                    id = "mock-${System.currentTimeMillis()}",
                    meetupId = meetupId,
                    senderId = "mock-me",
                    message = text,
                )
                _state.value = _state.value.copy(
                    messages = _state.value.messages + mock,
                    isSending = false,
                )
                return@launch
            }
            runCatching {
                val uid = supabase.auth.currentUserOrNull()?.id ?: error("로그인 필요")
                supabase.from("temp_chats").insert(
                    ChatInsert(meetupId = meetupId, senderId = uid, message = text)
                )
            }.onFailure { _state.value = _state.value.copy(error = it.message, isSending = false) }
                .onSuccess { _state.value = _state.value.copy(isSending = false) }
        }
    }
}
