package xyz.wmmp.bandform_android.ui.discover

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlin.math.roundToInt
import xyz.wmmp.bandform.fragment.MeFields
import xyz.wmmp.bandform_android.ui.appContainer
import xyz.wmmp.bandform_android.ui.components.BandCard
import xyz.wmmp.bandform_android.ui.components.EmptyBox
import xyz.wmmp.bandform_android.ui.components.StateContent
import xyz.wmmp.bandform_android.ui.vmFactory

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DiscoverScreen(user: MeFields, onOpenBand: (String) -> Unit) {
    val container = appContainer()
    val vm: DiscoverViewModel = viewModel(factory = vmFactory { DiscoverViewModel(container) })

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Discover") },
                actions = {
                    IconButton(onClick = { vm.load() }) {
                        Icon(Icons.Filled.Refresh, contentDescription = "Refresh")
                    }
                },
            )
        },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(vm.withinCity, { vm.toggleWithinCity() }, label = { Text("My city") })
                    FilterChip(vm.withinCountry, { vm.toggleWithinCountry() }, label = { Text("My country") })
                    FilterChip(vm.sameGenre, { vm.toggleSameGenre() }, label = { Text("My genres") })
                }
                Text(
                    "Prioritise: genre weight ${5 - vm.locGenreWeight} · location weight ${5 + vm.locGenreWeight}",
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(top = 8.dp),
                )
                Slider(
                    value = vm.locGenreWeight.toFloat(),
                    onValueChange = { vm.updateWeight(it.roundToInt()) },
                    onValueChangeFinished = { vm.load() },
                    valueRange = -5f..5f,
                    steps = 9,
                )
            }

            StateContent(vm.state, Modifier.fillMaxSize()) { bands ->
                if (bands.isEmpty()) {
                    EmptyBox("No recommendations. Try loosening the filters.")
                } else {
                    LazyColumn(
                        Modifier.fillMaxSize().padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(bands, key = { it.id }) { band ->
                            BandCard(band, onClick = { onOpenBand(band.id) })
                        }
                    }
                }
            }
        }
    }
}
