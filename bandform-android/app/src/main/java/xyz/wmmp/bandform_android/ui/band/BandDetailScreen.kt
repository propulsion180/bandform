package xyz.wmmp.bandform_android.ui.band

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import xyz.wmmp.bandform.fragment.BandDetailFields
import xyz.wmmp.bandform.fragment.MeFields
import xyz.wmmp.bandform_android.ui.appContainer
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
            if (band == null) {
                EmptyBox("Band not found.")
            } else {
                BandDetailBody(band, vm, currentUserId = user.id)
            }
        }
    }
}

@Composable
private fun BandDetailBody(band: BandDetailFields, vm: BandDetailViewModel, currentUserId: String) {
    val location = listOfNotNull(band.city, band.country).joinToString(", ")
    val genres = band.genres.mapNotNull { it?.genreFields?.name }
    val members = band.members.mapNotNull { it?.bandMemberFields }
    val openPositions = band.openPositions.mapNotNull { it?.bandPositionFields }
    val alreadyMember = members.any { it.user.id == currentUserId }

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

        vm.actionMessage?.let {
            Text(it, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(vertical = 4.dp))
        }

        SectionHeader("Members (${members.size})")
        if (members.isEmpty()) {
            Text("No members yet.", style = MaterialTheme.typography.bodySmall)
        } else {
            members.forEach { m ->
                val instruments = m.instruments?.mapNotNull { it?.instrumentFields?.name }.orEmpty()
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp)) {
                        Text(m.user.name, fontWeight = FontWeight.SemiBold)
                        m.role?.takeIf { it.isNotBlank() }?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
                        if (instruments.isNotEmpty()) {
                            Text(instruments.joinToString(", "), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }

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
                            BfButton(
                                onClick = { vm.requestToJoin(currentUserId, pos.id, null) },
                                modifier = Modifier.padding(top = 8.dp),
                            ) { Text("Request to join") }
                        }
                    }
                }
            }
        }

        BfOutlinedButton(onClick = { vm.load() }, modifier = Modifier.padding(top = 8.dp)) {
            Text("Refresh")
        }
    }
}
