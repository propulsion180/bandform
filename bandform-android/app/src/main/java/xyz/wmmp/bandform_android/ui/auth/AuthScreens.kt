package xyz.wmmp.bandform_android.ui.auth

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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import xyz.wmmp.bandform.type.UserStatus
import xyz.wmmp.bandform_android.ui.StatusOptions
import xyz.wmmp.bandform_android.ui.Validation
import xyz.wmmp.bandform_android.ui.appContainer
import xyz.wmmp.bandform_android.ui.components.StatusPicker
import xyz.wmmp.bandform_android.ui.components.TagInput
import xyz.wmmp.bandform_android.ui.vmFactory

private enum class AuthScreen { LOGIN, SIGNUP }

@Composable
fun AuthFlow() {
    val container = appContainer()
    val vm: AuthViewModel = viewModel(factory = vmFactory { AuthViewModel(container) })
    var screen by rememberSaveable { mutableStateOf(AuthScreen.LOGIN) }

    when (screen) {
        AuthScreen.LOGIN -> LoginScreen(vm, onGoToSignup = { vm.clearError(); screen = AuthScreen.SIGNUP })
        AuthScreen.SIGNUP -> SignupScreen(vm, onBack = { vm.clearError(); screen = AuthScreen.LOGIN })
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LoginScreen(vm: AuthViewModel, onGoToSignup: () -> Unit) {
    val container = appContainer()
    var name by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var showServer by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("BandForm") },
                actions = {
                    IconButton(onClick = { showServer = true }) {
                        Icon(Icons.Filled.Settings, contentDescription = "Server settings")
                    }
                },
            )
        },
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).padding(24.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("Sign in", style = MaterialTheme.typography.headlineSmall)
            OutlinedTextField(
                value = name, onValueChange = { name = it.take(Validation.MAX_NAME) },
                label = { Text("Username") }, singleLine = true, modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = password, onValueChange = { password = it },
                label = { Text("Password") }, singleLine = true, modifier = Modifier.fillMaxWidth(),
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            )
            vm.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            BfButton(
                onClick = { vm.login(name, password) },
                enabled = !vm.busy && name.isNotBlank() && password.isNotBlank(),
                modifier = Modifier.fillMaxWidth(),
            ) {
                if (vm.busy) CircularProgressIndicator(Modifier.size(20.dp)) else Text("Log in")
            }
            BfTextButton(onClick = onGoToSignup, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                Text("Create an account")
            }
        }
    }

    if (showServer) {
        ServerUrlDialog(
            current = container.serverConfig.origin,
            onDismiss = { showServer = false },
            onSave = { origin ->
                container.serverConfig.origin = origin
                container.rebuildApollo()
                showServer = false
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SignupScreen(vm: AuthViewModel, onBack: () -> Unit) {
    var name by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var confirm by rememberSaveable { mutableStateOf("") }
    var age by rememberSaveable { mutableStateOf("") }
    var city by rememberSaveable { mutableStateOf("") }
    var country by rememberSaveable { mutableStateOf("") }
    var description by rememberSaveable { mutableStateOf("") }
    var genres by remember { mutableStateOf(listOf<String>()) }
    var instruments by remember { mutableStateOf(listOf<String>()) }
    var status by rememberSaveable { mutableStateOf(UserStatus.NOBANDSEL) }
    var localError by remember { mutableStateOf<String?>(null) }

    fun submit() {
        localError = null
        val ageInt = age.toIntOrNull()
        when {
            !Validation.isValidEmail(email) -> localError = "Please enter a valid email address."
            !Validation.isStrongPassword(password) -> localError = Validation.PASSWORD_RULE
            password != confirm -> localError = "Passwords do not match."
            ageInt == null -> localError = "Please enter your age."
            name.isBlank() || city.isBlank() || country.isBlank() -> localError = "Please fill in all required fields."
            else -> vm.signup(
                name = name, email = email, password = password, age = ageInt,
                city = city, country = country, description = description,
                genres = genres, instruments = instruments, status = status,
            )
        }
    }

    Scaffold(
        topBar = { TopAppBar(title = { Text("Create account") }) },
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).padding(24.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Field(name, { name = it.take(Validation.MAX_NAME) }, "Username")
            Field(email, { email = it.take(Validation.MAX_EMAIL) }, "Email", KeyboardType.Email)
            Field(password, { password = it }, "Password", KeyboardType.Password, isPassword = true)
            Field(confirm, { confirm = it }, "Confirm password", KeyboardType.Password, isPassword = true)
            Text(Validation.PASSWORD_RULE, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Field(age, { age = it.filter(Char::isDigit).take(3) }, "Age", KeyboardType.Number)
            Field(city, { city = it.take(Validation.MAX_CITY) }, "City")
            Field(country, { country = it.take(Validation.MAX_COUNTRY) }, "Country")
            Field(description, { description = it.take(Validation.MAX_USER_DESCRIPTION) }, "About you (optional)", singleLine = false)
            TagInput("Genres", genres, { genres = it }, placeholder = "Type a genre, press Enter")
            TagInput("Instruments", instruments, { instruments = it }, placeholder = "Type an instrument, press Enter")

            Text("When you're not in a band:", style = MaterialTheme.typography.titleSmall)
            StatusPicker(StatusOptions.notInBand, status, onSelect = { status = it })

            (localError ?: vm.error)?.let { Text(it, color = MaterialTheme.colorScheme.error) }

            BfButton(
                onClick = { submit() }, enabled = !vm.busy, modifier = Modifier.fillMaxWidth(),
            ) {
                if (vm.busy) CircularProgressIndicator(Modifier.size(20.dp)) else Text("Sign up")
            }
            BfTextButton(onClick = onBack, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                Text("Back to sign in")
            }
        }
    }
}

@Composable
private fun Field(
    value: String,
    onChange: (String) -> Unit,
    label: String,
    keyboardType: KeyboardType = KeyboardType.Text,
    isPassword: Boolean = false,
    singleLine: Boolean = true,
) {
    OutlinedTextField(
        value = value, onValueChange = onChange, label = { Text(label) },
        singleLine = singleLine,
        modifier = Modifier.fillMaxWidth(),
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        visualTransformation = if (isPassword) PasswordVisualTransformation() else VisualTransformation.None,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ServerUrlDialog(current: String, onDismiss: () -> Unit, onSave: (String) -> Unit) {
    var value by remember { mutableStateOf(current) }
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Server URL") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("The backend origin, e.g. http://192.168.1.207:8080", style = MaterialTheme.typography.bodySmall)
                OutlinedTextField(
                    value = value, onValueChange = { value = it }, singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                )
            }
        },
        confirmButton = { BfTextButton(onClick = { onSave(value) }, enabled = value.isNotBlank()) { Text("Save") } },
        dismissButton = { BfTextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
