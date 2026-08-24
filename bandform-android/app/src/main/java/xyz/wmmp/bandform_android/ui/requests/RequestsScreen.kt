package xyz.wmmp.bandform_android.ui.requests

import xyz.wmmp.bandform_android.ui.components.BfButton
import xyz.wmmp.bandform_android.ui.components.BfOutlinedButton
import xyz.wmmp.bandform_android.ui.components.BfTextButton
import xyz.wmmp.bandform_android.ui.components.BfFab
import xyz.wmmp.bandform_android.ui.components.BfExtendedFab

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import xyz.wmmp.bandform.fragment.JoinRequestFields
import xyz.wmmp.bandform.fragment.MeFields
import xyz.wmmp.bandform.type.RequestStatus
import xyz.wmmp.bandform_android.ui.appContainer
import xyz.wmmp.bandform_android.ui.components.EmptyBox
import xyz.wmmp.bandform_android.ui.components.SectionHeader
import xyz.wmmp.bandform_android.ui.components.StateContent
import xyz.wmmp.bandform_android.ui.vmFactory

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RequestsScreen(user: MeFields, onOpenBand: (String) -> Unit) {
    val container = appContainer()
    val vm: RequestsViewModel = viewModel(factory = vmFactory { RequestsViewModel(container, user.id) })

    Scaffold(topBar = { TopAppBar(title = { Text("Requests") }) }) { padding ->
        StateContent(vm.state, Modifier.fillMaxSize().padding(padding)) { requests ->
            val invitations = requests.filter { it.invitedByBand && it.status == RequestStatus.PENDING }
            val mine = requests.filter { !it.invitedByBand }

            if (requests.isEmpty()) {
                EmptyBox("No invitations or requests yet.")
            } else {
                LazyColumn(
                    Modifier.fillMaxSize().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    vm.actionMessage?.let { msg ->
                        item { Text(msg, color = MaterialTheme.colorScheme.primary) }
                    }
                    if (invitations.isNotEmpty()) {
                        item { SectionHeader("Invitations") }
                        items(invitations, key = { "inv-${it.id}" }) { req ->
                            RequestCard(req, onOpenBand) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    BfButton(onClick = { vm.accept(req.id) }) { Text("Accept") }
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
