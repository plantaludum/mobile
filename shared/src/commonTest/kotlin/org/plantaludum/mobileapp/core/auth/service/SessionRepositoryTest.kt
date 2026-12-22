package org.plantaludum.mobileapp.core.auth.service

import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.plantaludum.mobileapp.core.auth.model.AuthException
import org.plantaludum.mobileapp.core.auth.model.SessionState
import org.plantaludum.mobileapp.core.auth.model.TokenSet
import org.plantaludum.mobileapp.core.auth.model.UserProfile
import org.plantaludum.mobileapp.core.database.maintenance.CacheMaintenanceDao
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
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

private class FakeCacheMaintenanceDao : CacheMaintenanceDao {
    var clears = 0
    override suspend fun clearQuizzes() { clears++ }
    override suspend fun clearTaxons() = Unit
}

@OptIn(ExperimentalTime::class)
class SessionRepositoryTest {

    private val clock = TestClock()

    private fun tokens(expiresIn: Duration) = TokenSet(
        accessToken = "old-access", refreshToken = "old-refresh",
        idToken = testIdToken("user-123"), expiresAt = clock.now + expiresIn,
    )

    // The mock engine answers on a real dispatcher, so wait for the restored state, not for idleness.
    private suspend fun TestScope.session(
        auth: TestAuthenticator,
        dao: CacheMaintenanceDao = FakeCacheMaintenanceDao(),
        choice: GuestChoiceStore = FakeGuestChoiceStore(),
    ) =
        SessionRepository(auth, dao, choice, backgroundScope, clock).also { repo ->
            repo.state.first { it !is SessionState.Loading }
            advanceUntilIdle()
        }

    @Test
    fun aFreshTokenAtStartupNeedsNoNetwork() = runTest {
        val auth = TestAuthenticator(engine = tokenEndpoint(HttpStatusCode.OK)).apply { stored = tokens(5.minutes) }
        val repo = session(auth)
        assertIs<SessionState.Authenticated>(repo.state.value)
        assertEquals("old-access", repo.validAccessToken())
        assertEquals(0, auth.refreshCalls)
    }

    @Test
    fun anOfflineRelaunchWithAnExpiredTokenKeepsTheSession() = runTest {
        val expired = tokens((-10).minutes)
        val auth = TestAuthenticator(engine = tokenEndpoint(HttpStatusCode.OK, offline = true)).apply { stored = expired }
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
                val auth = TestAuthenticator(engine = tokenEndpoint(status)).apply { stored = tokens((-1).minutes) }
                val repo = session(auth)
                assertIs<SessionState.Authenticated>(repo.state.value)
                assertEquals(0, auth.logoutCalls)
            }
    }

    @Test
    fun anExplicitRejectionAtStartupSignsOut() = runTest {
        listOf(HttpStatusCode.BadRequest, HttpStatusCode.Unauthorized).forEach { status ->
            val auth = TestAuthenticator(engine = tokenEndpoint(status)).apply { stored = tokens((-1).minutes) }
            val repo = session(auth)
            assertEquals(SessionState.Unauthenticated, repo.state.value)
            assertEquals(1, auth.logoutCalls)
            assertNull(auth.stored)
        }
    }

    @Test
    fun offlineValidAccessTokenReturnsNullWithoutChangingTheState() = runTest {
        val auth = TestAuthenticator(engine = tokenEndpoint(HttpStatusCode.OK, offline = true)).apply { stored = tokens((-1).minutes) }
        val repo = session(auth)
        val before = repo.state.value

        assertNull(repo.validAccessToken())
        assertEquals(before, repo.state.value)
    }

    @Test
    fun theBrakeSkipsRefreshesForThirtySecondsAfterAnUnreachableServer() = runTest {
        val auth = TestAuthenticator(engine = tokenEndpoint(HttpStatusCode.OK, offline = true)).apply { stored = tokens((-1).minutes) }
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
        val auth = TestAuthenticator(engine = tokenEndpoint(HttpStatusCode.OK, offline = true)).apply { stored = tokens((-1).minutes) }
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
        val auth = TestAuthenticator(engine = tokenEndpoint(HttpStatusCode.OK, offline = true)).apply { stored = tokens((-1).minutes) }
        val repo = session(auth)

        auth.engine = tokenEndpoint(HttpStatusCode.BadRequest)
        clock.advance(31.seconds)

        assertNull(repo.validAccessToken())
        assertEquals(SessionState.Unauthenticated, repo.state.value)
        assertEquals(1, auth.logoutCalls)
    }

    @Test
    fun cancellationIsPropagated() = runTest {
        val auth = TestAuthenticator(engine = tokenEndpoint(HttpStatusCode.OK)).apply { stored = tokens(5.minutes) }
        val repo = session(auth)
        auth.stored = tokens((-1).minutes)
        auth.cancelRefresh = true

        assertFailsWith<CancellationException> { repo.validAccessToken() }
    }

    @Test
    fun voluntaryLogoutStillPurgesTheCache() = runTest {
        val dao = FakeCacheMaintenanceDao()
        val auth = TestAuthenticator(engine = tokenEndpoint(HttpStatusCode.OK)).apply { stored = tokens(5.minutes) }
        val repo = session(auth, dao)

        repo.logout()

        assertEquals(SessionState.Unauthenticated, repo.state.value)
        assertEquals(1, dao.clears)
        assertEquals(1, auth.logoutCalls)
    }

    private fun signedOut() = TestAuthenticator(engine = tokenEndpoint(HttpStatusCode.OK))

    @Test
    fun aSignInAndASignUpForgetTheGuestChoiceBeforeTheSessionOpens() = runTest {
        listOf<suspend (SessionRepository) -> Result<Unit>>({ it.login() }, { it.register() }).forEach { signIn ->
            val choice = FakeGuestChoiceStore(initial = true)
            val auth = signedOut().apply {
                login = { tokens(5.minutes) }
                register = { tokens(5.minutes) }
            }
            val repo = session(auth, choice = choice)
            var stateWhenForgotten: SessionState? = null
            choice.onForget = { stateWhenForgotten = repo.state.value }

            assertTrue(signIn(repo).isSuccess)

            assertEquals(SessionState.Unauthenticated, stateWhenForgotten)
            assertEquals(false, choice.remembered.value)
            assertIs<SessionState.Authenticated>(repo.state.value)
        }
    }

    @Test
    fun aCancelledOrFailedAttemptKeepsTheGuestChoice() = runTest {
        listOf(AuthException.Cancelled(), AuthException.Failed("server error")).forEach { failure ->
            val choice = FakeGuestChoiceStore(initial = true)
            val repo = session(signedOut().apply { login = { throw failure } }, choice = choice)

            assertEquals(failure, repo.login().exceptionOrNull())

            assertEquals(true, choice.remembered.value)
            assertEquals(SessionState.Unauthenticated, repo.state.value)
        }
    }

    @Test
    fun noGuestChoiceIsLeftAfterASignOutThatFollowsASignIn() = runTest {
        val choice = FakeGuestChoiceStore(initial = true)
        val repo = session(signedOut().apply { login = { tokens(5.minutes) } }, choice = choice)

        repo.login()
        repo.logout()

        assertEquals(SessionState.Unauthenticated, repo.state.value)
        assertEquals(false, choice.remembered.value)
    }

    @Test
    fun noGuestChoiceIsLeftAfterARenewalRefusedAtLaunchThatFollowsASignIn() = runTest {
        val choice = FakeGuestChoiceStore(initial = true)
        val auth = signedOut().apply { login = { tokens((-1).minutes) } }
        session(auth, choice = choice).login()

        auth.engine = tokenEndpoint(HttpStatusCode.BadRequest)
        val relaunched = session(auth, choice = choice)

        assertEquals(SessionState.Unauthenticated, relaunched.state.value)
        assertEquals(false, choice.remembered.value)
    }

    @Test
    fun continuingAsGuestRemembersTheChoice() = runTest {
        val choice = FakeGuestChoiceStore()
        val repo = session(signedOut(), choice = choice)

        repo.continueAsGuest()

        assertEquals(true, choice.remembered.value)
        assertEquals(SessionState.Unauthenticated, repo.state.value)
    }

    @Test
    fun aStorageFailureBlocksNeitherTheSignInNorTheGuestEntry() = runTest {
        val choice = FakeGuestChoiceStore(initial = true).apply { failing = true }
        val repo = session(signedOut().apply { login = { tokens(5.minutes) } }, choice = choice)

        repo.continueAsGuest()
        assertTrue(repo.login().isSuccess)

        assertIs<SessionState.Authenticated>(repo.state.value)
    }
}
