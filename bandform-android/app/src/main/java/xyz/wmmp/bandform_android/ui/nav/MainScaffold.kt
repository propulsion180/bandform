package xyz.wmmp.bandform_android.ui.nav

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import xyz.wmmp.bandform_android.ui.appContainer
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import androidx.navigation.NavType
import xyz.wmmp.bandform.fragment.MeFields
import xyz.wmmp.bandform_android.data.SessionManager
import xyz.wmmp.bandform_android.ui.admin.AdminScreen
import xyz.wmmp.bandform_android.ui.band.BandDetailScreen
import xyz.wmmp.bandform_android.ui.band.CreateBandScreen
import xyz.wmmp.bandform_android.ui.chat.ChatScreen
import xyz.wmmp.bandform_android.ui.discover.DiscoverScreen
import xyz.wmmp.bandform_android.ui.home.HomeScreen
import xyz.wmmp.bandform_android.ui.monitoring.MonitoringScreen
import xyz.wmmp.bandform_android.ui.profile.EditProfileScreen
import xyz.wmmp.bandform_android.ui.profile.ProfileScreen
import xyz.wmmp.bandform_android.ui.requests.RequestsScreen

/** The logged-in shell: bottom-nav tabs plus pushed detail routes. */
@Composable
fun MainScaffold(user: MeFields, session: SessionManager, isAdmin: Boolean) {
    val navController = rememberNavController()
    val container = appContainer()
    val snackbar = remember { SnackbarHostState() }

    // Real-time notifications: surface each as a snackbar and refresh `me` so
    // memberships/requests reflect the change (mirrors the web NotificationListener).
    LaunchedEffect(user.id) {
        runCatching {
            container.notificationRepository.liveNotifications().collect { n ->
                session.refresh()
                snackbar.showSnackbar(n.message)
            }
        }
    }

    Scaffold(
        bottomBar = { BottomBar(navController, isAdmin) },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = Tab.HOME.route,
            modifier = Modifier.padding(padding),
        ) {
            composable(Tab.HOME.route) {
                HomeScreen(
                    user = user,
                    onOpenBand = { navController.navigate(Routes.bandDetail(it)) },
                    onCreateBand = { navController.navigate(Routes.CREATE_BAND) },
                )
            }
            composable(Tab.DISCOVER.route) {
                DiscoverScreen(
                    user = user,
                    onOpenBand = { navController.navigate(Routes.bandDetail(it)) },
                )
            }
            composable(Tab.REQUESTS.route) {
                RequestsScreen(
                    user = user,
                    onOpenBand = { navController.navigate(Routes.bandDetail(it)) },
                )
            }
            composable(Tab.PROFILE.route) {
                ProfileScreen(
                    user = user,
                    session = session,
                    onEdit = { navController.navigate(Routes.EDIT_PROFILE) },
                )
            }
            composable(Tab.ADMIN.route) {
                AdminScreen(onOpenMonitoring = { navController.navigate(Routes.MONITORING) })
            }

            composable(
                Routes.BAND_DETAIL,
                arguments = listOf(navArgument("bandId") { type = NavType.StringType }),
            ) { entry ->
                val bandId = entry.arguments?.getString("bandId").orEmpty()
                BandDetailScreen(
                    bandId = bandId,
                    user = user,
                    onBack = { navController.popBackStack() },
                    onOpenChat = { navController.navigate(Routes.chat(bandId)) },
                )
            }
            composable(
                Routes.CHAT,
                arguments = listOf(navArgument("bandId") { type = NavType.StringType }),
            ) { entry ->
                ChatScreen(
                    bandId = entry.arguments?.getString("bandId").orEmpty(),
                    currentUserId = user.id,
                    onBack = { navController.popBackStack() },
                )
            }
            composable(Routes.CREATE_BAND) {
                CreateBandScreen(
                    user = user,
                    onBack = { navController.popBackStack() },
                    onCreated = { bandId ->
                        navController.navigate(Routes.bandDetail(bandId)) {
                            popUpTo(Routes.CREATE_BAND) { inclusive = true }
                        }
                    },
                )
            }
            composable(Routes.EDIT_PROFILE) {
                EditProfileScreen(
                    user = user,
                    session = session,
                    onDone = { navController.popBackStack() },
                )
            }
            composable(Routes.MONITORING) {
                MonitoringScreen(onBack = { navController.popBackStack() })
            }
        }
    }
}
