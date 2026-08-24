package xyz.wmmp.bandform_android.ui.admin

import xyz.wmmp.bandform_android.ui.components.BfButton
import xyz.wmmp.bandform_android.ui.components.BfOutlinedButton
import xyz.wmmp.bandform_android.ui.components.BfTextButton
import xyz.wmmp.bandform_android.ui.components.BfFab
import xyz.wmmp.bandform_android.ui.components.BfExtendedFab

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Monitor
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import xyz.wmmp.bandform.AdminUsersQuery
import xyz.wmmp.bandform_android.ui.appContainer
import xyz.wmmp.bandform_android.ui.components.StateContent
import xyz.wmmp.bandform_android.ui.vmFactory

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminScreen(onOpenMonitoring: () -> Unit) {
    val container = appContainer()
    val vm: AdminViewModel = viewModel(factory = vmFactory { AdminViewModel(container) })

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Admin") },
                actions = {
                    IconButton(onClick = onOpenMonitoring) {
                        Icon(Icons.Filled.Monitor, contentDescription = "Monitoring")
                    }
                },
            )
        },
    ) { padding ->
        StateContent(vm.state, Modifier.fillMaxSize().padding(padding)) { users ->
            LazyColumn(
                Modifier.fillMaxSize().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                vm.actionMessage?.let { msg -> item { Text(msg, color = MaterialTheme.colorScheme.primary) } }
                items(users, key = { it.id }) { user -> UserRow(user, vm) }
            }
        }
    }

    vm.tempPassword?.let { pw ->
        AlertDialog(
            onDismissRequest = { vm.tempPassword = null },
            title = { Text("Temporary password") },
            text = { Text("Relay this to the user once — it won't be shown again:\n\n$pw") },
            confirmButton = { BfTextButton(onClick = { vm.tempPassword = null }) { Text("Done") } },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun UserRow(user: AdminUsersQuery.User, vm: AdminViewModel) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp)) {
            Text(user.name, fontWeight = FontWeight.SemiBold)
            Text(
                "${user.role.rawValue} · ${user.email ?: "no email"}" + if (user.locked == true) " · LOCKED" else "",
                style = MaterialTheme.typography.bodySmall,
                color = if (user.locked == true) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (user.locked == true) {
                    BfTextButton(onClick = { vm.unlock(user.id) }) { Text("Unlock") }
                }
                BfTextButton(onClick = { vm.resetPassword(user.id) }) { Text("Reset password") }
                BfTextButton(onClick = { vm.deleteUser(user.id) }) { Text("Delete") }
            }
        }
    }
}
