package xyz.wmmp.bandform_android.data.repo

import xyz.wmmp.bandform.SystemMetricsQuery
import xyz.wmmp.bandform_android.data.Outcome
import xyz.wmmp.bandform_android.data.toOutcome
import xyz.wmmp.bandform_android.di.AppContainer

class MonitoringRepository(container: AppContainer) : Repo(container) {

    suspend fun metrics(): Outcome<SystemMetricsQuery.SystemMetrics> =
        apollo.query(SystemMetricsQuery()).execute().toOutcome { it.systemMetrics }
}
