package xyz.wmmp.bandform_android.data.repo

import com.apollographql.apollo.ApolloClient
import xyz.wmmp.bandform_android.di.AppContainer

/** Base for repositories: exposes the current Apollo client from the container. */
abstract class Repo(protected val container: AppContainer) {
    protected val apollo: ApolloClient get() = container.apollo
}
