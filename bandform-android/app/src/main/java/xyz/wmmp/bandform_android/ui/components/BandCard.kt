package xyz.wmmp.bandform_android.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import xyz.wmmp.bandform.fragment.BandCardFields

@Composable
fun BandCard(band: BandCardFields, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val location = listOfNotNull(band.city, band.country).joinToString(", ")
    val genres = band.genres.mapNotNull { it?.genreFields?.name }
    Card(onClick = onClick, modifier = modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Text(band.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            if (location.isNotBlank()) {
                Text(location, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            band.description?.takeIf { it.isNotBlank() }?.let {
                Text(it, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 6.dp), maxLines = 3)
            }
            if (genres.isNotEmpty()) {
                ChipRow(genres, Modifier.padding(top = 10.dp))
            }
        }
    }
}
