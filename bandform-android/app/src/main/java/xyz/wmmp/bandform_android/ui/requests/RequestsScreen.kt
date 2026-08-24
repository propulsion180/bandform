package xyz.wmmp.bandform_android.ui.requests

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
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
import xyz.wmmp.bandform.fragment.JoinRequestFields
import xyz.wmmp.bandform.fragment.MeFields
import xyz.wmmp.bandform.type.RequestStatus
import xyz.wmmp.bandform_android.ui.UiState
import xyz.wmmp.bandform_android.ui.Validation
import xyz.wmmp.bandform_android.ui.appContainer
import xyz.wmmp.bandform_android.ui.components.BfButton
import xyz.wmmp.bandform_android.ui.components.BfOutlinedButton
import xyz.wmmp.bandform_android.ui.components.BfTextButton
import xyz.wmmp.bandform_android.ui.components.EmptyBox
import xyz.wmmp.bandform_android.ui.components.ErrorBox
import xyz.wmmp.bandform_android.ui.components.LoadingBox
import xyz.wmmp.bandform_android.ui.components.SectionHeader
import xyz.wmmp.bandform_android.ui.vmFactory

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RequestsScreen(user: MeFields, onOpenBand: (String) -> Unit) {
    val container = appContainer()
    val vm: RequestsViewModel = viewModel(factory = vmFactory { RequestsViewModel(container, user) })
    // When set, prompt for a band role before accepting a received request.
    var acceptTarget by remember { mutableStateOf<String?>(null) }

    Scaffold(topBar = { TopAppBar(title = { Text("Requests") }) }) { padding ->
        when (val mineState = vm.mine) {
            is UiState.Loading -> LoadingBox(Modifier.fillMaxSize().padding(padding))
            is UiState.Error -> ErrorBox(mineState.message, Modifier.fillMaxSize().padding(padding))
            is UiState.Data -> {
                val invitations = mineState.value.filter { it.invitedByBand && it.status == RequestStatus.PENDING }
                val mine = mineState.value.filter { !it.invitedByBand }
                val managing = (vm.managing as? UiState.Data)?.value ?: emptyList()

                LazyColumn(
                    Modifier.fillMaxSize().padding(padding).padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    vm.actionMessage?.let { msg -> item { Text(msg, color = MaterialTheme.colorScheme.error) } }

                    if (vm.hasOwnedBands) {
                        item { SectionHeader("Managing") }
                        if (managing.isEmpty()) {
                            item { Text("No incoming requests to your bands.", style = MaterialTheme.typography.bodySmall) }
                        } else {
                            items(managing, key = { "mng-${it.request.id}" }) { m ->
                                ManagedCard(m, onOpenBand,
                                    onAccept = { acceptTarget = m.request.id },
                                    onReject = { vm.reject(m.request.id) })
                            }
                        }
                    }

                    if (invitations.isNotEmpty()) {
                        item { SectionHeader("Invitations") }
                        items(invitations, key = { "inv-${it.id}" }) { req ->
                            RequestCard(req, onOpenBand) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    BfButton(onClick = { vm.acceptInvite(req.id) }) { Text("Accept") }
                                    BfOutlinedButton(onClick = { vm.reject(req.id) }) { Text("Decline") }
                                }
                            }
                        }
                    }

                    item { SectionHeader("Your requests") }
                    if (mine.isEmpty()) {
                        item { Text("You haven't sent any requests.", style = MaterialTheme.typography.bodySmall) }
                    } else {
                        items(mine, key = { "mine-${it.id}" }) { req ->
                            RequestCard(req, onOpenBand) {
                                if (req.status == RequestStatus.PENDING) {
                                    BfTextButton(onClick = { vm.cancel(req.id) }) { Text("Cancel") }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    acceptTarget?.let { id ->
        var role by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { acceptTarget = null },
            title = { Text("Accept request") },
            text = {
                OutlinedTextField(
                    value = role, onValueChange = { role = it.take(Validation.MAX_ROLE) },
                    label = { Text("Role in the band (optional)") }, singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = { BfTextButton(onClick = { vm.acceptRequest(id, role); acceptTarget = null }) { Text("Accept") } },
            dismissButton = { BfTextButton(onClick = { acceptTarget = null }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun ManagedCard(m: ManagedRequest, onOpenBand: (String) -> Unit, onAccept: () -> Unit, onReject: () -> Unit) {
    val req = m.request
    val instrument = req.position?.instrument?.instrumentFields?.name
    Card(onClick = { onOpenBand(req.band.id) }, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp)) {
            Text(req.user.name, fontWeight = FontWeight.SemiBold)
            Text("wants to join ${m.bandName}" + (instrument?.let { " · $it" } ?: ""), style = MaterialTheme.typography.bodySmall)
            req.message?.takeIf { it.isNotBlank() }?.let { Text(it, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 4.dp)) }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 4.dp)) {
                BfButton(onClick = onAccept) { Text("Accept") }
                BfOutlinedButton(onClick = onReject) { Text("Reject") }
            }
        }
    }
}

@Composable
private fun RequestCard(req: JoinRequestFields, onOpenBand: (String) -> Unit, actions: @Composable () -> Unit) {
    val instrument = req.position?.instrument?.instrumentFields?.name
    Card(onClick = { onOpenBand(req.band.id) }, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp)) {
            Text(req.band.name, fontWeight = FontWeight.SemiBold)
            instrument?.let { Text("Position: $it", style = MaterialTheme.typography.bodySmall) }
            Text("Status: ${req.status.rawValue}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            req.message?.takeIf { it.isNotBlank() }?.let { Text(it, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 4.dp)) }
            actions()
        }
    }
}
