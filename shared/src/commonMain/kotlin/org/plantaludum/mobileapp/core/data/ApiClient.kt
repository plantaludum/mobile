package org.plantaludum.mobileapp.core.data

import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.plugins.logging.LogLevel
import io.ktor.client.plugins.logging.Logging
import org.plantaludum.api.sdk.PlantaludumClient
import org.plantaludum.api.sdk.api.QuizStatisticsApi
import org.plantaludum.api.sdk.api.SpeciesDescriptionsApi
import org.plantaludum.api.sdk.api.StatusApi
import org.plantaludum.api.sdk.api.UserProfilesApi
import org.plantaludum.mobileapp.config.BuildKonfig
import org.plantaludum.mobileapp.core.network.ApiOutcomes
import org.plantaludum.mobileapp.core.network.apiOutcomesPlugin

/**
 * Plantaludum API client bound to the active BuildKonfig flavor.
 *
 * The bearer token is supplied through [PlantaludumClient]'s `tokenProvider`, which
 * attaches it proactively to every request (and refreshes it on a 401) instead of
 * waiting for a challenge. Only this client's requests carry the token — the GBIF
 * client is a separate instance.
 *
 * Every request reports its outcome to [apiOutcomes], except those of the status route.
 */
class ApiClient(
    engine: HttpClientEngine,
    languageTags: () -> List<String>,
    apiOutcomes: ApiOutcomes = ApiOutcomes(),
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
        install(acceptLanguagePlugin(languageTags))
        install(apiOutcomesPlugin(apiOutcomes))
    }
) {
    // The SDK facade does not expose these APIs yet, so they are built over its HTTP client,
    // which carries the bearer token.
    val userProfiles: UserProfilesApi by lazy { UserProfilesApi(BuildKonfig.API_BASE_URL.trimEnd('/'), httpClient) }
    val quizStatistics: QuizStatisticsApi by lazy { QuizStatisticsApi(BuildKonfig.API_BASE_URL.trimEnd('/'), httpClient) }
    val speciesDescriptions: SpeciesDescriptionsApi by lazy { SpeciesDescriptionsApi(BuildKonfig.API_BASE_URL.trimEnd('/'), httpClient) }
    val status: StatusApi by lazy { StatusApi(BuildKonfig.API_BASE_URL.trimEnd('/'), httpClient) }
}
