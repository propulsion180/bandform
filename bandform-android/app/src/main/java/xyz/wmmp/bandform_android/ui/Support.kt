package xyz.wmmp.bandform_android.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import xyz.wmmp.bandform_android.BandformApplication
import xyz.wmmp.bandform_android.di.AppContainer

/** The app-wide dependency graph, from any composable. */
@Composable
fun appContainer(): AppContainer =
    (LocalContext.current.applicationContext as BandformApplication).container

/** Lightweight factory so screens can build ViewModels that take the container. */
@Suppress("UNCHECKED_CAST")
inline fun <VM : ViewModel> vmFactory(crossinline create: () -> VM): ViewModelProvider.Factory =
    object : ViewModelProvider.Factory {
        override fun <T : ViewModel> create(modelClass: Class<T>): T = create() as T
    }

/** Generic screen load state used by the list/detail screens. */
sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Error(val message: String) : UiState<Nothing>
    data class Data<T>(val value: T) : UiState<T>
}
