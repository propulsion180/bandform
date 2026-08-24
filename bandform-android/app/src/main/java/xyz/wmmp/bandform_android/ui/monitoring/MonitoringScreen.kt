package xyz.wmmp.bandform_android.ui.monitoring

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import xyz.wmmp.bandform.SystemMetricsQuery
import xyz.wmmp.bandform_android.ui.appContainer
import xyz.wmmp.bandform_android.ui.components.StateContent
import xyz.wmmp.bandform_android.ui.vmFactory

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MonitoringScreen(onBack: () -> Unit) {
    val container = appContainer()
    val vm: MonitoringViewModel = viewModel(factory = vmFactory { MonitoringViewModel(container) })

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Monitoring") },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") }
                },
                actions = {
                    IconButton(onClick = { vm.load() }) { Icon(Icons.Filled.Refresh, contentDescription = "Refresh") }
                },
            )
        },
    ) { padding ->
        StateContent(vm.state, Modifier.fillMaxSize().padding(padding)) { m ->
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                modifier = Modifier.fillMaxSize().padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(metricTiles(m)) { tile -> MetricTile(tile.first, tile.second) }
            }
        }
    }
}

private fun metricTiles(m: SystemMetricsQuery.SystemMetrics): List<Pair<String, String>> = listOf(
    "Total users" to m.totalUsers.toString(),
    "Total bands" to m.totalBands.toString(),
    "Open positions" to m.openPositions.toString(),
    "Pending requests" to m.pendingJoinRequests.toString(),
    "Messages" to m.totalMessages.toString(),
    "Active sessions" to m.activeSessions.toString(),
    "Locked accounts" to m.lockedAccounts.toString(),
    "Failed logins" to m.usersWithFailedLogins.toString(),
    "DB reachable" to if (m.dbReachable) "yes" else "no",
    "GraphQL reqs" to m.graphqlRequests.toLong().toString(),
    "GraphQL errors" to m.graphqlErrors.toLong().toString(),
    "Avg latency" to "${"%.1f".format(m.graphqlAvgLatencyMs)} ms",
    "CPU (process)" to "${"%.0f".format(m.processCpuLoad * 100)}%",
    "Heap used" to "${m.heapUsed.toLong() / (1024 * 1024)} MB",
    "Threads" to m.threadCount.toString(),
    "Uptime" to "${m.uptimeMs.toLong() / 60000} min",
)

@Composable
private fun MetricTile(label: String, value: String) {
    Card(Modifier.fillMaxWidth()) {
        Box(Modifier.padding(16.dp)) {
            Column {
                Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(value, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}
