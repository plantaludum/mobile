package org.plantaludum.mobileapp.core.auth.browser

import android.net.Uri
import net.openid.appauth.connectivity.ConnectionBuilder
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.TimeUnit

/**
 * DEV ONLY. Unlike AppAuth's `DefaultConnectionBuilder`, this allows plain-HTTP
 * connections so the token exchange can hit a local Keycloak over `http://`.
 * Must never be used against a production endpoint.
 */
object DevConnectionBuilder : ConnectionBuilder {

    private val CONNECT_TIMEOUT_MS = TimeUnit.SECONDS.toMillis(15).toInt()
    private val READ_TIMEOUT_MS = TimeUnit.SECONDS.toMillis(10).toInt()

    override fun openConnection(uri: Uri): HttpURLConnection {
        val connection = URL(uri.toString()).openConnection() as HttpURLConnection
        connection.connectTimeout = CONNECT_TIMEOUT_MS
        connection.readTimeout = READ_TIMEOUT_MS
        connection.instanceFollowRedirects = false
        return connection
    }
}