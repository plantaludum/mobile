package org.plantaludum.mobileapp.features.onboarding

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.plantaludum.mobileapp.core.auth.model.AuthException
import org.plantaludum.mobileapp.core.auth.model.TokenSet
import org.plantaludum.mobileapp.core.auth.service.FakeGuestChoiceStore
import org.plantaludum.mobileapp.core.auth.service.NoCacheMaintenance
import org.plantaludum.mobileapp.core.auth.service.SessionRepository
import org.plantaludum.mobileapp.core.auth.service.testSessionRepository
import org.plantaludum.mobileapp.core.auth.service.TestAuthenticator
import org.plantaludum.mobileapp.core.domain.DataError
import org.plantaludum.mobileapp.core.domain.Result
import org.plantaludum.mobileapp.features.onboarding.domain.WelcomePhoto
import org.plantaludum.mobileapp.features.onboarding.domain.WelcomePhotoRepository
import org.plantaludum.mobileapp.features.onboarding.presentation.welcome.WelcomeAction
import org.plantaludum.mobileapp.features.onboarding.presentation.welcome.WelcomeState
import org.plantaludum.mobileapp.features.onboarding.presentation.welcome.WelcomeViewModel
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

private class FixedWelcomePhotoRepository(
    private val answer: Result<List<WelcomePhoto>, DataError.Remote>,
) : WelcomePhotoRepository {
    override suspend fun getPhotos() = answer
}

@OptIn(ExperimentalCoroutinesApi::class)
class WelcomeViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    @BeforeTest
    fun setUp() = Dispatchers.setMain(dispatcher)

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private val choice = FakeGuestChoiceStore()
    private val auth = TestAuthenticator()

    private fun TestScope.viewModel(
        answer: Result<List<WelcomePhoto>, DataError.Remote> = Result.Success(emptyList()),
    ): WelcomeViewModel {
        val session = testSessionRepository(auth, backgroundScope, choice = choice)
        val viewModel = WelcomeViewModel(FixedWelcomePhotoRepository(answer), session)
        backgroundScope.launch { viewModel.state.collect {} }
        advanceUntilIdle()
        return viewModel
    }

    private fun TestScope.shownState(answer: Result<List<WelcomePhoto>, DataError.Remote>): WelcomeState =
        viewModel(answer).state.value

    @Test
    fun theKeptPhotosFillTheGrid() = runTest(dispatcher) {
        val photos = List(8) { welcomePhoto(it) }

        assertEquals(photos, shownState(Result.Success(photos)).backgroundPhotos)
    }

    @Test
    fun aFailureLeavesTheGridEmptyWithoutBlockingTheSignIn() = runTest(dispatcher) {
        val state = shownState(Result.Error(DataError.Remote.NO_INTERNET))

        assertEquals(WelcomeState(), state)
    }

    @Test
    fun theGuestChoiceIsRecordedBeforeTheNavigationIsRequested() = runTest(dispatcher) {
        val written = CompletableDeferred<Unit>()
        choice.rememberGate = written
        val viewModel = viewModel()

        viewModel.onAction(WelcomeAction.OnContinueWithoutAccountClick)
        advanceUntilIdle()
        assertFalse(viewModel.state.value.enterAsGuest)

        written.complete(Unit)
        advanceUntilIdle()
        assertTrue(choice.remembered.value)
        assertTrue(viewModel.state.value.enterAsGuest)
    }

    @Test
    fun aSecondTapOnContinueWithoutAccountIsIgnored() = runTest(dispatcher) {
        val viewModel = viewModel()

        viewModel.onAction(WelcomeAction.OnContinueWithoutAccountClick)
        viewModel.onAction(WelcomeAction.OnContinueWithoutAccountClick)
        advanceUntilIdle()

        assertEquals(1, choice.rememberCalls)
    }

    @Test
    fun aSecondSignInTapIsIgnoredWhileTheFirstOneIsInProgress() = runTest(dispatcher) {
        val browser = CompletableDeferred<TokenSet>()
        auth.login = { browser.await() }
        val viewModel = viewModel()

        viewModel.onAction(WelcomeAction.OnLoginClick)
        viewModel.onAction(WelcomeAction.OnSignUpClick)
        advanceUntilIdle()

        assertEquals(1, auth.loginCalls)
        assertTrue(viewModel.state.value.isAuthenticating)
        browser.completeExceptionally(AuthException.Cancelled())
    }

    @Test
    fun aFailedOrCancelledSignInShowsNothingAndAllowsANewAttempt() = runTest(dispatcher) {
        listOf(AuthException.Failed("server error"), AuthException.Cancelled()).forEach { failure ->
            auth.login = { throw failure }
            val viewModel = viewModel()

            viewModel.onAction(WelcomeAction.OnLoginClick)
            advanceUntilIdle()

            assertEquals(WelcomeState(), viewModel.state.value)
        }
        assertEquals(2, auth.loginCalls)
    }
}
