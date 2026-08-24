package xyz.wmmp.bandform_android.data.repo

import com.apollographql.apollo.api.Optional
import xyz.wmmp.bandform.AcceptRequestMutation
import xyz.wmmp.bandform.BandJoinRequestsQuery
import xyz.wmmp.bandform.CreateJoinRequestMutation
import xyz.wmmp.bandform.DeleteBandMemberMutation
import xyz.wmmp.bandform.DeleteJoinRequestMutation
import xyz.wmmp.bandform.InviteToBandMutation
import xyz.wmmp.bandform.RejectRequestMutation
import xyz.wmmp.bandform.UserJoinRequestsQuery
import xyz.wmmp.bandform.fragment.JoinRequestFields
import xyz.wmmp.bandform_android.data.Outcome
import xyz.wmmp.bandform_android.data.toOutcome
import xyz.wmmp.bandform_android.di.AppContainer

class RequestRepository(container: AppContainer) : Repo(container) {

    suspend fun userJoinRequests(uid: String): Outcome<List<JoinRequestFields>> =
        apollo.query(UserJoinRequestsQuery(uid)).execute()
            .toOutcome { d -> d.userJoinRequests?.map { it.joinRequestFields } ?: emptyList() }

    suspend fun bandJoinRequests(bid: String): Outcome<List<JoinRequestFields>> =
        apollo.query(BandJoinRequestsQuery(bid)).execute()
            .toOutcome { d -> d.bandJoinRequests?.map { it.joinRequestFields } ?: emptyList() }

    suspend fun createJoinRequest(
        uid: String,
        bid: String,
        positionId: String,
        interestedInstruments: List<String>?,
        message: String?,
    ): Outcome<Unit> =
        apollo.mutation(
            CreateJoinRequestMutation(
                uID = uid,
                bID = bid,
                bpId = positionId,
                interestedInstruments = Optional.presentIfNotNull(interestedInstruments),
                message = Optional.presentIfNotNull(message),
            )
        ).execute().toOutcome { }

    suspend fun inviteToBand(
        bid: String,
        positionId: String,
        uid: String,
        proposedRole: String,
        message: String?,
    ): Outcome<Unit> =
        apollo.mutation(
            InviteToBandMutation(
                bID = bid,
                bpId = positionId,
                uID = uid,
                proposedRole = proposedRole,
                message = Optional.presentIfNotNull(message),
            )
        ).execute().toOutcome { }

    suspend fun accept(id: String, bandRole: String?): Outcome<Unit> =
        apollo.mutation(AcceptRequestMutation(id, Optional.presentIfNotNull(bandRole)))
            .execute().toOutcome { }

    suspend fun reject(id: String): Outcome<Unit> =
        apollo.mutation(RejectRequestMutation(id)).execute().toOutcome { }

    suspend fun delete(id: String): Outcome<Unit> =
        apollo.mutation(DeleteJoinRequestMutation(Optional.present(id))).execute().toOutcome { }

    suspend fun deleteBandMember(memberId: String): Outcome<Unit> =
        apollo.mutation(DeleteBandMemberMutation(memberId)).execute().toOutcome { }
}
