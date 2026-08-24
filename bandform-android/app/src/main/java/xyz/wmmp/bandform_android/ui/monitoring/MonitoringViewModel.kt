package xyz.wmmp.bandform_android.ui.monitoring

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import xyz.wmmp.bandform.SystemMetricsQuery
import xyz.wmmp.bandform_android.data.Outcome
import xyz.wmmp.bandform_android.di.AppContainer
import xyz.wmmp.bandform_android.ui.UiState

class MonitoringViewModel(private val container: AppContainer) : ViewModel() {
    var state by mutableStateOf<UiState<SystemMetricsQuery.SystemMetrics>>(UiState.Loading)
        private set

    init { load() }

    fun load() {
        viewModelScope.launch {
            state = UiState.Loading
            state = when (val r = container.monitoringRepository.metrics()) {
                is Outcome.Success -> UiState.Data(r.data)
                is Outcome.Failure -> UiState.Error(r.message)
            }
        }
    }
}
