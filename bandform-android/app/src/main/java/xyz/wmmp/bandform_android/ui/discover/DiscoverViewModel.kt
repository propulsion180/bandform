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

class DiscoverViewModel(private val container: AppContainer) : ViewModel() {
    var withinCity by mutableStateOf(false); private set
    var withinCountry by mutableStateOf(true); private set
    var sameGenre by mutableStateOf(true); private set
    // The backend requires locGenreWeight in [-5, 5]: locWeight = 5 + w,
    // genreWeight = 5 - w (see RecommenderResolver.recommendBand). 0 = balanced.
    var locGenreWeight by mutableStateOf(0); private set

    var state by mutableStateOf<UiState<List<BandCardFields>>>(UiState.Loading)
        private set

    init { load() }

    fun toggleWithinCity() { withinCity = !withinCity; load() }
    fun toggleWithinCountry() { withinCountry = !withinCountry; load() }
    fun toggleSameGenre() { sameGenre = !sameGenre; load() }
    fun updateWeight(v: Int) { locGenreWeight = v.coerceIn(-5, 5) }

    fun load() {
        viewModelScope.launch {
            state = UiState.Loading
            state = when (val r = container.bandRepository.recommendBands(withinCity, withinCountry, sameGenre, locGenreWeight)) {
                is Outcome.Success -> UiState.Data(r.data)
                is Outcome.Failure -> UiState.Error(r.message)
            }
        }
    }
}
