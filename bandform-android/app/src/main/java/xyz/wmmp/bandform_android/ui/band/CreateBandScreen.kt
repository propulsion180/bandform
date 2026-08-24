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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import xyz.wmmp.bandform.fragment.MeFields
import xyz.wmmp.bandform_android.data.Outcome
import xyz.wmmp.bandform_android.ui.Validation
import xyz.wmmp.bandform_android.ui.appContainer
import xyz.wmmp.bandform_android.ui.components.TagInput

private enum class Mode { CHOOSE, MANUAL, AUTO }

private data class AutoResult(val bandId: String, val members: Int, val open: Int)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateBandScreen(user: MeFields, onBack: () -> Unit, onCreated: (String) -> Unit) {
    val container = appContainer()
    val scope = rememberCoroutineScope()

    var mode by remember { mutableStateOf(Mode.CHOOSE) }
    var name by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var city by remember { mutableStateOf(user.city) }
    var country by remember { mutableStateOf(user.country) }
    var genres by remember { mutableStateOf(listOf<String>()) }
    var yourInstrument by remember { mutableStateOf("") }
    var yourRole by remember { mutableStateOf("") }
    var instruments by remember { mutableStateOf(listOf<String>()) }
    var searchDepth by remember { mutableStateOf(3) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var result by remember { mutableStateOf<AutoResult?>(null) }

    fun missingShared() =
        name.isBlank() || city.isBlank() || country.isBlank() || yourInstrument.isBlank()

    fun submitManual() {
        error = null
        if (missingShared()) { error = "Fill in name, city, country and your instrument."; return }
        busy = true
        scope.launch {
            when (val r = container.bandRepository.createBand(name.trim(), description.trim(), city.trim(), country.trim(), genres)) {
                is Outcome.Failure -> { error = r.message; busy = false }
                is Outcome.Success -> {
                    val bandId = r.data.id
                    // Add the creator as the first member, matching the web flow.
                    container.bandRepository.createBandMember(
                        bandId = bandId,
                        userId = user.id,
                        instrumentNames = listOf(yourInstrument.trim()),
                        role = yourRole.trim().ifBlank { yourInstrument.trim() },
                    )
                    busy = false
                    onCreated(bandId)
                }
            }
        }
    }

    fun submitAuto() {
        error = null
        if (missingShared()) { error = "Fill in name, city, country and your instrument."; return }
        busy = true
        scope.launch {
            val r = container.bandRepository.randomizedBandCreator(
                yourUID = user.id,
                yourInstrument = yourInstrument.trim(),
                yourRole = yourRole.trim().ifBlank { null },
                name = name.trim(),
                instruments = instruments,
                city = city.trim(),
                country = country.trim(),
                genres = genres,
                description = description.trim(),
                instrumentSearchDepth = searchDepth,
            )
            busy = false
            when (r) {
                is Outcome.Failure -> error = r.message
                is Outcome.Success -> result = AutoResult(r.data.id, r.data.members.size, r.data.openPositions.size)
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (mode == Mode.AUTO) "Automatic band creator" else "Create a band") },
                navigationIcon = {
                    IconButton(onClick = { if (mode == Mode.CHOOSE || result != null) onBack() else mode = Mode.CHOOSE }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
            )
        },
    ) { padding ->
        val content = Modifier.fillMaxSize().padding(padding).padding(16.dp).verticalScroll(rememberScrollState())
        when {
            result != null -> ResultView(result!!, Modifier.fillMaxSize().padding(padding).padding(16.dp)) { onCreated(result!!.bandId) }
            mode == Mode.CHOOSE -> ChooseView(content, onManual = { mode = Mode.MANUAL }, onAuto = { mode = Mode.AUTO })
            else -> Column(content, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(name, { name = it.take(Validation.MAX_BAND_NAME) }, label = { Text("Band name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(description, { description = it.take(Validation.MAX_BAND_DESCRIPTION) }, label = { Text("Description") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(city, { city = it.take(Validation.MAX_CITY) }, label = { Text("City") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(country, { country = it.take(Validation.MAX_COUNTRY) }, label = { Text("Country") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                TagInput("Genres", genres, { genres = it }, placeholder = "Type a genre, press Enter")
                OutlinedTextField(yourInstrument, { yourInstrument = it }, label = { Text("Instrument you'll play") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(yourRole, { yourRole = it.take(Validation.MAX_ROLE) }, label = { Text("Your role (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())

                if (mode == Mode.AUTO) {
                    TagInput("Instruments you still need", instruments, { instruments = it }, placeholder = "Type an instrument, press Enter")
                    Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Candidates per instrument: $searchDepth", modifier = Modifier.weight(1f))
                        BfOutlinedButton(onClick = { if (searchDepth > 1) searchDepth-- }) { Text("-") }
                        BfOutlinedButton(onClick = { if (searchDepth < 10) searchDepth++ }) { Text("+") }
                    }
                }

                error?.let { Text(it, color = MaterialTheme.colorScheme.error) }

                BfButton(
                    enabled = !busy,
                    onClick = { if (mode == Mode.MANUAL) submitManual() else submitAuto() },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    if (busy) CircularProgressIndicator(Modifier.size(20.dp))
                    else Text(if (mode == Mode.MANUAL) "Create band" else "Create band automatically")
                }
            }
        }
    }
}

@Composable
private fun ChooseView(modifier: Modifier, onManual: () -> Unit, onAuto: () -> Unit) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Card(onClick = onManual, modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp)) {
                Text("Manual", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text("Create the band yourself, then invite or accept members one at a time.", style = MaterialTheme.typography.bodyMedium)
            }
        }
        Card(onClick = onAuto, modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp)) {
                Text("Automatic", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text("Tell us the instruments and genres you want — we'll assemble a band from musicians open to joining.", style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

@Composable
private fun ResultView(result: AutoResult, modifier: Modifier, onGoToBand: () -> Unit) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Band created!", style = MaterialTheme.typography.headlineSmall)
        Text(
            "${result.members} member${if (result.members == 1) "" else "s"} auto-added, " +
                "${result.open} position${if (result.open == 1) "" else "s"} still open.",
            style = MaterialTheme.typography.bodyLarge,
        )
        BfButton(onClick = onGoToBand, modifier = Modifier.fillMaxWidth()) { Text("Go to your band") }
    }
}
