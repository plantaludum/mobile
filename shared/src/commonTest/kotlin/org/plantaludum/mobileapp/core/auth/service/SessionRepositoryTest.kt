package org.plantaludum.mobileapp.core.auth.service

import org.plantaludum.mobileapp.core.analytics.AnalyticsCall
import org.plantaludum.mobileapp.core.analytics.AnalyticsEvent
import org.plantaludum.mobileapp.core.analytics.AuthOrigin
import org.plantaludum.mobileapp.core.analytics.NoOpAnalytics
import org.plantaludum.mobileapp.core.analytics.RecordingAnalytics
import org.plantaludum.mobileapp.core.analytics.SessionEvents
import io.ktor.client.engine.mock.MockEngine
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.plantaludum.mobileapp.core.auth.model.AccountAction
import org.plantaludum.mobileapp.core.auth.model.AccountActionOutcome
import org.plantaludum.mobileapp.core.auth.model.AccountActionResult
import org.plantaludum.mobileapp.core.auth.model.AccountActionStatus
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
    override suspend fun clearAccountProfiles() = Unit
    override suspend fun clearAccountProfileSections() = Unit
    override suspend fun clearSpeciesDetails() = Unit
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
        deletion: AccountDeletionStore = FakeAccountDeletionStore(),
        wipe: DeviceWipe = FakeDeviceWipe(),
        events: SessionEvents = SessionEvents(NoOpAnalytics),
        beforeSignOut: suspend () -> Unit = {},
    ) =
        SessionRepository(auth, dao, choice, deletion, wipe, backgroundScope, clock, events, beforeSignOut).also { repo ->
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
    fun aConnectionCheckOfAGuestRenewsNothing() = runTest {
        val auth = TestAuthenticator(engine = tokenEndpoint(HttpStatusCode.OK))
        val repo = session(auth)

        assertEquals(RenewalOutcome.NotNeeded, repo.renewForConnectionCheck())
        assertEquals(0, auth.refreshCalls)
    }

    @Test
    fun aConnectionCheckWithAFreshTokenRenewsNothing() = runTest {
        val auth = TestAuthenticator(engine = tokenEndpoint(HttpStatusCode.OK)).apply { stored = tokens(5.minutes) }
        val repo = session(auth)

        assertEquals(RenewalOutcome.NotNeeded, repo.renewForConnectionCheck())
        assertEquals(0, auth.refreshCalls)
    }

    @Test
    fun aConnectionCheckRenewsFiveSecondsAfterAFailedRenewal() = runTest {
        val auth = TestAuthenticator(engine = tokenEndpoint(HttpStatusCode.OK, offline = true)).apply { stored = tokens((-1).minutes) }
        val repo = session(auth)
        assertEquals(1, auth.refreshCalls)

        auth.engine = tokenEndpoint(HttpStatusCode.OK)
        clock.advance(5.seconds)

        assertEquals(RenewalOutcome.Renewed, repo.renewForConnectionCheck())
        assertEquals(2, auth.refreshCalls)
        assertEquals("new-access", repo.validAccessToken())
        assertIs<SessionState.Authenticated>(repo.state.value)
    }

    @Test
    fun aConnectionCheckAgainstAnUnreachableServerKeepsTheSessionAndTheBrakeOfOrdinaryRequests() = runTest {
        val auth = TestAuthenticator(engine = tokenEndpoint(HttpStatusCode.OK, offline = true)).apply { stored = tokens((-1).minutes) }
        val repo = session(auth)
        clock.advance(5.seconds)

        assertEquals(RenewalOutcome.Unreachable, repo.renewForConnectionCheck())
        assertEquals(2, auth.refreshCalls)
        assertIs<SessionState.Authenticated>(repo.state.value)

        clock.advance(29.seconds)
        assertNull(repo.validAccessToken())
        assertEquals(2, auth.refreshCalls)

        clock.advance(2.seconds)
        repo.validAccessToken()
        assertEquals(3, auth.refreshCalls)
    }

    @Test
    fun aConnectionCheckWhoseRenewalIsRefusedSignsOut() = runTest {
        val auth = TestAuthenticator(engine = tokenEndpoint(HttpStatusCode.OK, offline = true)).apply { stored = tokens((-1).minutes) }
        val repo = session(auth)

        auth.engine = tokenEndpoint(HttpStatusCode.BadRequest)

        assertEquals(RenewalOutcome.Refused, repo.renewForConnectionCheck())
        assertEquals(SessionState.Unauthenticated, repo.state.value)
        assertEquals(1, auth.logoutCalls)
        assertNull(auth.stored)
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
        listOf<suspend (SessionRepository) -> Result<Unit>>({ it.login(AuthOrigin.Welcome) }, { it.register(AuthOrigin.Welcome) }).forEach { signIn ->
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

            assertEquals(failure, repo.login(AuthOrigin.Welcome).exceptionOrNull())

            assertEquals(true, choice.remembered.value)
            assertEquals(SessionState.Unauthenticated, repo.state.value)
        }
    }

    @Test
    fun noGuestChoiceIsLeftAfterASignOutThatFollowsASignIn() = runTest {
        val choice = FakeGuestChoiceStore(initial = true)
        val repo = session(signedOut().apply { login = { tokens(5.minutes) } }, choice = choice)

        repo.login(AuthOrigin.Welcome)
        repo.logout()

        assertEquals(SessionState.Unauthenticated, repo.state.value)
        assertEquals(false, choice.remembered.value)
    }

    @Test
    fun noGuestChoiceIsLeftAfterARenewalRefusedAtLaunchThatFollowsASignIn() = runTest {
        val choice = FakeGuestChoiceStore(initial = true)
        val auth = signedOut().apply { login = { tokens((-1).minutes) } }
        session(auth, choice = choice).login(AuthOrigin.Welcome)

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
        assertTrue(repo.login(AuthOrigin.Welcome).isSuccess)

        assertIs<SessionState.Authenticated>(repo.state.value)
    }

    @Test
    fun aSignInAndASignUpReportTheEntryOfTheAccountWithItsOrigin() = runTest {
        val analytics = RecordingAnalytics()
        val events = SessionEvents(analytics)
        val auth = signedOut().apply {
            login = { tokens(5.minutes) }
            register = { tokens(5.minutes) }
        }
        val repo = session(auth, events = events)

        repo.login(AuthOrigin.Profile)
        assertEquals(SessionEvents.Entry(AnalyticsEvent.LoggedIn(AuthOrigin.Profile), "user-123"), events.entry.value)

        repo.register(AuthOrigin.Settings)
        assertEquals(SessionEvents.Entry(AnalyticsEvent.SignedUp(AuthOrigin.Settings), "user-123"), events.entry.value)

        // An entry waits for the consent: the session itself sends nothing.
        assertTrue(analytics.calls.isEmpty())
    }

    @Test
    fun continuingAsGuestReportsTheEntryOfAGuest() = runTest {
        val events = SessionEvents(RecordingAnalytics())
        val repo = session(signedOut(), events = events)

        repo.continueAsGuest()

        assertEquals(SessionEvents.Entry(AnalyticsEvent.GuestEntered, subject = null), events.entry.value)
    }

    @Test
    fun aCancelledOrFailedAuthenticationReportsNothing() = runTest {
        listOf(AuthException.Cancelled(), AuthException.Failed("server error")).forEach { failure ->
            val analytics = RecordingAnalytics()
            val events = SessionEvents(analytics)
            val repo = session(signedOut().apply { login = { throw failure }; register = { throw failure } }, events = events)

            repo.login(AuthOrigin.Welcome)
            repo.register(AuthOrigin.Welcome)

            assertNull(events.entry.value)
            assertTrue(analytics.calls.isEmpty())
        }
    }

    @Test
    fun aRestoredSessionReportsNothing() = runTest {
        val analytics = RecordingAnalytics()
        val events = SessionEvents(analytics)

        val repo = session(TestAuthenticator().apply { stored = tokens(5.minutes) }, events = events)

        assertIs<SessionState.Authenticated>(repo.state.value)
        assertNull(events.entry.value)
        assertTrue(analytics.calls.isEmpty())
    }

    @Test
    fun aSignOutReportsItWhileTheSessionIsStillOpenAndAfterTheLastStep() = runTest {
        val analytics = RecordingAnalytics()
        val events = SessionEvents(analytics)
        val auth = TestAuthenticator().apply { stored = tokens(5.minutes) }
        val order = mutableListOf<String>()
        lateinit var repo: SessionRepository
        repo = session(auth, events = events, beforeSignOut = { order += "before sign-out, ${repo.state.value::class.simpleName}" })
        events.entered(AnalyticsEvent.LoggedIn(AuthOrigin.Welcome), "user-123")

        repo.logout()

        assertEquals(listOf("before sign-out, Authenticated"), order)
        assertEquals(listOf<AnalyticsCall>(AnalyticsCall.Capture(AnalyticsEvent.LoggedOut)), analytics.calls)
        // The entry that still waited belongs to a session that is over.
        assertNull(events.entry.value)
        assertEquals(SessionState.Unauthenticated, repo.state.value)
    }

    @Test
    fun aFailingStepBeforeTheSignOutDoesNotKeepTheUserSignedIn() = runTest {
        val auth = TestAuthenticator().apply { stored = tokens(5.minutes) }
        val repo = session(auth, beforeSignOut = { error("the consent could not be sent") })

        repo.logout()

        assertEquals(SessionState.Unauthenticated, repo.state.value)
        assertEquals(1, auth.logoutCalls)
    }

    @Test
    fun aSessionRefusedByTheServerReportsNoSignOut() = runTest {
        val analytics = RecordingAnalytics()
        val auth = TestAuthenticator(engine = tokenEndpoint(HttpStatusCode.BadRequest)).apply { stored = tokens((-1).minutes) }

        val repo = session(auth, events = SessionEvents(analytics))

        assertEquals(SessionState.Unauthenticated, repo.state.value)
        assertTrue(analytics.calls.isEmpty())
    }

    private fun signedIn(engine: MockEngine = tokenEndpoint(HttpStatusCode.OK)) =
        TestAuthenticator(engine = engine).apply { stored = tokens(5.minutes) }

    private fun returned(
        status: AccountActionStatus,
        subject: String = "user-123",
        username: String = "jane",
    ) = AccountActionResult(
        tokens = TokenSet("action-access", "action-refresh", testIdToken(subject, username), clock.now + 5.minutes),
        status = status,
    )

    /** The fake wipe erases the tokens, as the real one does. */
    private fun wipeOf(auth: TestAuthenticator) = FakeDeviceWipe(onWipe = { auth.stored = null })

    @Test
    fun aRenameReplacesTheTokensAndPublishesTheNewUsername() = runTest {
        val auth = signedIn().apply { accountAction = { returned(AccountActionStatus.Success, username = "flora") } }
        val repo = session(auth)
        assertEquals("jane", repo.profile.first { it != null }?.preferredUsername)

        assertEquals(AccountActionOutcome.SignedIn, repo.accountAction(AccountAction.UpdateProfile))

        assertEquals(listOf(AccountAction.UpdateProfile), auth.accountActions)
        assertEquals("action-access", auth.stored?.accessToken)
        assertEquals("flora", repo.profile.first { it?.preferredUsername == "flora" }?.preferredUsername)
        assertEquals("action-access", repo.validAccessToken())
    }

    @Test
    fun anActionCancelledOnThePageKeepsTheUserSignedInWithTheTokensOfTheCode() = runTest {
        val auth = signedIn().apply { accountAction = { returned(AccountActionStatus.Cancelled) } }
        val repo = session(auth)

        assertEquals(AccountActionOutcome.SignedIn, repo.accountAction(AccountAction.UpdatePassword))

        val state = assertIs<SessionState.Authenticated>(repo.state.value)
        assertEquals("action-access", state.tokens.accessToken)
        assertEquals("jane", UserProfile.fromIdToken(state.tokens.idToken)?.preferredUsername)
        assertEquals(0, auth.refreshCalls)
    }

    @Test
    fun aClosedBrowserOrAFailureChangesNothingForAProfileOrPasswordAction() = runTest {
        listOf(AuthException.Cancelled(), AuthException.Failed("no network")).forEach { failure ->
            val auth = signedIn().apply { accountAction = { throw failure } }
            val wipe = wipeOf(auth)
            val repo = session(auth, wipe = wipe)
            val before = repo.state.value

            assertEquals(AccountActionOutcome.SignedIn, repo.accountAction(AccountAction.UpdateProfile))

            assertEquals(before, repo.state.value)
            assertEquals(0, auth.refreshCalls)
            assertEquals(0, wipe.wipes)
        }
    }

    @Test
    fun theSessionOfAnotherAccountIsDroppedAndTheCurrentOneStays() = runTest {
        val auth = signedIn().apply { accountAction = { returned(AccountActionStatus.Success, subject = "user-B", username = "bob") } }
        val repo = session(auth)

        assertEquals(AccountActionOutcome.SignedIn, repo.accountAction(AccountAction.UpdateProfile))

        assertEquals("old-access", auth.stored?.accessToken)
        assertEquals("old-access", repo.validAccessToken())
        assertEquals("user-123", repo.profile.first { it != null }?.subject)
    }

    @Test
    fun aConfirmedDeletionErasesTheDeviceAndEndsTheSessionWithoutServerLogout() = runTest {
        val auth = signedIn(tokenEndpoint(HttpStatusCode.BadRequest)).apply { accountAction = { throw AuthException.Cancelled() } }
        val deletion = FakeAccountDeletionStore()
        val wipe = wipeOf(auth)
        val dao = FakeCacheMaintenanceDao()
        var flagWhenTheBrowserOpened: Boolean? = null
        val browser = auth.accountAction
        auth.accountAction = { flagWhenTheBrowserOpened = deletion.started; browser(it) }
        val repo = session(auth, dao, deletion = deletion, wipe = wipe)

        assertEquals(AccountActionOutcome.AccountDeleted, repo.accountAction(AccountAction.DeleteAccount))

        assertEquals(true, flagWhenTheBrowserOpened)
        // The access token was still fresh: the refresh was forced.
        assertEquals(1, auth.refreshCalls)
        assertEquals(1, wipe.wipes)
        assertEquals(0, auth.logoutCalls)
        assertEquals(SessionState.Unauthenticated, repo.state.value)
        assertNull(repo.validAccessToken())
    }

    @Test
    fun aDeletionRefusedWith401IsADeletionToo() = runTest {
        val auth = signedIn(tokenEndpoint(HttpStatusCode.Unauthorized)).apply { accountAction = { throw AuthException.Cancelled() } }
        val wipe = wipeOf(auth)
        val repo = session(auth, wipe = wipe)

        assertEquals(AccountActionOutcome.AccountDeleted, repo.accountAction(AccountAction.DeleteAccount))
        assertEquals(1, wipe.wipes)
    }

    @Test
    fun aDeletionAbandonedByClosingTheBrowserKeepsEverythingAndClearsTheFlag() = runTest {
        val auth = signedIn().apply { accountAction = { throw AuthException.Cancelled() } }
        val deletion = FakeAccountDeletionStore()
        val wipe = wipeOf(auth)
        val repo = session(auth, deletion = deletion, wipe = wipe)

        assertEquals(AccountActionOutcome.SignedIn, repo.accountAction(AccountAction.DeleteAccount))

        assertEquals(1, auth.refreshCalls)
        assertEquals(false, deletion.started)
        assertEquals(0, wipe.wipes)
        val state = assertIs<SessionState.Authenticated>(repo.state.value)
        assertEquals("new-access", state.tokens.accessToken)
    }

    @Test
    fun aDeletionCancelledOnThePageKeepsEverythingAndClearsTheFlag() = runTest {
        val auth = signedIn().apply { accountAction = { returned(AccountActionStatus.Cancelled) } }
        val deletion = FakeAccountDeletionStore()
        val wipe = wipeOf(auth)
        val repo = session(auth, deletion = deletion, wipe = wipe)

        assertEquals(AccountActionOutcome.SignedIn, repo.accountAction(AccountAction.DeleteAccount))

        assertEquals(false, deletion.started)
        assertEquals(0, auth.refreshCalls)
        assertEquals(0, wipe.wipes)
        assertIs<SessionState.Authenticated>(repo.state.value)
    }

    @Test
    fun aDeletionThatTheServerCannotRunIsReportedAndKeepsTheSession() = runTest {
        val auth = signedIn().apply { accountAction = { returned(AccountActionStatus.Error) } }
        val deletion = FakeAccountDeletionStore()
        val wipe = wipeOf(auth)
        val repo = session(auth, deletion = deletion, wipe = wipe)

        assertEquals(AccountActionOutcome.DeletionUnavailable, repo.accountAction(AccountAction.DeleteAccount))

        assertEquals(false, deletion.started)
        assertEquals(0, wipe.wipes)
        assertIs<SessionState.Authenticated>(repo.state.value)
    }

    @Test
    fun aDeletionWithTheServerUnreachableKeepsTheSessionThenErasesTheDeviceOnALaterRefusal() = runTest {
        val auth = signedIn(tokenEndpoint(HttpStatusCode.OK, offline = true)).apply { accountAction = { throw AuthException.Cancelled() } }
        val deletion = FakeAccountDeletionStore()
        val wipe = wipeOf(auth)
        val dao = FakeCacheMaintenanceDao()
        val repo = session(auth, dao, deletion = deletion, wipe = wipe)

        assertEquals(AccountActionOutcome.SignedIn, repo.accountAction(AccountAction.DeleteAccount))
        assertIs<SessionState.Authenticated>(repo.state.value)
        assertEquals(true, deletion.started)
        assertEquals(0, wipe.wipes)

        // Back online after the access token expired: the ordinary refresh is refused.
        auth.engine = tokenEndpoint(HttpStatusCode.BadRequest)
        clock.advance(10.minutes)

        assertNull(repo.validAccessToken())
        assertEquals(1, wipe.wipes)
        assertEquals(0, auth.logoutCalls)
        assertEquals(SessionState.Unauthenticated, repo.state.value)
    }

    @Test
    fun aDeletionStartedBeforeTheProcessWasKilledErasesTheDeviceAtTheNextLaunch() = runTest {
        val auth = TestAuthenticator(engine = tokenEndpoint(HttpStatusCode.BadRequest)).apply { stored = tokens((-1).minutes) }
        val wipe = wipeOf(auth)

        val relaunched = session(auth, deletion = FakeAccountDeletionStore(started = true), wipe = wipe)

        assertEquals(SessionState.Unauthenticated, relaunched.state.value)
        assertEquals(1, wipe.wipes)
        assertEquals(0, auth.logoutCalls)
    }

    @Test
    fun aDeletionAbandonedOfflineThenRenewedLeavesALaterRefusalAnOrdinaryOne() = runTest {
        val auth = signedIn(tokenEndpoint(HttpStatusCode.OK, offline = true)).apply { accountAction = { throw AuthException.Cancelled() } }
        val deletion = FakeAccountDeletionStore()
        val wipe = wipeOf(auth)
        val dao = FakeCacheMaintenanceDao()
        val repo = session(auth, dao, deletion = deletion, wipe = wipe)
        repo.accountAction(AccountAction.DeleteAccount)
        assertEquals(true, deletion.started)

        auth.engine = tokenEndpoint(HttpStatusCode.OK)
        clock.advance(10.minutes)
        assertEquals("new-access", repo.validAccessToken())
        assertEquals(false, deletion.started)

        // Weeks later the session is revoked: the cache stays, as for any refused session.
        auth.engine = tokenEndpoint(HttpStatusCode.BadRequest)
        clock.advance(10.minutes)
        assertNull(repo.validAccessToken())

        assertEquals(0, wipe.wipes)
        assertEquals(0, dao.clears)
        assertEquals(1, auth.logoutCalls)
        assertEquals(SessionState.Unauthenticated, repo.state.value)
    }

    @Test
    fun aPlainRefusedSessionKeepsTheCacheAndErasesNothing() = runTest {
        val auth = TestAuthenticator(engine = tokenEndpoint(HttpStatusCode.BadRequest)).apply { stored = tokens((-1).minutes) }
        val wipe = wipeOf(auth)
        val dao = FakeCacheMaintenanceDao()

        val repo = session(auth, dao, wipe = wipe)

        assertEquals(SessionState.Unauthenticated, repo.state.value)
        assertEquals(0, wipe.wipes)
        assertEquals(0, dao.clears)
        assertEquals(1, auth.logoutCalls)
    }

    @Test
    fun aDeletionStillErasesTheDeviceWhenTheFlagCannotBeWritten() = runTest {
        val auth = signedIn(tokenEndpoint(HttpStatusCode.BadRequest)).apply { accountAction = { throw AuthException.Cancelled() } }
        val wipe = wipeOf(auth)
        val repo = session(auth, deletion = FakeAccountDeletionStore().apply { failing = true }, wipe = wipe)

        assertEquals(AccountActionOutcome.AccountDeleted, repo.accountAction(AccountAction.DeleteAccount))
        assertEquals(1, wipe.wipes)
    }

    @Test
    fun aSignOutAndASignInClearADeletionThatWasNeverChecked() = runTest {
        val auth = signedIn().apply { login = { tokens(5.minutes) } }
        val deletion = FakeAccountDeletionStore(started = true)
        val repo = session(auth, deletion = deletion)

        repo.logout()
        assertEquals(false, deletion.started)

        deletion.started = true
        repo.login(AuthOrigin.Welcome)
        assertEquals(false, deletion.started)
    }

    @Test
    fun anOrdinaryRefreshDoesNotWriteTheFlag() = runTest {
        val auth = TestAuthenticator(engine = tokenEndpoint(HttpStatusCode.OK)).apply { stored = tokens((-1).minutes) }
        val deletion = FakeAccountDeletionStore()

        session(auth, deletion = deletion)

        assertEquals(1, auth.refreshCalls)
        assertEquals(0, deletion.writes)
    }

    @Test
    fun anAccountActionWithoutSessionOpensNothing() = runTest {
        val auth = signedOut()
        val repo = session(auth)

        assertEquals(AccountActionOutcome.SignedIn, repo.accountAction(AccountAction.DeleteAccount))
        assertEquals(emptyList(), auth.accountActions)
    }
}
