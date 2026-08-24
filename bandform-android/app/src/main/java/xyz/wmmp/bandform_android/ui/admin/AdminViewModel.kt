package xyz.wmmp.bandform_android.ui.admin

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import xyz.wmmp.bandform.AdminBandsQuery
import xyz.wmmp.bandform.AdminUsersQuery
import xyz.wmmp.bandform_android.data.Outcome
import xyz.wmmp.bandform_android.di.AppContainer
import xyz.wmmp.bandform_android.ui.UiState

enum class AdminTab { USERS, BANDS }

class AdminViewModel(private val container: AppContainer) : ViewModel() {
    var tab by mutableStateOf(AdminTab.USERS); private set
    var userQuery by mutableStateOf(""); private set
    var bandQuery by mutableStateOf(""); private set

    var usersState by mutableStateOf<UiState<List<AdminUsersQuery.User>>>(UiState.Loading)
        private set
    var bandsState by mutableStateOf<UiState<List<AdminBandsQuery.Band>>>(UiState.Loading)
        private set
    var actionMessage by mutableStateOf<String?>(null)

    /** Set to a freshly generated temp password to surface in a dialog once. */
    var tempPassword by mutableStateOf<String?>(null)

    init { loadUsers() }

    fun chooseTab(t: AdminTab) {
        tab = t
        if (t == AdminTab.BANDS && bandsState is UiState.Loading) loadBands()
    }

    fun updateUserQuery(q: String) { userQuery = q }
    fun updateBandQuery(q: String) { bandQuery = q }

    fun filteredUsers(list: List<AdminUsersQuery.User>) =
        userQuery.trim().lowercase().let { n -> if (n.isEmpty()) list else list.filter { it.name.lowercase().contains(n) } }

    fun filteredBands(list: List<AdminBandsQuery.Band>) =
        bandQuery.trim().lowercase().let { n -> if (n.isEmpty()) list else list.filter { it.name.lowercase().contains(n) } }

    fun loadUsers() {
        viewModelScope.launch {
            usersState = UiState.Loading
            usersState = when (val r = container.adminRepository.users()) {
                is Outcome.Success -> UiState.Data(r.data)
                is Outcome.Failure -> UiState.Error(r.message)
            }
        }
    }

    fun loadBands() {
        viewModelScope.launch {
            bandsState = UiState.Loading
            bandsState = when (val r = container.adminRepository.bands()) {
                is Outcome.Success -> UiState.Data(r.data)
                is Outcome.Failure -> UiState.Error(r.message)
            }
        }
    }

    fun unlock(id: String) = act(reloadUsers = true) { container.adminRepository.unlockUser(id) }
    fun deleteUser(id: String) = act(reloadUsers = true) { container.adminRepository.deleteUser(id) }
    fun deleteBand(id: String) = act(reloadUsers = false) { container.adminRepository.deleteBand(id) }

    fun resetPassword(id: String) {
        viewModelScope.launch {
            actionMessage = null
            when (val r = container.adminRepository.resetPassword(id)) {
                is Outcome.Success -> tempPassword = r.data
                is Outcome.Failure -> actionMessage = r.message
            }
        }
    }

    private fun act(reloadUsers: Boolean, block: suspend () -> Outcome<Unit>) {
        viewModelScope.launch {
            actionMessage = null
            when (val r = block()) {
                is Outcome.Success -> if (reloadUsers) loadUsers() else loadBands()
                is Outcome.Failure -> actionMessage = r.message
            }
        }
    }
}
