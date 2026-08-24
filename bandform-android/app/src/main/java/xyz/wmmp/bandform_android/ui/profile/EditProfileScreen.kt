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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import xyz.wmmp.bandform.fragment.MeFields
import xyz.wmmp.bandform_android.data.Outcome
import xyz.wmmp.bandform_android.data.SessionManager
import xyz.wmmp.bandform_android.ui.StatusOptions
import xyz.wmmp.bandform_android.ui.Validation
import xyz.wmmp.bandform_android.ui.appContainer
import xyz.wmmp.bandform_android.ui.components.SectionHeader
import xyz.wmmp.bandform_android.ui.components.StatusPicker
import xyz.wmmp.bandform_android.ui.components.TagInput

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditProfileScreen(user: MeFields, session: SessionManager, onDone: () -> Unit) {
    val container = appContainer()
    val scope = rememberCoroutineScope()

    var name by remember { mutableStateOf(user.name) }
    var email by remember { mutableStateOf(user.email ?: "") }
    var age by remember { mutableStateOf(user.age.toString()) }
    var city by remember { mutableStateOf(user.city) }
    var country by remember { mutableStateOf(user.country) }
    var description by remember { mutableStateOf(user.description) }
    var genres by remember { mutableStateOf(user.genres.mapNotNull { it?.genreFields?.name }) }
    var instruments by remember { mutableStateOf(user.instruments.mapNotNull { it?.instrumentFields?.name }) }
    var status by remember { mutableStateOf(user.status) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    val statusOptions = if (user.bandMemberships.filterNotNull().isEmpty()) StatusOptions.notInBand else StatusOptions.inBand

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Edit profile") },
                navigationIcon = {
                    IconButton(onClick = onDone) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") }
                },
            )
        },
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).padding(16.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            OutlinedTextField(name, { name = it.take(Validation.MAX_NAME) }, label = { Text("Username") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(email, { email = it.take(Validation.MAX_EMAIL) }, label = { Text("Email") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(age, { age = it.filter(Char::isDigit).take(3) }, label = { Text("Age") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(city, { city = it.take(Validation.MAX_CITY) }, label = { Text("City") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(country, { country = it.take(Validation.MAX_COUNTRY) }, label = { Text("Country") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(description, { description = it.take(Validation.MAX_USER_DESCRIPTION) }, label = { Text("About you") }, modifier = Modifier.fillMaxWidth())
            TagInput("Genres", genres, { genres = it }, placeholder = "Type a genre, press Enter")
            TagInput("Instruments", instruments, { instruments = it }, placeholder = "Type an instrument, press Enter")

            SectionHeader("Availability")
            StatusPicker(statusOptions, status, onSelect = { status = it })

            error?.let { Text(it, color = MaterialTheme.colorScheme.error) }

            BfButton(
                enabled = !busy && name.isNotBlank(),
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    if (email.isNotBlank() && !Validation.isValidEmail(email)) {
                        error = "Please enter a valid email address."
                        return@BfButton
                    }
                    busy = true; error = null
                    scope.launch {
                        val r = container.profileRepository.updateUser(
                            id = user.id,
                            name = name.trim(), email = email.trim(), age = age.toIntOrNull(),
                            city = city.trim(), country = country.trim(), description = description.trim(),
                            status = status,
                            genres = genres,
                            instruments = instruments,
                        )
                        when (r) {
                            is Outcome.Success -> { session.refresh(); onDone() }
                            is Outcome.Failure -> { error = r.message; busy = false }
                        }
                    }
                },
            ) {
                if (busy) CircularProgressIndicator(Modifier.size(20.dp)) else Text("Save changes")
            }
        }
    }
}
