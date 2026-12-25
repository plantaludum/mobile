package org.plantaludum.mobileapp.app.shell.drawer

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
import org.plantaludum.mobileapp.core.auth.service.ProfileSource
import org.plantaludum.mobileapp.core.auth.service.TestAuthenticator
import org.plantaludum.mobileapp.core.auth.service.testIdToken
import org.plantaludum.mobileapp.core.auth.service.testSessionRepository
import org.plantaludum.mobileapp.core.data.FakeAccountAvatarSource
import org.plantaludum.mobileapp.features.`quiz-play`.FakeQuizGameRepository
import org.plantaludum.mobileapp.features.`quiz-play`.domain.GameLevel
import org.plantaludum.mobileapp.features.`quiz-play`.domain.GameSettings
import org.plantaludum.mobileapp.features.`quiz-play`.domain.PlantPhoto
import org.plantaludum.mobileapp.features.`quiz-play`.domain.RecentQuiz
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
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
class NavigationDrawerViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    @BeforeTest
    fun setUp() = Dispatchers.setMain(dispatcher)

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private val profile = SwitchableProfile()
    private val auth = TestAuthenticator()
    private val games = FakeQuizGameRepository()
    private val avatars = FakeAccountAvatarSource()
    private val events = mutableListOf<NavigationDrawerEvent>()

    private val tokens = TokenSet("access", "refresh", testIdToken("user-a", "alex"), Clock.System.now() + 5.minutes)

    // The collector of the events is background work, which advanceUntilIdle alone leaves waiting.
    private fun TestScope.settle() {
        advanceUntilIdle()
        runCurrent()
    }

    private fun TestScope.viewModel(): NavigationDrawerViewModel {
        val viewModel = NavigationDrawerViewModel(profile, games, testSessionRepository(auth, backgroundScope), avatars)
        backgroundScope.launch { viewModel.events.collect { events += it } }
        settle()
        return viewModel
    }

    private fun recent(quizId: String) = RecentQuiz(
        gameId = "game-$quizId",
        quizId = quizId,
        quizName = "Quiz $quizId",
        endedAt = 1_000,
        settings = GameSettings.Level(GameLevel.DISCOVERY),
        rightCount = 13,
        questionCount = 16,
        photo = PlantPhoto(1, "https://example.org/$quizId.jpg", "Alex", "CC_BY"),
    )

    @Test
    fun anAccountIsShownWithItsProfile() = runTest(dispatcher) {
        profile.current.value = alex

        assertEquals(alex, viewModel().state.value.profile)
    }

    @Test
    fun aGuestHasNoProfile() = runTest(dispatcher) {
        assertNull(viewModel().state.value.profile)
    }

    @Test
    fun theDrawerFollowsTheSession() = runTest(dispatcher) {
        val viewModel = viewModel()

        profile.current.value = alex
        settle()

        assertEquals(alex, viewModel.state.value.profile)
    }

    @Test
    fun theAvatarFollowsTheAddressKeptForTheAccount() = runTest(dispatcher) {
        profile.current.value = alex
        val viewModel = viewModel()
        assertNull(viewModel.state.value.avatarUrl)

        avatars.url.value = "https://api.example.org/api/v1/user-profiles/user-a/avatar?v=1"
        settle()
        assertEquals("https://api.example.org/api/v1/user-profiles/user-a/avatar?v=1", viewModel.state.value.avatarUrl)

        avatars.url.value = null
        settle()
        assertNull(viewModel.state.value.avatarUrl)
    }

    @Test
    fun aGuestHasNoAvatarEvenWhileAnAddressIsStillGiven() = runTest(dispatcher) {
        avatars.url.value = "https://api.example.org/api/v1/user-profiles/user-a/avatar?v=1"

        assertNull(viewModel().state.value.avatarUrl)
    }

    @Test
    fun fiveRecentQuizzesAreReducedToTheThreeLatestInOrder() = runTest(dispatcher) {
        games.recent.value = listOf("e", "d", "c", "b", "a").map(::recent)

        val quizzes = viewModel().state.value.recentQuizzes

        assertEquals(listOf(DrawerQuiz("e", "Quiz e"), DrawerQuiz("d", "Quiz d"), DrawerQuiz("c", "Quiz c")), quizzes)
    }

    @Test
    fun aUserWithoutAFinishedGameHasNoRecentQuiz() = runTest(dispatcher) {
        assertEquals(emptyList(), viewModel().state.value.recentQuizzes)
    }

    @Test
    fun theListFollowsAGameThatJustEnded() = runTest(dispatcher) {
        games.recent.value = listOf(recent("a"))
        val viewModel = viewModel()

        games.recent.value = listOf(recent("b"), recent("a"))
        settle()

        assertEquals(listOf("b", "a"), viewModel.state.value.recentQuizzes.map { it.quizId })
    }

    @Test
    fun aSuccessfulLoginIsReportedOnce() = runTest(dispatcher) {
        auth.login = { tokens }
        val viewModel = viewModel()

        viewModel.onAction(NavigationDrawerAction.OnLogInClick)
        settle()

        assertEquals(listOf<NavigationDrawerEvent>(NavigationDrawerEvent.SignedIn), events)
        assertFalse(viewModel.state.value.isLoggingIn)
    }

    @Test
    fun aCancelledOrFailedLoginReportsNothingAndAllowsANewOne() = runTest(dispatcher) {
        val viewModel = viewModel()
        val before = viewModel.state.value

        listOf(AuthException.Cancelled(), AuthException.Failed("server error")).forEach { failure ->
            auth.login = { throw failure }
            viewModel.onAction(NavigationDrawerAction.OnLogInClick)
            settle()

            assertEquals(before, viewModel.state.value)
        }
        assertEquals(2, auth.loginCalls)
        assertEquals(emptyList(), events)
    }

    @Test
    fun twoTapsOnLogInStartOneLogin() = runTest(dispatcher) {
        val browser = CompletableDeferred<TokenSet>()
        auth.login = { browser.await() }
        val viewModel = viewModel()

        viewModel.onAction(NavigationDrawerAction.OnLogInClick)
        viewModel.onAction(NavigationDrawerAction.OnLogInClick)
        settle()

        assertEquals(1, auth.loginCalls)
        assertTrue(viewModel.state.value.isLoggingIn)
        browser.completeExceptionally(AuthException.Cancelled())
    }

    @Test
    fun navigationActionsChangeNothing() = runTest(dispatcher) {
        val viewModel = viewModel()
        val before = viewModel.state.value

        viewModel.onAction(NavigationDrawerAction.OnHeaderClick)
        viewModel.onAction(NavigationDrawerAction.OnRecentQuizClick("a"))
        viewModel.onAction(NavigationDrawerAction.OnFeedbackClick)
        viewModel.onAction(NavigationDrawerAction.OnSettingsClick)
        settle()

        assertEquals(before, viewModel.state.value)
        assertEquals(emptyList(), events)
    }
}
