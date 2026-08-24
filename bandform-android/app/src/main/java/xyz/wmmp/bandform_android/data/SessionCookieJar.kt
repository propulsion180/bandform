package xyz.wmmp.bandform_android.data

import android.content.Context
import okhttp3.Cookie
import okhttp3.CookieJar
import okhttp3.HttpUrl

/**
 * Persists the backend's `session` cookie so the login survives app restarts.
 *
 * The backend authenticates purely via an HttpOnly `session` cookie carrying the
 * JWT (see AuthResolver.login / JwtAuthFilter) -- there is no Bearer-token path --
 * so the native client must capture Set-Cookie on login and replay it on every
 * later HTTP request and on the WebSocket upgrade. `HttpOnly`/`SameSite` are
 * browser-only and irrelevant to OkHttp.
 *
 * OkHttp calls [loadForRequest]/[saveFromResponse] synchronously on the network
 * thread, so the cookie lives in an in-memory field backed by SharedPreferences.
 * We only track the single `session` cookie (all the backend sets).
 */
class SessionCookieJar(context: Context) : CookieJar {
    private val prefs = context.getSharedPreferences("session", Context.MODE_PRIVATE)

    @Volatile
    private var sessionCookie: Cookie? = null

    init {
        // Rehydrate on construction so a persisted session is available before the
        // first request. We store the host it was set for so Cookie.parse can rebuild it.
        val value = prefs.getString(KEY_VALUE, null)
        val host = prefs.getString(KEY_HOST, null)
        if (value != null && host != null) {
            val url = HttpUrl.Builder().scheme("http").host(host).build()
            sessionCookie = Cookie.Builder()
                .name(COOKIE_NAME)
                .value(value)
                .domain(host)
                .path("/")
                .build()
                .takeIf { it.matches(url) }
        }
    }

    val hasSession: Boolean get() = sessionCookie != null

    override fun saveFromResponse(url: HttpUrl, cookies: List<Cookie>) {
        val session = cookies.lastOrNull { it.name == COOKIE_NAME } ?: return
        if (session.value.isEmpty() || session.expiresAt < System.currentTimeMillis()) {
            // logout / expiry clears it (Max-Age=0).
            clear()
        } else {
            sessionCookie = session
            prefs.edit()
                .putString(KEY_VALUE, session.value)
                .putString(KEY_HOST, url.host)
                .apply()
        }
    }

    override fun loadForRequest(url: HttpUrl): List<Cookie> {
        val cookie = sessionCookie ?: return emptyList()
        return if (cookie.matches(url)) listOf(cookie) else emptyList()
    }

    fun clear() {
        sessionCookie = null
        prefs.edit().clear().apply()
    }

    companion object {
        private const val COOKIE_NAME = "session"
        private const val KEY_VALUE = "session_value"
        private const val KEY_HOST = "session_host"
    }
}
