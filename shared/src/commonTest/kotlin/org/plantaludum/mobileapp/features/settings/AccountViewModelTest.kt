package org.plantaludum.mobileapp.features.settings

import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.plantaludum.mobileapp.core.auth.model.AccountActionResult
import org.plantaludum.mobileapp.core.auth.model.AccountActionStatus
import org.plantaludum.mobileapp.core.auth.model.AuthException
import org.plantaludum.mobileapp.core.auth.model.SessionState
import org.plantaludum.mobileapp.core.auth.model.TokenSet
import org.plantaludum.mobileapp.core.auth.service.FakeDeviceWipe
import org.plantaludum.mobileapp.core.auth.service.SessionRepository
import org.plantaludum.mobileapp.core.auth.service.TestAuthenticator
import org.plantaludum.mobileapp.core.auth.service.testIdToken
import org.plantaludum.mobileapp.core.auth.service.testSessionRepository
import org.plantaludum.mobileapp.core.auth.service.tokenEndpoint
import org.plantaludum.mobileapp.core.domain.DataError
import org.plantaludum.mobileapp.core.domain.Result
import org.plantaludum.mobileapp.features.profile.FakeAccountProfileRepository
import org.plantaludum.mobileapp.features.profile.accountProfile
import org.plantaludum.mobileapp.features.settings.presentation.account.AccountAction
import org.plantaludum.mobileapp.features.settings.presentation.account.AccountState
import org.plantaludum.mobileapp.features.settings.presentation.account.AccountViewModel
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.time.Clock
import kotlin.time.Duration.Companion.minutes
import kotlin.time.ExperimentalTime
import org.plantaludum.mobileapp.core.auth.model.AccountAction as ServerAction

@OptIn(ExperimentalCoroutinesApi::class, ExperimentalTime::class)
class AccountViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    @BeforeTest
    fun setUp() = Dispatchers.setMain(dispatcher)

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private fun tokens(username: String = "alex", emailVerified: Boolean? = true, subject: String = "user-a") = TokenSet(
        accessToken = "access-$username",
        refreshToken = "refresh",
        idToken = testIdToken(subject, username, email = "$username@example.org", emailVerified = emailVerified),
        expiresAt = Clock.System.now() + 5.minutes,
    )

    private val auth = TestAuthenticator(stored = tokens())
    private val wipe = FakeDeviceWipe(onWipe = { auth.stored = null })
    private lateinit var session: SessionRepository
    private val accountProfiles = FakeAccountProfileRepository()

    private val alex = AccountState(username = "alex", email = "alex@example.org", isEmailVerified = true)

    private fun TestScope.settle() {
        advanceUntilIdle()
        runCurrent()
    }

    private fun TestScope.viewModel(): AccountViewModel {
        session = testSessionRepository(auth, backgroundScope, wipe = wipe)
        settle()
        val viewModel = AccountViewModel(session, session, accountProfiles)
        backgroundScope.launch { viewModel.state.collect {} }
        settle()
        return viewModel
    }

    private fun returned(status: AccountActionStatus, tokens: TokenSet = tokens()) = AccountActionResult(tokens, status)

    @Test
    fun theScreenShowsTheUsernameAndTheEmailWithItsVerificationState() = runTest(dispatcher) {
        assertEquals(alex, viewModel().state.value)
    }

    @Test
    fun theMemberSinceDateIsTheOneKeptAndTheAccountIsAskedOnceWhenTheScreenOpens() = runTest(dispatcher) {
        val kept = accountProfile()
        accountProfiles.kept.value = kept

        val viewModel = viewModel()

        assertEquals(alex.copy(memberSince = kept.memberSince!!.toEpochMilliseconds()), viewModel.state.value)
        assertEquals(1, accountProfiles.refreshCalls)
    }

    @Test
    fun theDateReceivedWhileTheScreenIsShownAppears() = runTest(dispatcher) {
        val viewModel = viewModel()
        assertEquals(alex, viewModel.state.value)

        val received = accountProfile()
        accountProfiles.kept.value = received
        settle()

        assertEquals(received.memberSince!!.toEpochMilliseconds(), viewModel.state.value.memberSince)
    }

    @Test
    fun withoutNetworkTheDateKeptIsShownAndWithoutADateNothingIs() = runTest(dispatcher) {
        accountProfiles.onRefresh = { Result.Error(DataError.Remote.NO_INTERNET) }

        // No date was ever received: the account is shown as before, with no error.
        assertEquals(alex, viewModel().state.value)

        val kept = accountProfile()
        accountProfiles.kept.value = kept
        assertEquals(alex.copy(memberSince = kept.memberSince!!.toEpochMilliseconds()), viewModel().state.value)
    }

    @Test
    fun anAccountWithoutAKnownDateShowsNoEntry() = runTest(dispatcher) {
        accountProfiles.kept.value = accountProfile(memberSince = null)

        assertEquals(alex, viewModel().state.value)
    }

    @Test
    fun anEmailThatIsNotVerifiedIsShownAsSuch() = runTest(dispatcher) {
        auth.stored = tokens(emailVerified = false)

        assertEquals(alex.copy(isEmailVerified = false), viewModel().state.value)
    }

    @Test
    fun eachEntryOpensItsPageOfTheServer() = runTest(dispatcher) {
        auth.accountAction = { returned(AccountActionStatus.Cancelled) }
        val viewModel = viewModel()

        listOf(AccountAction.OnEditInformationClick, AccountAction.OnChangePasswordClick, AccountAction.OnDeleteAccountClick).forEach {
            viewModel.onAction(it)
            settle()
        }

        assertEquals(listOf(ServerAction.UpdateProfile, ServerAction.UpdatePassword, ServerAction.DeleteAccount), auth.accountActions)
        assertEquals(alex, viewModel.state.value)
    }

    @Test
    fun aNewUsernameIsShownAsSoonAsTheBrowserReturns() = runTest(dispatcher) {
        auth.accountAction = { returned(AccountActionStatus.Success, tokens(username = "flora")) }
        val viewModel = viewModel()

        viewModel.onAction(AccountAction.OnEditInformationClick)
        settle()

        assertEquals(AccountState(username = "flora", email = "flora@example.org", isEmailVerified = true), viewModel.state.value)
    }

    @Test
    fun aSecondActionIsIgnoredWhileTheFirstPageIsOpen() = runTest(dispatcher) {
        val browser = CompletableDeferred<AccountActionResult>()
        auth.accountAction = { browser.await() }
        val viewModel = viewModel()

        viewModel.onAction(AccountAction.OnEditInformationClick)
        viewModel.onAction(AccountAction.OnChangePasswordClick)
        viewModel.onAction(AccountAction.OnDeleteAccountClick)
        settle()

        assertEquals(listOf(ServerAction.UpdateProfile), auth.accountActions)
        assertEquals(alex.copy(isActionInProgress = true), viewModel.state.value)

        browser.complete(returned(AccountActionStatus.Success))
        settle()
        assertEquals(alex, viewModel.state.value)
    }

    @Test
    fun aCancelledOrClosedActionChangesNothingAndAllowsANewOne() = runTest(dispatcher) {
        val viewModel = viewModel()

        auth.accountAction = { returned(AccountActionStatus.Cancelled) }
        viewModel.onAction(AccountAction.OnChangePasswordClick)
        settle()
        assertEquals(alex, viewModel.state.value)

        listOf(AuthException.Cancelled(), AuthException.Failed("no network")).forEach { failure ->
            auth.accountAction = { throw failure }
            viewModel.onAction(AccountAction.OnEditInformationClick)
            settle()
            assertEquals(alex, viewModel.state.value)
        }

        assertEquals(3, auth.accountActions.size)
        assertIs<SessionState.Authenticated>(session.state.value)
    }

    @Test
    fun aDeletionThatTheServerRefusesIsSaidOnceAndKeepsTheUserSignedIn() = runTest(dispatcher) {
        auth.accountAction = { returned(AccountActionStatus.Error) }
        val viewModel = viewModel()

        viewModel.onAction(AccountAction.OnDeleteAccountClick)
        settle()
        assertEquals(alex.copy(isDeletionUnavailable = true), viewModel.state.value)
        assertIs<SessionState.Authenticated>(session.state.value)

        viewModel.onAction(AccountAction.OnDeletionMessageShown)
        settle()
        assertEquals(alex, viewModel.state.value)
        assertEquals(0, wipe.wipes)
    }

    @Test
    fun onlyADeletionCanBeReportedAsRefused() = runTest(dispatcher) {
        auth.accountAction = { returned(AccountActionStatus.Error) }
        val viewModel = viewModel()

        viewModel.onAction(AccountAction.OnEditInformationClick)
        settle()

        assertEquals(alex, viewModel.state.value)
    }

    @Test
    fun aConfirmedDeletionEndsTheSessionAndKeepsTheAccountOnScreenUntilTheAppLeaves() = runTest(dispatcher) {
        // The server never returns after a deletion: the browser is closed, then the session is refused.
        auth.accountAction = { throw AuthException.Cancelled() }
        auth.engine = tokenEndpoint(HttpStatusCode.BadRequest)
        val viewModel = viewModel()

        viewModel.onAction(AccountAction.OnDeleteAccountClick)
        settle()
        // The token endpoint answers outside the test dispatcher.
        session.state.first { it == SessionState.Unauthenticated }
        settle()

        assertEquals(1, wipe.wipes)
        assertEquals(0, auth.logoutCalls)
        assertEquals(alex, viewModel.state.value)
    }

    @Test
    fun signOutAsksFirstAndCancelOrDismissChangesNothing() = runTest(dispatcher) {
        val viewModel = viewModel()

        viewModel.onAction(AccountAction.OnSignOutClick)
        settle()
        assertEquals(alex.copy(isSignOutDialogOpen = true), viewModel.state.value)

        // "Cancel", going back and a tap outside the dialog all send the same action.
        viewModel.onAction(AccountAction.OnSignOutDismiss)
        settle()

        assertEquals(alex, viewModel.state.value)
        assertEquals(0, auth.logoutCalls)
        assertIs<SessionState.Authenticated>(session.state.value)
    }

    @Test
    fun aConfirmedSignOutRunsOnceAndKeepsTheAccountOnScreen() = runTest(dispatcher) {
        val viewModel = viewModel()
        viewModel.onAction(AccountAction.OnSignOutClick)

        viewModel.onAction(AccountAction.OnSignOutConfirm)
        viewModel.onAction(AccountAction.OnSignOutConfirm)
        settle()

        assertEquals(1, auth.logoutCalls)
        assertEquals(SessionState.Unauthenticated, session.state.value)
        assertEquals(alex.copy(isSigningOut = true), viewModel.state.value)
        assertEquals(0, wipe.wipes)
    }
}
