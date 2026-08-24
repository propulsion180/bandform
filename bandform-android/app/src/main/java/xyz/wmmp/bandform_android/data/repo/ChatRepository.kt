package xyz.wmmp.bandform_android.data.repo

import com.apollographql.apollo.api.Optional
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.mapNotNull
import xyz.wmmp.bandform.BandMessagesQuery
import xyz.wmmp.bandform.IssueWsTicketMutation
import xyz.wmmp.bandform.MessageAddedSubscription
import xyz.wmmp.bandform.SendMessageMutation
import xyz.wmmp.bandform.fragment.MessageFields
import xyz.wmmp.bandform_android.data.Outcome
import xyz.wmmp.bandform_android.data.toOutcome
import xyz.wmmp.bandform_android.di.AppContainer

class ChatRepository(container: AppContainer) : Repo(container) {

    suspend fun messages(bandId: String, limit: Int? = 50, before: String? = null): Outcome<List<MessageFields>> =
        apollo.query(
            BandMessagesQuery(bandId, Optional.presentIfNotNull(limit), Optional.presentIfNotNull(before))
        ).execute().toOutcome { d -> d.bandMessages.map { it.messageFields } }

    suspend fun send(bandId: String, body: String): Outcome<MessageFields> =
        apollo.mutation(SendMessageMutation(bandId, body)).execute()
            .toOutcome { it.sendMessage.messageFields }

    private suspend fun issueTicket(): String? =
        apollo.mutation(IssueWsTicketMutation()).execute().data?.issueWsTicket

    /** Live band chat. Issues a fresh WS ticket, then streams new messages. */
    suspend fun liveMessages(bandId: String): Flow<MessageFields> {
        val ticket = issueTicket() ?: throw IllegalStateException("Could not obtain a chat ticket")
        return apollo.subscription(MessageAddedSubscription(bandId, ticket))
            .toFlow()
            .mapNotNull { it.data?.messageAdded?.messageFields }
    }
}
