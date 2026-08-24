package xyz.wmmp.bandform_android.data

import com.apollographql.apollo.ApolloClient
import com.apollographql.apollo.network.http.HttpNetworkTransport
import com.apollographql.apollo.network.okHttpClient
import com.apollographql.apollo.network.websocket.GraphQLWsProtocol
import com.apollographql.apollo.network.websocket.WebSocketNetworkTransport
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

/**
 * Builds the single [ApolloClient] the app uses.
 *
 * - HTTP queries/mutations go through an [HttpNetworkTransport] wired with an
 *   OkHttp client carrying [cookieJar], so the `session` cookie is captured on
 *   login and replayed automatically. (The OkHttp client is set on the transport,
 *   not the ApolloClient builder: Apollo rejects builder-level okHttpClient when a
 *   custom subscriptionNetworkTransport is also configured.)
 * - Subscriptions use a WebSocket transport to `/graphql-ws` with the
 *   graphql-transport-ws protocol (what Spring for GraphQL speaks). Both
 *   `notifications` and `messageAdded` authorize via a short-lived `ticket`
 *   argument (from the issueWsTicket mutation), so the WS transport needs no
 *   cookie of its own.
 */
object ApolloProvider {
    fun create(config: ServerConfig, cookieJar: SessionCookieJar): ApolloClient {
        val okHttp = OkHttpClient.Builder()
            .cookieJar(cookieJar)
            // Fail fast when the server is unreachable (wrong LAN IP, backend down),
            // so the initial `me` query doesn't hang the launch spinner forever.
            .connectTimeout(10, TimeUnit.SECONDS)
            .callTimeout(20, TimeUnit.SECONDS)
            .build()

        val httpTransport = HttpNetworkTransport.Builder()
            .serverUrl(config.graphQlUrl)
            .okHttpClient(okHttp)
            .build()

        val wsTransport = WebSocketNetworkTransport.Builder()
            .serverUrl(config.webSocketUrl)
            .wsProtocol(GraphQLWsProtocol())
            .build()

        return ApolloClient.Builder()
            .networkTransport(httpTransport)
            .subscriptionNetworkTransport(wsTransport)
            .build()
    }
}
