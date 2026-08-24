package xyz.wmmp.bandform_android.ui.nav

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MarkEmailUnread
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Shield
import androidx.compose.ui.graphics.vector.ImageVector

/** Bottom-navigation tabs. Admin is only shown to ADMIN/OWNER (see BottomBar). */
enum class Tab(val route: String, val label: String, val icon: ImageVector, val adminOnly: Boolean = false) {
    HOME("home", "Home", Icons.Filled.Home),
    DISCOVER("discover", "Discover", Icons.Filled.Explore),
    REQUESTS("requests", "Requests", Icons.Filled.MarkEmailUnread),
    PROFILE("profile", "Profile", Icons.Filled.Person),
    ADMIN("admin", "Admin", Icons.Filled.Shield, adminOnly = true),
}

/** Non-tab routes reachable by pushing onto the back stack. */
object Routes {
    const val BAND_DETAIL = "band/{bandId}"
    const val CHAT = "chat/{bandId}"
    const val CREATE_BAND = "create_band"
    const val EDIT_PROFILE = "edit_profile"
    const val MONITORING = "monitoring"

    fun bandDetail(bandId: String) = "band/$bandId"
    fun chat(bandId: String) = "chat/$bandId"
}
