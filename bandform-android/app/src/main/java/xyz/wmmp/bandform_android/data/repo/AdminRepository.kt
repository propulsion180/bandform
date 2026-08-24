package xyz.wmmp.bandform_android.data.repo

import xyz.wmmp.bandform.AdminBandsQuery
import xyz.wmmp.bandform.AdminResetPasswordMutation
import xyz.wmmp.bandform.AdminUsersQuery
import xyz.wmmp.bandform.DeleteBandMutation
import xyz.wmmp.bandform.DeleteUserMutation
import xyz.wmmp.bandform.UnlockUserMutation
import xyz.wmmp.bandform_android.data.Outcome
import xyz.wmmp.bandform_android.data.toOutcome
import xyz.wmmp.bandform_android.di.AppContainer

class AdminRepository(container: AppContainer) : Repo(container) {

    suspend fun users(): Outcome<List<AdminUsersQuery.User>> =
        apollo.query(AdminUsersQuery()).execute().toOutcome { it.users }

    suspend fun bands(): Outcome<List<AdminBandsQuery.Band>> =
        apollo.query(AdminBandsQuery()).execute().toOutcome { it.bands }

    suspend fun unlockUser(id: String): Outcome<Unit> =
        apollo.mutation(UnlockUserMutation(id)).execute().toOutcome { }

    /** Returns the freshly generated temp password for the admin to relay once. */
    suspend fun resetPassword(id: String): Outcome<String> =
        apollo.mutation(AdminResetPasswordMutation(id)).execute()
            .toOutcome { it.adminResetPassword }

    suspend fun deleteUser(id: String): Outcome<Unit> =
        apollo.mutation(DeleteUserMutation(id)).execute().toOutcome { }

    suspend fun deleteBand(id: String): Outcome<Unit> =
        apollo.mutation(DeleteBandMutation(id)).execute().toOutcome { }
}
