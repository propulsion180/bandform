package xyz.wmmp.bandform_android.ui.requests

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import xyz.wmmp.bandform.fragment.JoinRequestFields
import xyz.wmmp.bandform_android.data.Outcome
import xyz.wmmp.bandform_android.di.AppContainer
import xyz.wmmp.bandform_android.ui.UiState

class RequestsViewModel(private val container: AppContainer, private val uid: String) : ViewModel() {
    var state by mutableStateOf<UiState<List<JoinRequestFields>>>(UiState.Loading)
        private set
    var actionMessage by mutableStateOf<String?>(null)

    init { load() }

    fun load() {
        viewModelScope.launch {
            state = UiState.Loading
            state = when (val r = container.requestRepository.userJoinRequests(uid)) {
                is Outcome.Success -> UiState.Data(r.data)
                is Outcome.Failure -> UiState.Error(r.message)
            }
        }
    }

    fun accept(id: String) = act { container.requestRepository.accept(id, null) }
    fun reject(id: String) = act { container.requestRepository.reject(id) }
    fun cancel(id: String) = act { container.requestRepository.delete(id) }

    private fun act(block: suspend () -> Outcome<Unit>) {
        viewModelScope.launch {
            actionMessage = null
            when (val r = block()) {
                is Outcome.Success -> load()
                is Outcome.Failure -> actionMessage = r.message
            }
        }
    }
}
