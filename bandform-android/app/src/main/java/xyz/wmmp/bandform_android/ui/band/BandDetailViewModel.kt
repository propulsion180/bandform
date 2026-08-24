package xyz.wmmp.bandform_android.ui.band

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import xyz.wmmp.bandform.fragment.BandDetailFields
import xyz.wmmp.bandform.fragment.JoinRequestFields
import xyz.wmmp.bandform.fragment.UserSummary
import xyz.wmmp.bandform.type.RequestStatus
import xyz.wmmp.bandform_android.data.Outcome
import xyz.wmmp.bandform_android.di.AppContainer
import xyz.wmmp.bandform_android.ui.UiState

class BandDetailViewModel(private val container: AppContainer, private val bandId: String) : ViewModel() {
    var state by mutableStateOf<UiState<BandDetailFields?>>(UiState.Loading)
        private set

    /** Transient banner text after an action (success or error). */
    var actionMessage by mutableStateOf<String?>(null)

    // --- owner management state ---
    var requests by mutableStateOf<List<JoinRequestFields>>(emptyList())
        private set
    var candidatePositionId by mutableStateOf<String?>(null)
        private set
    var candidates by mutableStateOf<UiState<List<UserSummary>>>(UiState.Data(emptyList()))
        private set

    init { load() }

    fun load() {
        viewModelScope.launch {
            state = UiState.Loading
            state = when (val r = container.bandRepository.band(bandId)) {
                is Outcome.Success -> UiState.Data(r.data)
                is Outcome.Failure -> UiState.Error(r.message)
            }
        }
    }

    /** Incoming join requests for this band; only succeeds for the owner/admin. */
    fun loadRequests() {
        viewModelScope.launch {
            when (val r = container.requestRepository.bandJoinRequests(bandId)) {
                is Outcome.Success -> requests = r.data.filter { it.status == RequestStatus.PENDING && !it.invitedByBand }
                is Outcome.Failure -> Unit // not owner / not permitted -> leave empty
            }
        }
    }

    fun requestToJoin(currentUserId: String, positionId: String, instrumentName: String?, message: String?) = manage(null, "Request sent!") {
        container.requestRepository.createJoinRequest(
            uid = currentUserId, bid = bandId, positionId = positionId,
            // The backend NPEs on a null list, so always send a non-null one.
            interestedInstruments = listOfNotNull(instrumentName?.takeIf { it.isNotBlank() }),
            message = message?.takeIf { it.isNotBlank() },
        )
    }

    fun createPosition(instrument: String, description: String) = manage(null, "Position added") {
        container.bandRepository.createBandPosition(bandId, instrument.trim(), description.trim())
    }

    fun findCandidates(positionId: String) {
        candidatePositionId = positionId
        viewModelScope.launch {
            candidates = UiState.Loading
            candidates = when (val r = container.bandRepository.recommendUsers(positionId, false, true, true, true, 0)) {
                is Outcome.Success -> UiState.Data(r.data)
                is Outcome.Failure -> UiState.Error(r.message)
            }
        }
    }

    fun clearCandidates() {
        candidatePositionId = null
        candidates = UiState.Data(emptyList())
    }

    fun invite(positionId: String, userId: String, role: String) = manage({ clearCandidates() }, "Invite sent") {
        container.requestRepository.inviteToBand(bandId, positionId, userId, role.trim().ifBlank { "Member" }, null)
    }

    fun acceptRequest(id: String, role: String?) = manage(null, null) {
        container.requestRepository.accept(id, role?.takeIf { it.isNotBlank() })
    }

    fun rejectRequest(id: String) = manage(null, null) {
        container.requestRepository.reject(id)
    }

    fun removeMember(memberId: String) = manage(null, "Member removed") {
        container.requestRepository.deleteBandMember(memberId)
    }

    fun leaveBand(memberId: String, onLeft: () -> Unit) {
        viewModelScope.launch {
            when (val r = container.requestRepository.deleteBandMember(memberId)) {
                is Outcome.Success -> onLeft()
                is Outcome.Failure -> actionMessage = r.message
            }
        }
    }

    /** Runs a mutation, then reloads the band + requests; optional side-effect and success banner. */
    private fun manage(sideEffect: (() -> Unit)?, successMsg: String?, block: suspend () -> Outcome<*>) {
        viewModelScope.launch {
            actionMessage = null
            when (val r = block()) {
                is Outcome.Success -> {
                    sideEffect?.invoke()
                    load()
                    loadRequests()
                    if (successMsg != null) actionMessage = successMsg
                }
                is Outcome.Failure -> actionMessage = r.message
            }
        }
    }
}
