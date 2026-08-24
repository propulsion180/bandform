package xyz.wmmp.bandform_android.ui

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import xyz.wmmp.bandform_android.data.AuthState
import xyz.wmmp.bandform_android.ui.auth.AuthFlow
import xyz.wmmp.bandform_android.ui.components.LoadingBox
import xyz.wmmp.bandform_android.ui.nav.MainScaffold

/** Top-level gate: shows auth when logged out, the main shell when logged in. */
@Composable
fun AppRoot() {
    val container = appContainer()
    val state by container.session.state.collectAsState()

    LaunchedEffect(Unit) { container.session.refresh() }

    when (val s = state) {
        is AuthState.Loading -> LoadingBox(Modifier.fillMaxSize())
        is AuthState.LoggedOut -> AuthFlow()
        is AuthState.LoggedIn -> MainScaffold(
            user = s.user,
            session = container.session,
            isAdmin = container.session.isAdmin,
        )
    }
}
