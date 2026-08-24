package xyz.wmmp.bandform_android.data

import android.content.Context
import xyz.wmmp.bandform_android.BuildConfig

/**
 * The backend origin the app talks to. Defaults to [BuildConfig.BF_API_ORIGIN]
 * (the dev PC's LAN address baked in at build time) but can be overridden at
 * runtime from the in-app server-URL field, so the LAN IP can change without a
 * rebuild. Stored in plain SharedPreferences -- this is a dev convenience, not a
 * secret.
 */
class ServerConfig(context: Context) {
    private val prefs = context.getSharedPreferences("server_config", Context.MODE_PRIVATE)

    /** e.g. "http://192.168.1.207:8080" -- no trailing slash, no path. */
    var origin: String
        get() = prefs.getString(KEY_ORIGIN, null)?.takeIf { it.isNotBlank() }
            ?: BuildConfig.BF_API_ORIGIN
        set(value) {
            prefs.edit().putString(KEY_ORIGIN, value.trim().trimEnd('/')).apply()
        }

    val graphQlUrl: String get() = "$origin/graphql"

    /** ws:// or wss:// origin + the server's websocket path (/graphql-ws). */
    val webSocketUrl: String
        get() = origin.replaceFirst("http", "ws") + "/graphql-ws"

    companion object {
        private const val KEY_ORIGIN = "origin"
    }
}
