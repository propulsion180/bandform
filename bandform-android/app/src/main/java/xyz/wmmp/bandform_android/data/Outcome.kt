package xyz.wmmp.bandform_android.data

import com.apollographql.apollo.api.ApolloResponse
import com.apollographql.apollo.api.Operation

/** A GraphQL call either yields data or a human-readable failure message. */
sealed interface Outcome<out T> {
    data class Success<T>(val data: T) : Outcome<T>
    data class Failure(val message: String) : Outcome<Nothing>
}

/**
 * Normalises an Apollo response into an [Outcome]. Network faults surface as the
 * transport message; GraphQL errors (e.g. BAD_REQUEST validation from
 * GraphQlExceptionResolver) surface as the first error's message.
 */
fun <D : Operation.Data, R> ApolloResponse<D>.toOutcome(map: (D) -> R): Outcome<R> {
    exception?.let { return Outcome.Failure(it.message ?: "Network error") }
    if (hasErrors()) {
        return Outcome.Failure(errors?.firstOrNull()?.message ?: "Request failed")
    }
    val body = data ?: return Outcome.Failure("Empty response")
    return Outcome.Success(map(body))
}
