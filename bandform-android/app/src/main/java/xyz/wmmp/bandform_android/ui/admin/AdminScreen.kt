package xyz.wmmp.bandform_android.ui.admin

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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import xyz.wmmp.bandform.AdminBandsQuery
import xyz.wmmp.bandform.AdminUsersQuery
import xyz.wmmp.bandform_android.ui.appContainer
import xyz.wmmp.bandform_android.ui.components.BfTextButton
import xyz.wmmp.bandform_android.ui.components.StateContent
import xyz.wmmp.bandform_android.ui.vmFactory

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminScreen(onOpenMonitoring: () -> Unit) {
    val container = appContainer()
    val vm: AdminViewModel = viewModel(factory = vmFactory { AdminViewModel(container) })
    var confirmDelete by remember { mutableStateOf<Pair<String, () -> Unit>?>(null) }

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
        Column(Modifier.fillMaxSize().padding(padding)) {
            Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = vm.tab == AdminTab.USERS,
                        onClick = { vm.chooseTab(AdminTab.USERS) },
                        shape = SegmentedButtonDefaults.itemShape(0, 2),
                    ) { Text("Users") }
                    SegmentedButton(
                        selected = vm.tab == AdminTab.BANDS,
                        onClick = { vm.chooseTab(AdminTab.BANDS) },
                        shape = SegmentedButtonDefaults.itemShape(1, 2),
                    ) { Text("Bands") }
                }
                if (vm.tab == AdminTab.USERS) {
                    OutlinedTextField(vm.userQuery, { vm.updateUserQuery(it) }, label = { Text("Filter users") }, singleLine = true, modifier = Modifier.fillMaxWidth().padding(top = 8.dp))
                } else {
                    OutlinedTextField(vm.bandQuery, { vm.updateBandQuery(it) }, label = { Text("Filter bands") }, singleLine = true, modifier = Modifier.fillMaxWidth().padding(top = 8.dp))
                }
            }

            vm.actionMessage?.let { Text(it, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(horizontal = 16.dp)) }

            if (vm.tab == AdminTab.USERS) {
                StateContent(vm.usersState, Modifier.fillMaxSize()) { users ->
                    LazyColumn(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(vm.filteredUsers(users), key = { it.id }) { u ->
                            UserRow(u, vm, onDelete = { confirmDelete = "Delete ${u.name}?" to { vm.deleteUser(u.id) } })
                        }
                    }
                }
            } else {
                StateContent(vm.bandsState, Modifier.fillMaxSize()) { bands ->
                    LazyColumn(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(vm.filteredBands(bands), key = { it.id }) { b ->
                            BandRow(b, onDelete = { confirmDelete = "Delete ${b.name}?" to { vm.deleteBand(b.id) } })
                        }
                    }
                }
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

    confirmDelete?.let { (message, action) ->
        AlertDialog(
            onDismissRequest = { confirmDelete = null },
            title = { Text("Confirm") },
            text = { Text(message) },
            confirmButton = { BfTextButton(onClick = { action(); confirmDelete = null }) { Text("Delete") } },
            dismissButton = { BfTextButton(onClick = { confirmDelete = null }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun UserRow(user: AdminUsersQuery.User, vm: AdminViewModel, onDelete: () -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp)) {
            Text(user.name, fontWeight = FontWeight.SemiBold)
            Text(
                "${user.role.rawValue} · ${user.email ?: "no email"}" + if (user.locked == true) " · LOCKED" else "",
                style = MaterialTheme.typography.bodySmall,
                color = if (user.locked == true) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (user.locked == true) BfTextButton(onClick = { vm.unlock(user.id) }) { Text("Unlock") }
                BfTextButton(onClick = { vm.resetPassword(user.id) }) { Text("Reset password") }
                BfTextButton(onClick = onDelete) { Text("Delete") }
            }
        }
    }
}

@Composable
private fun BandRow(band: AdminBandsQuery.Band, onDelete: () -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp)) {
            Text(band.name, fontWeight = FontWeight.SemiBold)
            val loc = listOfNotNull(band.city, band.country).joinToString(", ")
            if (loc.isNotBlank()) {
                Text(loc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BfTextButton(onClick = onDelete) { Text("Delete") }
            }
        }
    }
}
