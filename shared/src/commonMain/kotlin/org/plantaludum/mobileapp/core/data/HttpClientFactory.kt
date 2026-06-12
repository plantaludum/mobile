package org.plantaludum.mobileapp.core.data

import io.ktor.client.HttpClient
import io.ktor.client.HttpClientConfig
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.auth.Auth
import io.ktor.client.plugins.auth.providers.BearerTokens
import io.ktor.client.plugins.auth.providers.bearer
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.defaultRequest
import io.ktor.client.plugins.logging.LogLevel
import io.ktor.client.plugins.logging.Logger
import io.ktor.client.plugins.logging.Logging
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json

/** Koin qualifier for the Bearer-authenticated [HttpClient]. */
const val AUTHENTICATED_CLIENT = "authenticated_client"

object HttpClientFactory {

    /** Plain client (no auth). Used for unauthenticated calls such as the token endpoint. */
    fun create(engine: HttpClientEngine): HttpClient =
        HttpClient(engine) {
            commonConfig()
            install(Auth) {}
            defaultRequest {
                contentType(ContentType.Application.Json)
            }
        }

    /**
     * Client that automatically attaches a Bearer access token to every request and
     * refreshes it on demand. [accessTokenProvider] returns an always-valid token
     * (e.g. `SessionRepository::validAccessToken`), or null when unauthenticated.
     */
    fun createAuthenticated(
        engine: HttpClientEngine,
        trustedHosts: Set<String>,
        accessTokenProvider: suspend () -> String?,
    ): HttpClient =
        HttpClient(engine) {
            commonConfig()
            install(Auth) {
                bearer {
                    loadTokens { accessTokenProvider()?.let { BearerTokens(it, "") } }
                    refreshTokens { accessTokenProvider()?.let { BearerTokens(it, "") } }
                    // Attach the token proactively (no 401 round-trip), but ONLY to our
                    // own backend — never leak it to third parties (e.g. GBIF).
                    sendWithoutRequest { request -> request.url.host in trustedHosts }
                }
            }
            defaultRequest {
                contentType(ContentType.Application.Json)
            }
        }

    private fun HttpClientConfig<*>.commonConfig() {
        install(ContentNegotiation) {
            json(json = Json { ignoreUnknownKeys = true })
        }
        install(HttpTimeout) {
            socketTimeoutMillis = 20_000L
            requestTimeoutMillis = 20_000L
        }
        install(Logging) {
            logger = object : Logger {
                override fun log(message: String) {
                    println(message)
                }
            }
            level = LogLevel.ALL
        }
    }
}