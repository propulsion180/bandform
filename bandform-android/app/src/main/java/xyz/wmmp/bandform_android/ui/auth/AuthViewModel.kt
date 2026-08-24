package xyz.wmmp.bandform_android.ui.auth

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import xyz.wmmp.bandform.type.UserStatus
import xyz.wmmp.bandform_android.data.Outcome
import xyz.wmmp.bandform_android.di.AppContainer

class AuthViewModel(private val container: AppContainer) : ViewModel() {
    var busy by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)
        private set

    fun clearError() { error = null }

    fun login(name: String, password: String) {
        if (busy) return
        viewModelScope.launch {
            busy = true
            error = null
            when (val r = container.authRepository.login(name.trim(), password)) {
                is Outcome.Success -> container.session.refresh() // flips the app to the main shell
                is Outcome.Failure -> error = r.message
            }
            busy = false
        }
    }

    fun signup(
        name: String,
        email: String,
        password: String,
        age: Int,
        city: String,
        country: String,
        description: String,
        genres: List<String>,
        instruments: List<String>,
        status: UserStatus,
    ) {
        if (busy) return
        viewModelScope.launch {
            busy = true
            error = null
            val created = container.authRepository.createUser(
                name = name.trim(), email = email.trim(), password = password, age = age,
                city = city.trim(), country = country.trim(), description = description.trim(),
                genres = genres, instruments = instruments, status = status,
            )
            when (created) {
                is Outcome.Failure -> { error = created.message; busy = false }
                is Outcome.Success -> {
                    // createUser doesn't establish a session; sign in to get the cookie.
                    when (val login = container.authRepository.login(name.trim(), password)) {
                        is Outcome.Success -> container.session.refresh()
                        is Outcome.Failure -> error = login.message
                    }
                    busy = false
                }
            }
        }
    }
}
