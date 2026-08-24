package xyz.wmmp.bandform_android.ui.home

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import xyz.wmmp.bandform.fragment.MeFields
import xyz.wmmp.bandform_android.ui.components.EmptyBox

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(user: MeFields, onOpenBand: (String) -> Unit, onCreateBand: () -> Unit) {
    val memberships = user.bandMemberships.filterNotNull()

    Scaffold(
        topBar = { TopAppBar(title = { Text("Welcome, ${user.name}") }) },
        floatingActionButton = {
            BfExtendedFab(
                onClick = onCreateBand,
                icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                text = { Text("New band") },
            )
        },
    ) { padding ->
        if (memberships.isEmpty()) {
            EmptyBox(
                "You're not in any bands yet. Head to Discover to find one, or create your own.",
                Modifier.padding(padding),
            )
        } else {
            LazyColumn(
                Modifier.fillMaxSize().padding(padding).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item {
                    Text("Your bands", style = MaterialTheme.typography.titleMedium)
                }
                items(memberships, key = { it.id }) { m ->
                    val location = listOfNotNull(m.band.city, m.band.country).joinToString(", ")
                    Card(onClick = { onOpenBand(m.band.id) }, modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp)) {
                            Text(m.band.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            if (location.isNotBlank()) {
                                Text(location, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            m.role?.takeIf { it.isNotBlank() }?.let {
                                Text("Role: $it", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 4.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}
