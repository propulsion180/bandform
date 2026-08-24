package xyz.wmmp.bandform_android.data.repo

import com.apollographql.apollo.api.Optional
import xyz.wmmp.bandform.CreateBandMemberMutation
import xyz.wmmp.bandform.CreateBandMutation
import xyz.wmmp.bandform.CreateBandPositionMutation
import xyz.wmmp.bandform.GetBandQuery
import xyz.wmmp.bandform.GetBandsQuery
import xyz.wmmp.bandform.RandomizedBandCreatorMutation
import xyz.wmmp.bandform.RecommendBandsQuery
import xyz.wmmp.bandform.RecommendUsersQuery
import xyz.wmmp.bandform.fragment.BandCardFields
import xyz.wmmp.bandform.fragment.BandDetailFields
import xyz.wmmp.bandform.fragment.UserSummary
import xyz.wmmp.bandform_android.data.Outcome
import xyz.wmmp.bandform_android.data.toOutcome
import xyz.wmmp.bandform_android.di.AppContainer

class BandRepository(container: AppContainer) : Repo(container) {

    suspend fun allBands(): Outcome<List<BandCardFields>> =
        apollo.query(GetBandsQuery()).execute()
            .toOutcome { d -> d.bands.map { it.bandCardFields } }

    suspend fun recommendBands(
        withinCity: Boolean,
        withinCountry: Boolean,
        sameGenre: Boolean,
        locGenreWeight: Int,
    ): Outcome<List<BandCardFields>> =
        apollo.query(
            RecommendBandsQuery(withinCity, withinCountry, sameGenre, locGenreWeight)
        ).execute().toOutcome { d -> d.recommendBand.map { it.bandCardFields } }

    suspend fun band(id: String): Outcome<BandDetailFields?> =
        apollo.query(GetBandQuery(id)).execute()
            .toOutcome { d -> d.band?.bandDetailFields }

    suspend fun recommendUsers(
        positionId: String,
        withinCity: Boolean,
        withinCountry: Boolean,
        sameGenre: Boolean,
        singleInstrument: Boolean,
        locGenreWeight: Int,
    ): Outcome<List<UserSummary>> =
        apollo.query(
            RecommendUsersQuery(
                positionId, withinCity, withinCountry, sameGenre, singleInstrument, locGenreWeight
            )
        ).execute().toOutcome { d -> d.recommendUser.map { it.userSummary } }

    suspend fun createBand(
        name: String,
        description: String,
        city: String,
        country: String,
        genres: List<String>,
    ): Outcome<BandDetailFields> =
        apollo.mutation(CreateBandMutation(name, description, city, country, genres))
            .execute().toOutcome { it.createBand.bandDetailFields }

    suspend fun randomizedBandCreator(
        yourUID: String,
        yourInstrument: String,
        yourRole: String?,
        name: String,
        instruments: List<String>,
        city: String,
        country: String,
        genres: List<String>,
        description: String,
        instrumentSearchDepth: Int,
    ): Outcome<BandDetailFields> =
        apollo.mutation(
            RandomizedBandCreatorMutation(
                yourUID = yourUID,
                yourInstrument = yourInstrument,
                yourRole = Optional.presentIfNotNull(yourRole),
                name = name,
                instruments = instruments,
                city = city,
                country = country,
                genres = genres,
                description = description,
                instrumentSearchDepth = instrumentSearchDepth,
            )
        ).execute().toOutcome { it.randomizedBandCreator.bandDetailFields }

    suspend fun createBandPosition(
        bandId: String,
        instrumentName: String,
        description: String,
    ): Outcome<Unit> =
        apollo.mutation(CreateBandPositionMutation(bandId, instrumentName, description))
            .execute().toOutcome { }

    suspend fun createBandMember(
        bandId: String,
        userId: String,
        instrumentNames: List<String>,
        role: String?,
    ): Outcome<Unit> =
        apollo.mutation(
            CreateBandMemberMutation(
                bID = bandId,
                uID = userId,
                instrumentNames = Optional.presentIfNotNull(instrumentNames),
                role = Optional.presentIfNotNull(role),
            )
        ).execute().toOutcome { }
}
