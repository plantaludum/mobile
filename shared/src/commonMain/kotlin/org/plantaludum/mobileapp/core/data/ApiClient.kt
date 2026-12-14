package org.plantaludum.mobileapp.core.data

import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.plugins.logging.LogLevel
import io.ktor.client.plugins.logging.Logging
import org.plantaludum.api.sdk.PlantaludumClient
import org.plantaludum.mobileapp.config.BuildKonfig
import org.plantaludum.mobileapp.core.i18n.getSystemLanguageTag

/**
 * Plantaludum API client bound to the active BuildKonfig flavor.
 *
 * The bearer token is supplied through [PlantaludumClient]'s `tokenProvider`, which
 * attaches it proactively to every request (and refreshes it on a 401) instead of
 * waiting for a challenge. Only this client's requests carry the token — the GBIF
 * client is a separate instance.
 */
class ApiClient(
    engine: HttpClientEngine,
    languageTag: () -> String = ::getSystemLanguageTag,
    accessTokenProvider: suspend () -> String?,
): PlantaludumClient(
    engine,
    baseUrl = BuildKonfig.API_BASE_URL,
    tokenProvider = accessTokenProvider,
    configure = {
        // INFO logs method + URL + status (never headers), so a wrong host/port or a
        // path caught by another local server is immediately visible in the console.
        install(Logging) {
            level = LogLevel.INFO
        }
        install(acceptLanguagePlugin(languageTag))
    }
) {
}
