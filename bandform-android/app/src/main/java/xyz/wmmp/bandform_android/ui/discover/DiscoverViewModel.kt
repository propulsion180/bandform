package xyz.wmmp.bandform_android.ui.discover

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import xyz.wmmp.bandform.fragment.BandCardFields
import xyz.wmmp.bandform_android.data.Outcome
import xyz.wmmp.bandform_android.di.AppContainer
import xyz.wmmp.bandform_android.ui.UiState

enum class DiscoverMode { RECOMMENDED, ALL }

class DiscoverViewModel(private val container: AppContainer) : ViewModel() {
    var mode by mutableStateOf(DiscoverMode.RECOMMENDED); private set
    var query by mutableStateOf(""); private set

    var withinCity by mutableStateOf(false); private set
    var withinCountry by mutableStateOf(true); private set
    var sameGenre by mutableStateOf(true); private set
    // The backend requires locGenreWeight in [-5, 5]: locWeight = 5 + w,
    // genreWeight = 5 - w (see RecommenderResolver.recommendBand). 0 = balanced.
    var locGenreWeight by mutableStateOf(0); private set

    var state by mutableStateOf<UiState<List<BandCardFields>>>(UiState.Loading)
        private set

    init { load() }

    fun chooseMode(m: DiscoverMode) { if (m != mode) { mode = m; load() } }
    fun updateQuery(q: String) { query = q }

    fun toggleWithinCity() { withinCity = !withinCity; load() }
    fun toggleWithinCountry() { withinCountry = !withinCountry; load() }
    fun toggleSameGenre() { sameGenre = !sameGenre; load() }
    fun updateWeight(v: Int) { locGenreWeight = v.coerceIn(-5, 5) }

    /** Client-side filter on name / city / genre, mirroring the web Discover. */
    fun filtered(bands: List<BandCardFields>): List<BandCardFields> {
        val needle = query.trim().lowercase()
        if (needle.isEmpty()) return bands
        return bands.filter { b ->
            b.name.lowercase().contains(needle) ||
                (b.city?.lowercase()?.contains(needle) == true) ||
                b.genres.any { it?.genreFields?.name?.lowercase()?.contains(needle) == true }
        }
    }

    fun load() {
        viewModelScope.launch {
            state = UiState.Loading
            val result = if (mode == DiscoverMode.ALL) {
                container.bandRepository.allBands()
            } else {
                container.bandRepository.recommendBands(withinCity, withinCountry, sameGenre, locGenreWeight)
            }
            state = when (result) {
                is Outcome.Success -> UiState.Data(result.data)
                is Outcome.Failure -> UiState.Error(result.message)
            }
        }
    }
}
