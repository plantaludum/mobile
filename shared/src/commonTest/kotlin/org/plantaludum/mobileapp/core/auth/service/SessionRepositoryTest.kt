package org.plantaludum.mobileapp.core.auth.service

import io.ktor.client.engine.mock.MockEngine
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.plantaludum.mobileapp.core.auth.model.SessionState
import org.plantaludum.mobileapp.core.auth.model.TokenSet
import org.plantaludum.mobileapp.core.auth.model.UserProfile
import org.plantaludum.mobileapp.core.database.maintenance.CacheMaintenanceDao
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.ExperimentalTime
import kotlin.time.Instant

@OptIn(ExperimentalTime::class)
private class TestClock(var now: Instant = Instant.fromEpochSeconds(1_800_000_000)) : Clock {
    override fun now(): Instant = now
    fun advance(by: Duration) { now += by }
}

@OptIn(ExperimentalEncodingApi::class)
private fun idToken(subject: String): String {
    val payload = Base64.UrlSafe.withPadding(Base64.PaddingOption.ABSENT)
        .encode("""{"sub":"$subject","preferred_username":"jane"}""".encodeToByteArray())
    return "e30.$payload.signature"
}

private class FakeCacheMaintenanceDao : CacheMaintenanceDao {
    var clears = 0
    override suspend fun clearQuizzes() { clears++ }
    override suspend fun clearTaxons() = Unit
}

/**
 * In-memory stand-in for [AuthService]: token storage lives in [stored], and [refresh] runs the
 * real HTTP refresh request against [engine], so that the status classification under test is
 * the production one.
 */
private class FakeAuthenticator(var engine: MockEngine) : SessionAuthenticator {
    var stored: TokenSet? = null
    var refreshCalls = 0
    var logoutCalls = 0
    var cancelRefresh = false

    override suspend fun login(): TokenSet = error("unused")
    override suspend fun register(): TokenSet = error("unused")
    override suspend fun currentTokens(): TokenSet? = stored
    override suspend fun logout() { logoutCalls++; stored = null }
    override suspend fun refresh(refreshToken: String, idToken: String): TokenSet {
        refreshCalls++
        if (cancelRefresh) throw CancellationException("cancelled")
        return testHttpClient(engine)
            .requestTokenRefresh("http://keycloak.test/token", "client", refreshToken, idToken)
            .also { stored = it }
    }
}

@OptIn(ExperimentalTime::class)
class SessionRepositoryTest {

    private val clock = TestClock()

    private fun tokens(expiresIn: Duration) = TokenSet(
        accessToken = "old-access", refreshToken = "old-refresh",
        idToken = idToken("user-123"), expiresAt = clock.now + expiresIn,
    )

    // The mock engine answers on a real dispatcher, so wait for the restored state, not for idleness.
    private suspend fun TestScope.session(auth: FakeAuthenticator, dao: CacheMaintenanceDao = FakeCacheMaintenanceDao()) =
        SessionRepository(auth, dao, backgroundScope, clock).also { repo ->
            repo.state.first { it !is SessionState.Loading }
            advanceUntilIdle()
        }

    @Test
    fun aFreshTokenAtStartupNeedsNoNetwork() = runTest {
        val auth = FakeAuthenticator(tokenEndpoint(HttpStatusCode.OK)).apply { stored = tokens(5.minutes) }
        val repo = session(auth)
        assertIs<SessionState.Authenticated>(repo.state.value)
        assertEquals("old-access", repo.validAccessToken())
        assertEquals(0, auth.refreshCalls)
    }

    @Test
    fun anOfflineRelaunchWithAnExpiredTokenKeepsTheSession() = runTest {
        val expired = tokens((-10).minutes)
        val auth = FakeAuthenticator(tokenEndpoint(HttpStatusCode.OK, offline = true)).apply { stored = expired }
        val repo = session(auth)

        val state = assertIs<SessionState.Authenticated>(repo.state.value)
        assertEquals(expired, state.tokens)
        assertEquals(expired, auth.stored)
        assertEquals("user-123", UserProfile.fromIdToken(expired.idToken)?.subject)
        assertEquals("user-123", repo.profile.first { it != null }?.subject)
        assertEquals(0, auth.logoutCalls)
    }

    @Test
    fun serverErrorsAndRateLimitsKeepTheSession() = runTest {
        listOf(HttpStatusCode.ServiceUnavailable, HttpStatusCode.TooManyRequests, HttpStatusCode.InternalServerError)
            .forEach { status ->
                val auth = FakeAuthenticator(tokenEndpoint(status)).apply { stored = tokens((-1).minutes) }
                val repo = session(auth)
                assertIs<SessionState.Authenticated>(repo.state.value)
                assertEquals(0, auth.logoutCalls)
            }
    }

    @Test
    fun anExplicitRejectionAtStartupSignsOut() = runTest {
        listOf(HttpStatusCode.BadRequest, HttpStatusCode.Unauthorized).forEach { status ->
            val auth = FakeAuthenticator(tokenEndpoint(status)).apply { stored = tokens((-1).minutes) }
            val repo = session(auth)
            assertEquals(SessionState.Unauthenticated, repo.state.value)
            assertEquals(1, auth.logoutCalls)
            assertNull(auth.stored)
        }
    }

    @Test
    fun offlineValidAccessTokenReturnsNullWithoutChangingTheState() = runTest {
        val auth = FakeAuthenticator(tokenEndpoint(HttpStatusCode.OK, offline = true)).apply { stored = tokens((-1).minutes) }
        val repo = session(auth)
        val before = repo.state.value

        assertNull(repo.validAccessToken())
        assertEquals(before, repo.state.value)
    }

    @Test
    fun theBrakeSkipsRefreshesForThirtySecondsAfterAnUnreachableServer() = runTest {
        val auth = FakeAuthenticator(tokenEndpoint(HttpStatusCode.OK, offline = true)).apply { stored = tokens((-1).minutes) }
        val repo = session(auth)
        assertEquals(1, auth.refreshCalls)

        repo.validAccessToken()
        clock.advance(29.seconds)
        repo.validAccessToken()
        assertEquals(1, auth.refreshCalls)

        clock.advance(2.seconds)
        repo.validAccessToken()
        assertEquals(2, auth.refreshCalls)
    }

    @Test
    fun backOnlineTheTokenIsRefreshedWithoutSigningIn() = runTest {
        val auth = FakeAuthenticator(tokenEndpoint(HttpStatusCode.OK, offline = true)).apply { stored = tokens((-1).minutes) }
        val repo = session(auth)

        auth.engine = tokenEndpoint(HttpStatusCode.OK)
        clock.advance(31.seconds)

        assertEquals("new-access", repo.validAccessToken())
        val state = assertIs<SessionState.Authenticated>(repo.state.value)
        assertEquals("new-access", state.tokens.accessToken)
        assertEquals(0, auth.logoutCalls)
    }

    @Test
    fun aRejectionWhenBackOnlineSignsOut() = runTest {
        val auth = FakeAuthenticator(tokenEndpoint(HttpStatusCode.OK, offline = true)).apply { stored = tokens((-1).minutes) }
        val repo = session(auth)

        auth.engine = tokenEndpoint(HttpStatusCode.BadRequest)
        clock.advance(31.seconds)

        assertNull(repo.validAccessToken())
        assertEquals(SessionState.Unauthenticated, repo.state.value)
        assertEquals(1, auth.logoutCalls)
    }

    @Test
    fun cancellationIsPropagated() = runTest {
        val auth = FakeAuthenticator(tokenEndpoint(HttpStatusCode.OK)).apply { stored = tokens(5.minutes) }
        val repo = session(auth)
        auth.stored = tokens((-1).minutes)
        auth.cancelRefresh = true

        assertFailsWith<CancellationException> { repo.validAccessToken() }
    }

    @Test
    fun voluntaryLogoutStillPurgesTheCache() = runTest {
        val dao = FakeCacheMaintenanceDao()
        val auth = FakeAuthenticator(tokenEndpoint(HttpStatusCode.OK)).apply { stored = tokens(5.minutes) }
        val repo = session(auth, dao)

        repo.logout()

        assertEquals(SessionState.Unauthenticated, repo.state.value)
        assertEquals(1, dao.clears)
        assertEquals(1, auth.logoutCalls)
    }
}
