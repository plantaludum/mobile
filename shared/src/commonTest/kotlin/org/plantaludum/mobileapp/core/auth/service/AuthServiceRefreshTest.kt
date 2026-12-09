package org.plantaludum.mobileapp.core.auth.service

import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import org.plantaludum.mobileapp.core.auth.model.AuthException
import io.ktor.client.HttpClient
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

private const val TOKEN_ENDPOINT = "http://keycloak.test/realms/p/protocol/openid-connect/token"

internal class OfflineTestException : Exception("network unreachable")

internal fun tokenEndpoint(status: HttpStatusCode, offline: Boolean = false) = MockEngine {
    if (offline) throw OfflineTestException()
    respond(
        content = if (status == HttpStatusCode.OK) {
            """{"access_token":"new-access","refresh_token":"new-refresh","expires_in":300}"""
        } else {
            """{"error":"invalid_grant"}"""
        },
        status = status,
        headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
    )
}

/**
 * The app client also installs HttpTimeout, whose delay runs on the virtual clock of runTest and
 * would expire before the mock engine answers; the token request only needs JSON decoding.
 */
internal fun testHttpClient(engine: MockEngine) = HttpClient(engine) {
    install(ContentNegotiation) { json(Json { ignoreUnknownKeys = true }) }
}

class AuthServiceRefreshTest {

    private suspend fun refreshAgainst(engine: MockEngine) =
        testHttpClient(engine).requestTokenRefresh(TOKEN_ENDPOINT, "client", "old-refresh", "old-id")

    @Test
    fun successReturnsTheNewTokensAndKeepsTheIdTokenWhenOmitted() = runTest {
        val tokens = refreshAgainst(tokenEndpoint(HttpStatusCode.OK))
        assertEquals("new-access", tokens.accessToken)
        assertEquals("new-refresh", tokens.refreshToken)
        assertEquals("old-id", tokens.idToken)
    }

    @Test
    fun badRequestAndUnauthorizedAreRejections() = runTest {
        listOf(HttpStatusCode.BadRequest, HttpStatusCode.Unauthorized).forEach { status ->
            assertFailsWith<AuthException.Rejected> { refreshAgainst(tokenEndpoint(status)) }
        }
    }

    @Test
    fun tooManyRequestsAndServerErrorsAreFailuresNotRejections() = runTest {
        listOf(HttpStatusCode.TooManyRequests, HttpStatusCode.InternalServerError, HttpStatusCode.ServiceUnavailable)
            .forEach { status ->
                assertFailsWith<AuthException.Failed> { refreshAgainst(tokenEndpoint(status)) }
            }
    }

    @Test
    fun aNetworkFailurePropagatesUnchanged() = runTest {
        assertFailsWith<OfflineTestException> { refreshAgainst(tokenEndpoint(HttpStatusCode.OK, offline = true)) }
    }
}
