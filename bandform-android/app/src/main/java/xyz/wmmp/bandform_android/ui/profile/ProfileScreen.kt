package xyz.wmmp.bandform_android.ui.profile

import xyz.wmmp.bandform_android.ui.components.BfButton
import xyz.wmmp.bandform_android.ui.components.BfOutlinedButton
import xyz.wmmp.bandform_android.ui.components.BfTextButton
import xyz.wmmp.bandform_android.ui.components.BfFab
import xyz.wmmp.bandform_android.ui.components.BfExtendedFab

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import xyz.wmmp.bandform.fragment.MeFields
import xyz.wmmp.bandform_android.data.Outcome
import xyz.wmmp.bandform_android.data.SessionManager
import xyz.wmmp.bandform_android.ui.StatusOptions
import xyz.wmmp.bandform_android.ui.Validation
import xyz.wmmp.bandform_android.ui.appContainer
import xyz.wmmp.bandform_android.ui.components.ChipRow
import xyz.wmmp.bandform_android.ui.components.SectionHeader

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(user: MeFields, session: SessionManager, onEdit: () -> Unit) {
    val scope = rememberCoroutineScope()
    var showChangePw by remember { mutableStateOf(false) }
    val genres = user.genres.mapNotNull { it?.genreFields?.name }
    val instruments = user.instruments.mapNotNull { it?.instrumentFields?.name }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Profile") },
                actions = {
                    IconButton(onClick = onEdit) { Icon(Icons.Filled.Edit, contentDescription = "Edit profile") }
                },
            )
        },
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).padding(16.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(user.name, style = MaterialTheme.typography.headlineSmall)
            Text("${user.role.rawValue} · ${StatusOptions.labelFor(user.status)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

            Field("Email", user.email ?: "—")
            Field("Age", user.age.toString())
            Field("Location", listOfNotNull(user.city, user.country).joinToString(", "))
            if (user.description.isNotBlank()) Field("About", user.description)

            if (genres.isNotEmpty()) {
                SectionHeader("Genres")
                ChipRow(genres)
            }
            if (instruments.isNotEmpty()) {
                SectionHeader("Instruments")
                ChipRow(instruments)
            }

            BfOutlinedButton(onClick = { showChangePw = true }, modifier = Modifier.fillMaxWidth().padding(top = 12.dp)) {
                Text("Change password")
            }
            BfButton(
                onClick = { scope.launch { session.logout() } },
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Log out") }
        }
    }

    if (showChangePw) {
        ChangePasswordDialog(
            onDismiss = { showChangePw = false },
            onConfirmed = { showChangePw = false /* session already invalidated -> logged out */ },
        )
    }
}

@Composable
private fun Field(label: String, value: String) {
    Column(Modifier.padding(vertical = 2.dp)) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable
private fun ChangePasswordDialog(onDismiss: () -> Unit, onConfirmed: () -> Unit) {
    val container = appContainer()
    val scope = rememberCoroutineScope()
    var password by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Change password") },
        text = {
            Column {
                Text(Validation.PASSWORD_RULE, style = MaterialTheme.typography.bodySmall)
                OutlinedTextField(
                    value = password, onValueChange = { password = it },
                    label = { Text("New password") }, singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                )
                error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                Text(
                    "Changing your password signs you out on all devices.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 8.dp),
                )
            }
        },
        confirmButton = {
            BfTextButton(
                enabled = !busy && Validation.isStrongPassword(password),
                onClick = {
                    busy = true; error = null
                    scope.launch {
                        when (val r = container.authRepository.changePassword(password)) {
                            is Outcome.Success -> {
                                // The server revoked the session; drop to the login screen.
                                container.session.logout()
                                onConfirmed()
                            }
                            is Outcome.Failure -> { error = r.message; busy = false }
                        }
                    }
                },
            ) { Text("Change") }
        },
        dismissButton = { BfTextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
