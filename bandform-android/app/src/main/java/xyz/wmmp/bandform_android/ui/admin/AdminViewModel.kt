package xyz.wmmp.bandform_android.ui.admin

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import xyz.wmmp.bandform.AdminUsersQuery
import xyz.wmmp.bandform_android.data.Outcome
import xyz.wmmp.bandform_android.di.AppContainer
import xyz.wmmp.bandform_android.ui.UiState

class AdminViewModel(private val container: AppContainer) : ViewModel() {
    var state by mutableStateOf<UiState<List<AdminUsersQuery.User>>>(UiState.Loading)
        private set
    var actionMessage by mutableStateOf<String?>(null)

    /** Set to a freshly generated temp password to surface in a dialog once. */
    var tempPassword by mutableStateOf<String?>(null)

    init { load() }

    fun load() {
        viewModelScope.launch {
            state = UiState.Loading
            state = when (val r = container.adminRepository.users()) {
                is Outcome.Success -> UiState.Data(r.data)
                is Outcome.Failure -> UiState.Error(r.message)
            }
        }
    }

    fun unlock(id: String) = act { container.adminRepository.unlockUser(id) }
    fun deleteUser(id: String) = act { container.adminRepository.deleteUser(id) }

    fun resetPassword(id: String) {
        viewModelScope.launch {
            actionMessage = null
            when (val r = container.adminRepository.resetPassword(id)) {
                is Outcome.Success -> tempPassword = r.data
                is Outcome.Failure -> actionMessage = r.message
            }
        }
    }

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
