package xyz.wmmp.bandform_android.data

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import xyz.wmmp.bandform.fragment.MeFields
import xyz.wmmp.bandform.type.UserType
import xyz.wmmp.bandform_android.di.AppContainer

sealed interface AuthState {
    data object Loading : AuthState
    data object LoggedOut : AuthState
    data class LoggedIn(val user: MeFields) : AuthState
}

/**
 * Single source of truth for whether someone is signed in. Backed by the `me`
 * query, which resolves only while the persisted session cookie is valid.
 */
class SessionManager(private val container: AppContainer) {
    private val _state = MutableStateFlow<AuthState>(AuthState.Loading)
    val state: StateFlow<AuthState> = _state.asStateFlow()

    val currentUser: MeFields? get() = (_state.value as? AuthState.LoggedIn)?.user

    val isAdmin: Boolean
        get() = currentUser?.role.let { it == UserType.ADMIN || it == UserType.OWNER }

    /** Re-query `me`; drives the logged-in/out gate. Call on launch and after login. */
    suspend fun refresh() {
        val me = runCatching { container.authRepository.me() }.getOrNull()
        _state.value = if (me != null) AuthState.LoggedIn(me) else AuthState.LoggedOut
    }

    suspend fun logout() {
        runCatching { container.authRepository.logout() }
        container.cookieJar.clear()
        _state.value = AuthState.LoggedOut
    }
}
