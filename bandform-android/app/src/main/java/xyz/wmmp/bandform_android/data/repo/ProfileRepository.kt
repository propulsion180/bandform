package xyz.wmmp.bandform_android.data.repo

import com.apollographql.apollo.api.Optional
import xyz.wmmp.bandform.UpdateUserMutation
import xyz.wmmp.bandform.type.UserStatus
import xyz.wmmp.bandform_android.data.Outcome
import xyz.wmmp.bandform_android.data.toOutcome
import xyz.wmmp.bandform_android.di.AppContainer

class ProfileRepository(container: AppContainer) : Repo(container) {

    suspend fun updateUser(
        id: String,
        name: String? = null,
        email: String? = null,
        age: Int? = null,
        city: String? = null,
        country: String? = null,
        description: String? = null,
        status: UserStatus? = null,
        genres: List<String>? = null,
        instruments: List<String>? = null,
    ): Outcome<Unit> =
        apollo.mutation(
            UpdateUserMutation(
                id = id,
                name = Optional.presentIfNotNull(name),
                email = Optional.presentIfNotNull(email),
                age = Optional.presentIfNotNull(age),
                city = Optional.presentIfNotNull(city),
                country = Optional.presentIfNotNull(country),
                description = Optional.presentIfNotNull(description),
                status = Optional.presentIfNotNull(status),
                genres = Optional.presentIfNotNull(genres),
                instruments = Optional.presentIfNotNull(instruments),
            )
        ).execute().toOutcome { }
}
