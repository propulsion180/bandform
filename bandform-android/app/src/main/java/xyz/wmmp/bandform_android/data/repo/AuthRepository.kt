package xyz.wmmp.bandform_android.data.repo

import com.apollographql.apollo.api.Optional
import xyz.wmmp.bandform.ChangePasswordMutation
import xyz.wmmp.bandform.CreateUserMutation
import xyz.wmmp.bandform.GetMeQuery
import xyz.wmmp.bandform.LoginMutation
import xyz.wmmp.bandform.LogoutMutation
import xyz.wmmp.bandform.fragment.MeFields
import xyz.wmmp.bandform.type.UserStatus
import xyz.wmmp.bandform_android.data.Outcome
import xyz.wmmp.bandform_android.data.toOutcome
import xyz.wmmp.bandform_android.di.AppContainer

class AuthRepository(container: AppContainer) : Repo(container) {

    /** The authenticated user, or null if the session cookie is missing/expired. */
    suspend fun me(): MeFields? =
        apollo.query(GetMeQuery()).execute().data?.me?.meFields

    suspend fun login(name: String, password: String): Outcome<Unit> =
        apollo.mutation(LoginMutation(name, password)).execute().toOutcome { }

    suspend fun logout(): Outcome<Unit> =
        apollo.mutation(LogoutMutation()).execute().toOutcome { }

    suspend fun changePassword(newPassword: String): Outcome<Unit> =
        apollo.mutation(ChangePasswordMutation(newPassword)).execute().toOutcome { }

    suspend fun createUser(
        name: String,
        email: String,
        password: String,
        age: Int,
        city: String,
        country: String,
        description: String,
        genres: List<String>,
        instruments: List<String>,
        status: UserStatus?,
    ): Outcome<Unit> =
        apollo.mutation(
            CreateUserMutation(
                name = name,
                email = email,
                plainPassword = password,
                age = age,
                city = city,
                country = country,
                description = description,
                genres = genres,
                instruments = instruments,
                status = Optional.presentIfNotNull(status),
            )
        ).execute().toOutcome { }
}
