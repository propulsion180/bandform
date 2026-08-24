package xyz.wmmp.bandform_android.di

import android.content.Context
import com.apollographql.apollo.ApolloClient
import xyz.wmmp.bandform_android.data.ApolloProvider
import xyz.wmmp.bandform_android.data.ServerConfig
import xyz.wmmp.bandform_android.data.SessionCookieJar
import xyz.wmmp.bandform_android.data.SessionManager
import xyz.wmmp.bandform_android.data.repo.AdminRepository
import xyz.wmmp.bandform_android.data.repo.AuthRepository
import xyz.wmmp.bandform_android.data.repo.BandRepository
import xyz.wmmp.bandform_android.data.repo.ChatRepository
import xyz.wmmp.bandform_android.data.repo.MonitoringRepository
import xyz.wmmp.bandform_android.data.repo.NotificationRepository
import xyz.wmmp.bandform_android.data.repo.ProfileRepository
import xyz.wmmp.bandform_android.data.repo.RequestRepository

/**
 * Manual dependency graph (no Hilt/KSP). Constructed once by [xyz.wmmp.bandform_android.BandformApplication]
 * and read by screen ViewModel factories. The Apollo client is rebuildable so an
 * in-app change to the server URL takes effect without restarting the process.
 */
class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val serverConfig = ServerConfig(appContext)
    val cookieJar = SessionCookieJar(appContext)

    @Volatile
    var apollo: ApolloClient = ApolloProvider.create(serverConfig, cookieJar)
        private set

    val session = SessionManager(this)

    // Repositories read `apollo` through the container so they always see the
    // current client after a rebuild.
    val authRepository get() = AuthRepository(this)
    val bandRepository get() = BandRepository(this)
    val requestRepository get() = RequestRepository(this)
    val profileRepository get() = ProfileRepository(this)
    val chatRepository get() = ChatRepository(this)
    val notificationRepository get() = NotificationRepository(this)
    val adminRepository get() = AdminRepository(this)
    val monitoringRepository get() = MonitoringRepository(this)

    /** Rebuild the Apollo client after the server URL changed. */
    fun rebuildApollo() {
        apollo.close()
        apollo = ApolloProvider.create(serverConfig, cookieJar)
    }
}
