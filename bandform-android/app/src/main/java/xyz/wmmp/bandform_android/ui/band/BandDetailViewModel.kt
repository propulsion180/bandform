package xyz.wmmp.bandform_android.ui.band

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import xyz.wmmp.bandform.fragment.BandDetailFields
import xyz.wmmp.bandform_android.data.Outcome
import xyz.wmmp.bandform_android.di.AppContainer
import xyz.wmmp.bandform_android.ui.UiState

class BandDetailViewModel(private val container: AppContainer, private val bandId: String) : ViewModel() {
    var state by mutableStateOf<UiState<BandDetailFields?>>(UiState.Loading)
        private set

    /** Transient banner text after a join request (success or error). */
    var actionMessage by mutableStateOf<String?>(null)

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

    fun requestToJoin(currentUserId: String, positionId: String, message: String?) {
        viewModelScope.launch {
            actionMessage = null
            val r = container.requestRepository.createJoinRequest(
                uid = currentUserId, bid = bandId, positionId = positionId,
                interestedInstruments = null, message = message?.takeIf { it.isNotBlank() },
            )
            actionMessage = when (r) {
                is Outcome.Success -> "Request sent!"
                is Outcome.Failure -> r.message
            }
        }
    }
}
