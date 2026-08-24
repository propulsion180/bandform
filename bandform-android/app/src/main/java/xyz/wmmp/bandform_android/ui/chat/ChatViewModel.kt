package xyz.wmmp.bandform_android.ui.chat

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import xyz.wmmp.bandform.fragment.MessageFields
import xyz.wmmp.bandform_android.data.Outcome
import xyz.wmmp.bandform_android.di.AppContainer

class ChatViewModel(private val container: AppContainer, private val bandId: String) : ViewModel() {
    var messages by mutableStateOf<List<MessageFields>>(emptyList())
        private set
    var loading by mutableStateOf(true)
        private set
    var error by mutableStateOf<String?>(null)
        private set
    var sending by mutableStateOf(false)
        private set

    init {
        loadHistory()
        subscribe()
    }

    private fun loadHistory() {
        viewModelScope.launch {
            loading = true
            when (val r = container.chatRepository.messages(bandId)) {
                is Outcome.Success -> messages = r.data.sortedBy { it.id.toLongOrNull() ?: 0L }
                is Outcome.Failure -> error = r.message
            }
            loading = false
        }
    }

    private fun subscribe() {
        viewModelScope.launch {
            runCatching {
                container.chatRepository.liveMessages(bandId).collect { incoming -> append(incoming) }
            }
            // A WS failure is non-fatal: history + send still work; pull-to-refresh
            // via reopening the screen re-queries.
        }
    }

    private fun append(msg: MessageFields) {
        if (messages.none { it.id == msg.id }) {
            messages = (messages + msg).sortedBy { it.id.toLongOrNull() ?: 0L }
        }
    }

    fun send(body: String) {
        val trimmed = body.trim()
        if (trimmed.isEmpty() || sending) return
        viewModelScope.launch {
            sending = true
            when (val r = container.chatRepository.send(bandId, trimmed)) {
                is Outcome.Success -> append(r.data) // also arrives via subscription; deduped
                is Outcome.Failure -> error = r.message
            }
            sending = false
        }
    }
}
