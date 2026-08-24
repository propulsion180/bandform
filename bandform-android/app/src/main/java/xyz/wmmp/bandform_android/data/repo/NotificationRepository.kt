package xyz.wmmp.bandform_android.data.repo

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.mapNotNull
import xyz.wmmp.bandform.IssueWsTicketMutation
import xyz.wmmp.bandform.NotificationsSubscription
import xyz.wmmp.bandform.fragment.NotificationFields
import xyz.wmmp.bandform_android.di.AppContainer

class NotificationRepository(container: AppContainer) : Repo(container) {

    private suspend fun issueTicket(): String? =
        apollo.mutation(IssueWsTicketMutation()).execute().data?.issueWsTicket

    /** Live notification stream. Issues a fresh WS ticket, then streams events. */
    suspend fun liveNotifications(): Flow<NotificationFields> {
        val ticket = issueTicket() ?: throw IllegalStateException("Could not obtain a notification ticket")
        return apollo.subscription(NotificationsSubscription(ticket))
            .toFlow()
            .mapNotNull { it.data?.notifications?.notificationFields }
    }
}
