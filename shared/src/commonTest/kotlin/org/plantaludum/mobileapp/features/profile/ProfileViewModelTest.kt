package org.plantaludum.mobileapp.features.profile

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.plantaludum.mobileapp.core.auth.model.AuthException
import org.plantaludum.mobileapp.core.auth.model.TokenSet
import org.plantaludum.mobileapp.core.auth.model.UserProfile
import org.plantaludum.mobileapp.core.auth.service.FakeGuestChoiceStore
import org.plantaludum.mobileapp.core.auth.service.NoCacheMaintenance
import org.plantaludum.mobileapp.core.auth.service.ProfileSource
import org.plantaludum.mobileapp.core.auth.service.SessionRepository
import org.plantaludum.mobileapp.core.auth.service.testSessionRepository
import org.plantaludum.mobileapp.core.auth.service.TestAuthenticator
import org.plantaludum.mobileapp.core.auth.service.testIdToken
import org.plantaludum.mobileapp.core.domain.TimeProvider
import org.plantaludum.mobileapp.features.profile.domain.DayActivity.EMPTY
import org.plantaludum.mobileapp.features.profile.domain.DayActivity.LIGHT
import org.plantaludum.mobileapp.features.profile.domain.GuestFigures
import org.plantaludum.mobileapp.features.profile.presentation.ProfileAction
import org.plantaludum.mobileapp.features.profile.presentation.ProfileEvent
import org.plantaludum.mobileapp.features.profile.presentation.ProfileState
import org.plantaludum.mobileapp.features.profile.presentation.ProfileViewModel
import org.plantaludum.mobileapp.features.`quiz-play`.FakeQuizGameRepository
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Duration.Companion.minutes
import kotlin.time.ExperimentalTime

private class SwitchableProfile(initial: UserProfile? = null) : ProfileSource {
    val current = MutableStateFlow(initial)
    override val profile: StateFlow<UserProfile?> = current
}

private val alex = UserProfile("user-a", "Alex Martin", "alex", null, null, "Alex", "Martin")

@OptIn(ExperimentalCoroutinesApi::class, ExperimentalTime::class)
class ProfileViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    @BeforeTest
    fun setUp() = Dispatchers.setMain(dispatcher)

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private val profile = SwitchableProfile()
    private val auth = TestAuthenticator()
    private val games = FakeQuizGameRepository()
    private var now = localTime(WED)
    private val events = mutableListOf<ProfileEvent>()

    private val tokens = TokenSet("access", "refresh", testIdToken("user-a", "alex"), Clock.System.now() + 5.minutes)

    // The collector of the events is background work, which advanceUntilIdle alone leaves waiting.
    private fun TestScope.settle() {
        advanceUntilIdle()
        runCurrent()
    }

    private fun TestScope.viewModel(): ProfileViewModel {
        val session = testSessionRepository(auth, backgroundScope)
        val viewModel = ProfileViewModel(profile, session, games, TimeProvider { now }, utcPlusOne)
        backgroundScope.launch { viewModel.state.collect {} }
        backgroundScope.launch { viewModel.events.collect { events += it } }
        settle()
        return viewModel
    }

    private val ProfileViewModel.guest get() = assertIs<ProfileState.Guest>(state.value)

    @Test
    fun aGuestSeesTheFiguresOfTheGamesOfTheDevice() = runTest(dispatcher) {
        games.finished.value = listOf(finished(localTime(MON), "1", "2"), finished(localTime(TUE), "2", "3"))

        val figures = viewModel().guest.figures

        assertEquals(GuestFigures(2, 3, listOf(LIGHT, LIGHT, EMPTY, EMPTY, EMPTY, EMPTY, EMPTY)), figures)
    }

    @Test
    fun aGuestWhoNeverPlayedSeesZeros() = runTest(dispatcher) {
        assertEquals(GuestFigures(0, 0, List(7) { EMPTY }), viewModel().guest.figures)
    }

    @Test
    fun theFiguresFollowAGameThatJustEnded() = runTest(dispatcher) {
        val viewModel = viewModel()

        games.finished.value = listOf(finished(localTime(WED), "1", "2", "3", "4"))
        settle()

        assertEquals(1, viewModel.guest.figures?.finishedGames)
        assertEquals(4, viewModel.guest.figures?.speciesEncountered)
        assertEquals(1, viewModel.guest.figures?.activeDays)
    }

    @Test
    fun theWeekIsComputedAgainWhenTheScreenIsShownAgain() = runTest(dispatcher) {
        games.finished.value = listOf(finished(localTime(SUN)))
        val viewModel = viewModel()
        assertEquals(1, viewModel.guest.figures?.activeDays)

        now = localTime(SUN + 1, hour = 8)
        viewModel.onAction(ProfileAction.OnResume)
        settle()

        assertEquals(0, viewModel.guest.figures?.activeDays)
        assertEquals(1, viewModel.guest.figures?.finishedGames)
    }

    @Test
    fun aSignedInUserSeesTheirUsernameAndNoFigures() = runTest(dispatcher) {
        profile.current.value = alex
        games.finished.value = listOf(finished(localTime(MON), "1"))

        assertEquals(ProfileState.Account(username = "alex", initials = "AM"), viewModel().state.value)
    }

    @Test
    fun theGuestContentGivesWayToTheAccountOnceSignedIn() = runTest(dispatcher) {
        val viewModel = viewModel()
        assertIs<ProfileState.Guest>(viewModel.state.value)

        profile.current.value = alex
        settle()

        assertEquals(ProfileState.Account(username = "alex", initials = "AM"), viewModel.state.value)
    }

    @Test
    fun aSuccessfulSignInAndSignUpAreReported() = runTest(dispatcher) {
        auth.login = { tokens }
        auth.register = { tokens }
        val viewModel = viewModel()

        viewModel.onAction(ProfileAction.OnLogInClick)
        settle()
        viewModel.onAction(ProfileAction.OnCreateAccountClick)
        settle()

        assertEquals(listOf<ProfileEvent>(ProfileEvent.SignedIn, ProfileEvent.SignedIn), events)
    }

    @Test
    fun aSecondTapIsIgnoredWhileTheFirstAttemptIsInProgress() = runTest(dispatcher) {
        val browser = CompletableDeferred<TokenSet>()
        auth.register = { browser.await() }
        val viewModel = viewModel()

        viewModel.onAction(ProfileAction.OnCreateAccountClick)
        viewModel.onAction(ProfileAction.OnLogInClick)
        settle()

        assertEquals(0, auth.loginCalls)
        assertTrue(viewModel.guest.isAuthenticating)
        browser.completeExceptionally(AuthException.Cancelled())
    }

    @Test
    fun aCancelledOrFailedAttemptShowsNothingAndAllowsANewOne() = runTest(dispatcher) {
        val viewModel = viewModel()
        val before = viewModel.state.value

        listOf(AuthException.Cancelled(), AuthException.Failed("server error")).forEach { failure ->
            auth.login = { throw failure }
            viewModel.onAction(ProfileAction.OnLogInClick)
            settle()

            assertEquals(before, viewModel.state.value)
        }
        assertEquals(2, auth.loginCalls)
        assertEquals(emptyList(), events)
    }

    @Test
    fun signingOutEndsTheSessionOnceAndKeepsTheAccountOnScreen() = runTest(dispatcher) {
        profile.current.value = alex
        val viewModel = viewModel()

        viewModel.onAction(ProfileAction.OnSignOutClick)
        viewModel.onAction(ProfileAction.OnSignOutClick)
        settle()
        profile.current.value = null
        settle()

        assertEquals(1, auth.logoutCalls)
        assertEquals(ProfileState.Account(username = "alex", initials = "AM", isSigningOut = true), viewModel.state.value)
    }
}
