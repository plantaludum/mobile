package org.plantaludum.mobileapp.core.data

import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.plugins.auth.Auth
import io.ktor.client.plugins.auth.providers.BearerTokens
import io.ktor.client.plugins.auth.providers.bearer
import org.plantaludum.api.sdk.PlantaludumClient
import org.plantaludum.mobileapp.config.BuildKonfig

class ApiClient(
    engine: HttpClientEngine,
    accessTokenProvider: suspend () -> String?,
): PlantaludumClient(
    engine,
    baseUrl = BuildKonfig.API_BASE_URL,
    configure = {
        install(Auth) {
            bearer {
                loadTokens { accessTokenProvider()?.let { BearerTokens(it, "") } }
                refreshTokens { accessTokenProvider()?.let { BearerTokens(it, "") } }
                sendWithoutRequest { request -> request.url.host == BuildKonfig.API_BASE_URL }
            }
        }
    }
) {
}
