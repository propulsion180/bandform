package xyz.wmmp.bandform_android.ui.requests

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import xyz.wmmp.bandform.fragment.JoinRequestFields
import xyz.wmmp.bandform.fragment.MeFields
import xyz.wmmp.bandform.type.RequestStatus
import xyz.wmmp.bandform_android.data.Outcome
import xyz.wmmp.bandform_android.di.AppContainer
import xyz.wmmp.bandform_android.ui.UiState

/** A pending join request received by a band the current user owns. */
data class ManagedRequest(val bandName: String, val request: JoinRequestFields)

class RequestsViewModel(private val container: AppContainer, user: MeFields) : ViewModel() {
    private val uid = user.id
    private val ownedBands = user.bandMemberships.filterNotNull()
        .map { it.band }
        .filter { it.owner?.id == uid }
        .distinctBy { it.id }

    val hasOwnedBands: Boolean get() = ownedBands.isNotEmpty()

    var mine by mutableStateOf<UiState<List<JoinRequestFields>>>(UiState.Loading)
        private set
    var managing by mutableStateOf<UiState<List<ManagedRequest>>>(UiState.Data(emptyList()))
        private set
    var actionMessage by mutableStateOf<String?>(null)

    init { load() }

    fun load() {
        loadMine()
        loadManaging()
    }

    private fun loadMine() {
        viewModelScope.launch {
            mine = UiState.Loading
            mine = when (val r = container.requestRepository.userJoinRequests(uid)) {
                is Outcome.Success -> UiState.Data(r.data)
                is Outcome.Failure -> UiState.Error(r.message)
            }
        }
    }

    private fun loadManaging() {
        if (ownedBands.isEmpty()) { managing = UiState.Data(emptyList()); return }
        viewModelScope.launch {
            managing = UiState.Loading
            val all = mutableListOf<ManagedRequest>()
            for (b in ownedBands) {
                when (val r = container.requestRepository.bandJoinRequests(b.id)) {
                    is Outcome.Success -> all += r.data
                        .filter { it.status == RequestStatus.PENDING && !it.invitedByBand }
                        .map { ManagedRequest(b.name, it) }
                    is Outcome.Failure -> { managing = UiState.Error(r.message); return@launch }
                }
            }
            managing = UiState.Data(all)
        }
    }

    fun acceptInvite(id: String) = act { container.requestRepository.accept(id, null) }
    fun acceptRequest(id: String, role: String?) = act { container.requestRepository.accept(id, role?.takeIf { it.isNotBlank() }) }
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
