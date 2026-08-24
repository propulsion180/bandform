package xyz.wmmp.bandform_android.ui.band

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import xyz.wmmp.bandform.fragment.BandDetailFields
import xyz.wmmp.bandform.fragment.MeFields
import xyz.wmmp.bandform.type.UserType
import xyz.wmmp.bandform_android.ui.UiState
import xyz.wmmp.bandform_android.ui.Validation
import xyz.wmmp.bandform_android.ui.appContainer
import xyz.wmmp.bandform_android.ui.components.BfButton
import xyz.wmmp.bandform_android.ui.components.BfFab
import xyz.wmmp.bandform_android.ui.components.BfOutlinedButton
import xyz.wmmp.bandform_android.ui.components.BfTextButton
import xyz.wmmp.bandform_android.ui.components.ChipRow
import xyz.wmmp.bandform_android.ui.components.EmptyBox
import xyz.wmmp.bandform_android.ui.components.SectionHeader
import xyz.wmmp.bandform_android.ui.components.StateContent
import xyz.wmmp.bandform_android.ui.vmFactory

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BandDetailScreen(
    bandId: String,
    user: MeFields,
    onBack: () -> Unit,
    onOpenChat: () -> Unit,
) {
    val container = appContainer()
    val vm: BandDetailViewModel = viewModel(factory = vmFactory { BandDetailViewModel(container, bandId) })

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Band") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
            )
        },
        floatingActionButton = {
            BfFab(onClick = onOpenChat) {
                Icon(Icons.Filled.Chat, contentDescription = "Band chat")
            }
        },
    ) { padding ->
        StateContent(vm.state, Modifier.fillMaxSize().padding(padding)) { band ->
            if (band == null) EmptyBox("Band not found.")
            else BandDetailBody(band, vm, user, onBack)
        }
    }
}

@Composable
private fun BandDetailBody(band: BandDetailFields, vm: BandDetailViewModel, user: MeFields, onBack: () -> Unit) {
    val location = listOfNotNull(band.city, band.country).joinToString(", ")
    val genres = band.genres.mapNotNull { it?.genreFields?.name }
    val members = band.members.mapNotNull { it?.bandMemberFields }
    val openPositions = band.openPositions.mapNotNull { it?.bandPositionFields }
    val myMembership = members.firstOrNull { it.user.id == user.id }
    val alreadyMember = myMembership != null
    val isOwner = band.owner?.id == user.id || user.role == UserType.ADMIN || user.role == UserType.OWNER

    LaunchedEffect(isOwner) { if (isOwner) vm.loadRequests() }

    var acceptTarget by remember { mutableStateOf<String?>(null) }        // request id
    var removeTarget by remember { mutableStateOf<Pair<String, String>?>(null) } // memberId, name
    var inviteTarget by remember { mutableStateOf<Pair<String, String>?>(null) } // positionId, userId

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(band.name, style = MaterialTheme.typography.headlineSmall)
        if (location.isNotBlank()) {
            Text(location, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        band.owner?.let { Text("Owner: ${it.name}", style = MaterialTheme.typography.bodySmall) }
        band.description?.takeIf { it.isNotBlank() }?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
        if (genres.isNotEmpty()) ChipRow(genres)

        vm.actionMessage?.let { Text(it, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(vertical = 4.dp)) }

        // --- Incoming requests (owner) ---
        if (isOwner && vm.requests.isNotEmpty()) {
            SectionHeader("Incoming requests (${vm.requests.size})")
            vm.requests.forEach { req ->
                val inst = req.position?.instrument?.instrumentFields?.name
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp)) {
                        Text(req.user.name, fontWeight = FontWeight.SemiBold)
                        inst?.let { Text("Position: $it", style = MaterialTheme.typography.bodySmall) }
                        req.message?.takeIf { it.isNotBlank() }?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 4.dp)) {
                            BfButton(onClick = { acceptTarget = req.id }) { Text("Accept") }
                            BfOutlinedButton(onClick = { vm.rejectRequest(req.id) }) { Text("Reject") }
                        }
                    }
                }
            }
        }

        // --- Members ---
        SectionHeader("Members (${members.size})")
        if (members.isEmpty()) {
            Text("No members yet.", style = MaterialTheme.typography.bodySmall)
        } else {
            members.forEach { m ->
                val instruments = m.instruments?.mapNotNull { it?.instrumentFields?.name }.orEmpty()
                val isBandOwner = m.user.id == band.owner?.id
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp)) {
                        Text(m.user.name, fontWeight = FontWeight.SemiBold)
                        m.role?.takeIf { it.isNotBlank() }?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
                        if (instruments.isNotEmpty()) {
                            Text(instruments.joinToString(", "), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        if (isOwner && !isBandOwner) {
                            BfTextButton(onClick = { removeTarget = m.id to m.user.name }, modifier = Modifier.padding(top = 4.dp)) {
                                Text("Remove", color = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }
        }

        // --- Open positions ---
        SectionHeader("Open positions (${openPositions.size})")
        if (openPositions.isEmpty()) {
            Text("No open positions.", style = MaterialTheme.typography.bodySmall)
        } else {
            openPositions.forEach { pos ->
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp)) {
                        Text(pos.instrument.instrumentFields.name ?: "Instrument", fontWeight = FontWeight.SemiBold)
                        pos.description?.takeIf { it.isNotBlank() }?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
                        if (!alreadyMember) {
                            BfButton(onClick = { vm.requestToJoin(user.id, pos.id, pos.instrument.instrumentFields.name, null) }, modifier = Modifier.padding(top = 8.dp)) {
                                Text("Request to join")
                            }
                        }
                        if (isOwner) {
                            BfOutlinedButton(onClick = { vm.findCandidates(pos.id) }, modifier = Modifier.padding(top = 8.dp)) {
                                Text("Find candidates")
                            }
                            if (vm.candidatePositionId == pos.id) {
                                CandidateList(vm, positionId = pos.id, onInvite = { userId -> inviteTarget = pos.id to userId })
                            }
                        }
                    }
                }
            }
        }

        // --- Add position (owner) ---
        if (isOwner) {
            HorizontalDivider(Modifier.padding(vertical = 8.dp))
            AddPositionForm(onAdd = { inst, desc -> vm.createPosition(inst, desc) })
        }

        // --- Leave band (member, not owner) ---
        if (alreadyMember && band.owner?.id != user.id && myMembership != null) {
            BfOutlinedButton(
                onClick = { vm.leaveBand(myMembership.id, onLeft = onBack) },
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            ) { Text("Leave band", color = MaterialTheme.colorScheme.error) }
        }

        BfOutlinedButton(onClick = { vm.load() }, modifier = Modifier.padding(top = 8.dp)) { Text("Refresh") }
    }

    // --- Dialogs ---
    acceptTarget?.let { id ->
        var role by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { acceptTarget = null },
            title = { Text("Accept request") },
            text = {
                OutlinedTextField(role, { role = it.take(Validation.MAX_ROLE) }, label = { Text("Role in the band (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            },
            confirmButton = { BfTextButton(onClick = { vm.acceptRequest(id, role); acceptTarget = null }) { Text("Accept") } },
            dismissButton = { BfTextButton(onClick = { acceptTarget = null }) { Text("Cancel") } },
        )
    }

    removeTarget?.let { (memberId, name) ->
        AlertDialog(
            onDismissRequest = { removeTarget = null },
            title = { Text("Remove member") },
            text = { Text("Remove $name from the band?") },
            confirmButton = { BfTextButton(onClick = { vm.removeMember(memberId); removeTarget = null }) { Text("Remove") } },
            dismissButton = { BfTextButton(onClick = { removeTarget = null }) { Text("Cancel") } },
        )
    }

    inviteTarget?.let { (positionId, userId) ->
        var role by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { inviteTarget = null },
            title = { Text("Invite to band") },
            text = {
                OutlinedTextField(role, { role = it.take(Validation.MAX_ROLE) }, label = { Text("Proposed role") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            },
            confirmButton = { BfTextButton(onClick = { vm.invite(positionId, userId, role); inviteTarget = null }) { Text("Send invite") } },
            dismissButton = { BfTextButton(onClick = { inviteTarget = null }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun CandidateList(vm: BandDetailViewModel, positionId: String, onInvite: (String) -> Unit) {
    when (val c = vm.candidates) {
        is UiState.Loading -> Text("Finding candidates…", style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 8.dp))
        is UiState.Error -> Text(c.message, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        is UiState.Data -> {
            if (c.value.isEmpty()) {
                Text("No candidates found.", style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 8.dp))
            } else {
                Column(Modifier.padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    c.value.forEach { cand ->
                        Row(Modifier.fillMaxWidth(), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(cand.name, style = MaterialTheme.typography.bodyMedium)
                                val meta = listOfNotNull(cand.city, cand.country).joinToString(", ")
                                if (meta.isNotBlank()) Text(meta, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            BfButton(onClick = { onInvite(cand.id) }) { Text("Invite") }
                        }
                    }
                    BfTextButton(onClick = { vm.clearCandidates() }) { Text("Hide") }
                }
            }
        }
    }
}

@Composable
private fun AddPositionForm(onAdd: (String, String) -> Unit) {
    var instrument by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    SectionHeader("Add an open position")
    OutlinedTextField(instrument, { instrument = it }, label = { Text("Instrument") }, singleLine = true, modifier = Modifier.fillMaxWidth())
    OutlinedTextField(description, { description = it.take(Validation.MAX_POSITION_DESCRIPTION) }, label = { Text("Description") }, modifier = Modifier.fillMaxWidth().padding(top = 6.dp))
    BfButton(
        onClick = { if (instrument.isNotBlank()) { onAdd(instrument, description); instrument = ""; description = "" } },
        modifier = Modifier.padding(top = 6.dp),
    ) { Text("Add position") }
}
