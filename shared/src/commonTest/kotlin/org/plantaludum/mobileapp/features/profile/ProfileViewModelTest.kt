package org.plantaludum.mobileapp.features.profile

import org.plantaludum.mobileapp.core.network.FakeConnectionRestored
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
import kotlinx.datetime.LocalDate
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
import org.plantaludum.mobileapp.core.domain.FixedCalendar
import org.plantaludum.mobileapp.core.domain.DataError
import org.plantaludum.mobileapp.core.domain.EmptyResult
import org.plantaludum.mobileapp.core.domain.Result
import org.plantaludum.mobileapp.features.`my-quizzes`.FakeMyQuizzesRepository
import org.plantaludum.mobileapp.features.`my-quizzes`.domain.MyQuizzesPreview
import org.plantaludum.mobileapp.features.`my-quizzes`.myQuiz
import org.plantaludum.mobileapp.features.profile.domain.GuestFigures
import org.plantaludum.mobileapp.features.`quiz-play`.FakeGameHistoryRepository
import org.plantaludum.mobileapp.features.profile.domain.MemberSince
import org.plantaludum.mobileapp.features.profile.presentation.AccountContent
import org.plantaludum.mobileapp.features.profile.presentation.AccountErrorKind
import org.plantaludum.mobileapp.features.profile.presentation.AccountFigures
import org.plantaludum.mobileapp.features.profile.presentation.ProfileAction
import org.plantaludum.mobileapp.features.profile.presentation.ProfileEvent
import org.plantaludum.mobileapp.features.profile.presentation.ProfileSection
import org.plantaludum.mobileapp.features.profile.presentation.ProfileState
import org.plantaludum.mobileapp.features.profile.presentation.ProfileViewModel
import org.plantaludum.mobileapp.features.`quiz-play`.FakeQuizGameRepository
import org.plantaludum.mobileapp.features.`quiz-play`.RecordingGameSync
import org.plantaludum.mobileapp.features.`quiz-play`.pastGame
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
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
class ProfileViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    @BeforeTest
    fun setUp() = Dispatchers.setMain(dispatcher)

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private val profile = SwitchableProfile()
    private val auth = TestAuthenticator()
    private val games = FakeQuizGameRepository()
    private val calendar = FixedCalendar(localTime(WED), paris)
    private val accountProfiles = FakeAccountProfileRepository()
    private val myQuizzes = FakeMyQuizzesRepository()
    private val gameHistory = FakeGameHistoryRepository()
    private val gameSync = RecordingGameSync()
    private val events = mutableListOf<ProfileEvent>()
    private val connection = FakeConnectionRestored()

    private val tokens = TokenSet("access", "refresh", testIdToken("user-a", "alex"), Clock.System.now() + 5.minutes)

    // The collector of the events is background work, which advanceUntilIdle alone leaves waiting.
    private fun TestScope.settle() {
        advanceUntilIdle()
        runCurrent()
    }

    private fun TestScope.viewModel(): ProfileViewModel {
        val session = testSessionRepository(auth, backgroundScope)
        val viewModel = ProfileViewModel(profile, session, games, accountProfiles, myQuizzes, gameHistory, gameSync, calendar, connection)
        backgroundScope.launch { viewModel.state.collect {} }
        backgroundScope.launch { viewModel.events.collect { events += it } }
        settle()
        return viewModel
    }

    private val ProfileViewModel.guest get() = assertIs<ProfileState.Guest>(state.value)

    @Test
    fun aGuestSeesTheFiguresOfTheGamesOfTheDevice() = runTest(dispatcher) {
        games.finished.value = listOf(finished(localTime(MON)), finished(localTime(TUE)))

        val figures = viewModel().guest.figures

        assertEquals(GuestFigures(2, listOf(1, 1, 0, 0, 0, 0, 0)), figures)
    }

    @Test
    fun aGuestWhoNeverPlayedSeesZeros() = runTest(dispatcher) {
        assertEquals(GuestFigures(0, List(7) { 0 }), viewModel().guest.figures)
    }

    @Test
    fun theFiguresFollowAGameThatJustEnded() = runTest(dispatcher) {
        val viewModel = viewModel()

        games.finished.value = listOf(finished(localTime(WED)))
        settle()

        assertEquals(1, viewModel.guest.figures?.finishedGames)
        assertEquals(1, viewModel.guest.figures?.activeDays)
    }

    @Test
    fun theWeekIsComputedAgainWhenTheScreenIsShownAgain() = runTest(dispatcher) {
        games.finished.value = listOf(finished(localTime(SUN)))
        val viewModel = viewModel()
        assertEquals(1, viewModel.guest.figures?.activeDays)

        calendar.instant = localTime(SUN + 1, hour = 8)
        viewModel.onAction(ProfileAction.OnResume)
        settle()

        assertEquals(0, viewModel.guest.figures?.activeDays)
        assertEquals(1, viewModel.guest.figures?.finishedGames)
    }

    @Test
    fun aSignedInUserSeesTheirUsernameAndNoFigureOfTheDevice() = runTest(dispatcher) {
        profile.current.value = alex
        games.finished.value = listOf(finished(localTime(MON)))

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

    // ---- The content of an account ----

    private val ProfileViewModel.account get() = assertIs<ProfileState.Account>(state.value)
    private val ProfileViewModel.loaded get() = assertIs<AccountContent.Loaded>(account.content)

    private val figures = AccountFigures(memberSince = MemberSince.Months(9), finishedGames = 12, week = listOf(1, 0, 0, 2, 0, 0, 0))

    private fun fails(error: DataError): suspend () -> EmptyResult<DataError> = { Result.Error(error) }

    /** A request that the test answers later, as a slow server does. */
    private fun pending(): CompletableDeferred<EmptyResult<DataError>> {
        val answer = CompletableDeferred<EmptyResult<DataError>>()
        accountProfiles.onRefresh = { answer.await() }
        return answer
    }

    private fun TestScope.accountViewModel(): ProfileViewModel {
        profile.current.value = alex
        return viewModel().also { lastViewModel = it }
    }

    @Test
    fun aGuestNeverAsksForAnAccountContent() = runTest(dispatcher) {
        val viewModel = viewModel()
        viewModel.onAction(ProfileAction.OnResume)
        settle()

        assertEquals(0, accountProfiles.refreshCalls)
    }

    @Test
    fun theFirstOpeningShowsTheUsernameWithALoadingStateUntilTheContentArrives() = runTest(dispatcher) {
        val answer = pending()

        val viewModel = accountViewModel()

        assertEquals(ProfileState.Account("alex", "AM", AccountContent.Loading), viewModel.state.value)
        assertEquals(1, accountProfiles.refreshCalls)

        accountProfiles.kept.value = accountProfile()
        answer.complete(Result.Success(Unit))
        settle()

        assertEquals(ProfileState.Account("alex", "AM", AccountContent.Loaded(figures)), viewModel.state.value)
    }

    @Test
    fun theContentKeptIsShownAtOnceThenReplacedByTheNewFigures() = runTest(dispatcher) {
        accountProfiles.kept.value = accountProfile()
        val answer = pending()

        val viewModel = accountViewModel()

        assertEquals(AccountContent.Loaded(figures), viewModel.account.content)

        accountProfiles.kept.value = accountProfile(completed = 15, counts = listOf(1, 0, 3, 2, 0, 0, 0))
        answer.complete(Result.Success(Unit))
        settle()

        assertEquals(AccountContent.Loaded(figures.copy(finishedGames = 15, week = listOf(1, 0, 3, 2, 0, 0, 0))), viewModel.account.content)
    }

    @Test
    fun withoutNetworkAndNothingKeptTheErrorIsAboutTheConnection() = runTest(dispatcher) {
        accountProfiles.onRefresh = fails(DataError.Remote.NO_INTERNET)

        assertEquals(ProfileState.Account("alex", "AM", AccountContent.Error(AccountErrorKind.NO_CONNECTION)), accountViewModel().state.value)
    }

    @Test
    fun anyOtherFailureWithNothingKeptAsksToTryAgain() = runTest(dispatcher) {
        listOf(DataError.Remote.SERVER, DataError.Remote.REQUEST_TIMEOUT, DataError.Remote.SERIALIZATION, DataError.Local.UNKNOWN).forEach { error ->
            accountProfiles.onRefresh = fails(error)
            profile.current.value = null

            assertEquals(AccountContent.Error(AccountErrorKind.OTHER), accountViewModel().account.content, "$error")
        }
    }

    @Test
    fun retryLoadsAgainAndShowsTheContentOnceTheNetworkIsBack() = runTest(dispatcher) {
        accountProfiles.onRefresh = fails(DataError.Remote.NO_INTERNET)
        val viewModel = accountViewModel()
        val answer = pending()

        viewModel.onAction(ProfileAction.OnRetryClick)
        settle()

        assertEquals(AccountContent.Loading, viewModel.account.content)
        assertEquals(2, accountProfiles.refreshCalls)

        accountProfiles.kept.value = accountProfile()
        answer.complete(Result.Success(Unit))
        settle()

        assertEquals(AccountContent.Loaded(figures), viewModel.account.content)
    }

    @Test
    fun aRetryThatFailsShowsTheErrorAgain() = runTest(dispatcher) {
        accountProfiles.onRefresh = fails(DataError.Remote.NO_INTERNET)
        val viewModel = accountViewModel()
        accountProfiles.onRefresh = fails(DataError.Remote.SERVER)

        viewModel.onAction(ProfileAction.OnRetryClick)
        settle()

        assertEquals(AccountContent.Error(AccountErrorKind.OTHER), viewModel.account.content)
    }

    @Test
    fun aFailureWithContentKeptShowsItAsMaybeOutOfDateUntilARequestSucceeds() = runTest(dispatcher) {
        accountProfiles.kept.value = accountProfile()
        accountProfiles.onRefresh = fails(DataError.Remote.NO_INTERNET)

        val viewModel = accountViewModel()

        assertEquals(AccountContent.Loaded(figures, isStale = true), viewModel.account.content)

        // The message stays while the retry runs, and leaves with its success.
        val answer = pending()
        viewModel.onAction(ProfileAction.OnRetryClick)
        settle()
        assertEquals(AccountContent.Loaded(figures, isStale = true), viewModel.account.content)

        answer.complete(Result.Success(Unit))
        settle()
        assertEquals(AccountContent.Loaded(figures), viewModel.account.content)
    }

    @Test
    fun theDaysKeptFromAnEarlierWeekAreLeftOutAndTheFinishedGamesStay() = runTest(dispatcher) {
        accountProfiles.kept.value = accountProfile(monday = LocalDate(2026, 12, 14))
        accountProfiles.onRefresh = fails(DataError.Remote.NO_INTERNET)

        val viewModel = accountViewModel()

        assertEquals(AccountContent.Loaded(figures.copy(week = null), isStale = true), viewModel.account.content)
    }

    @Test
    fun theWeekKeptLeavesOnceTheDeviceEntersTheNextWeek() = runTest(dispatcher) {
        accountProfiles.kept.value = accountProfile()
        val viewModel = accountViewModel()
        assertEquals(figures.week, viewModel.loaded.figures.week)

        calendar.instant = localTime(SUN + 1, hour = 8)
        viewModel.onAction(ProfileAction.OnResume)
        settle()

        assertNull(viewModel.loaded.figures.week)
        assertEquals(12, viewModel.loaded.figures.finishedGames)
    }

    @Test
    fun memberSinceIsCountedInCalendarDaysOfTheDevice() = runTest(dispatcher) {
        // 22 days before Wednesday 23 December, and late in the evening: still the 1st in Paris.
        accountProfiles.kept.value = accountProfile(memberSince = parisTime(2026, 12, 1, hour = 23, minute = 50))
        assertEquals(MemberSince.Weeks(3), accountViewModel().loaded.figures.memberSince)

        accountProfiles.kept.value = accountProfile(memberSince = localTime(WED, hour = 0, minute = 5))
        settle()
        assertEquals(MemberSince.Today, state().figures.memberSince)

        accountProfiles.kept.value = accountProfile(memberSince = null)
        settle()
        assertNull(state().figures.memberSince)
    }

    private var lastViewModel: ProfileViewModel? = null
    private fun state() = lastViewModel!!.loaded

    @Test
    fun theAccountIsAskedAgainEachTimeTheScreenIsShownAgain() = runTest(dispatcher) {
        val viewModel = accountViewModel()
        assertEquals(1, accountProfiles.refreshCalls)

        viewModel.onAction(ProfileAction.OnResume)
        settle()
        viewModel.onAction(ProfileAction.OnResume)
        settle()

        assertEquals(3, accountProfiles.refreshCalls)
    }

    @Test
    fun aResumeOrARetryDuringARequestDoesNotStartAnotherOne() = runTest(dispatcher) {
        val answer = pending()
        val viewModel = accountViewModel()

        viewModel.onAction(ProfileAction.OnResume)
        viewModel.onAction(ProfileAction.OnRetryClick)
        settle()
        answer.complete(Result.Success(Unit))
        settle()

        assertEquals(1, accountProfiles.refreshCalls)
    }

    @Test
    fun theFiguresAreAskedAgainOnceTheGamesOfTheDeviceWereSent() = runTest(dispatcher) {
        accountProfiles.kept.value = accountProfile()
        val viewModel = accountViewModel()
        accountProfiles.onRefresh = {
            accountProfiles.kept.value = accountProfile(completed = 13)
            Result.Success(Unit)
        }

        gameSync.gamesSent.emit(Unit)
        settle()

        assertEquals(2, accountProfiles.refreshCalls)
        assertEquals(13, viewModel.loaded.figures.finishedGames)
    }

    @Test
    fun gamesSentDuringARequestAreFollowedByANewRequest() = runTest(dispatcher) {
        val answer = pending()
        accountViewModel()

        gameSync.gamesSent.emit(Unit)
        settle()
        accountProfiles.onRefresh = { Result.Success(Unit) }
        answer.complete(Result.Success(Unit))
        settle()

        assertEquals(2, accountProfiles.refreshCalls)
    }

    @Test
    fun anotherAccountSeesNothingOfThePreviousOne() = runTest(dispatcher) {
        accountProfiles.kept.value = accountProfile()
        accountProfiles.onRefresh = fails(DataError.Remote.NO_INTERNET)
        val viewModel = accountViewModel()
        assertEquals(AccountContent.Loaded(figures, isStale = true), viewModel.account.content)

        // The repository gives the row of the new account, here none, and its request is pending.
        val answer = pending()
        accountProfiles.kept.value = null
        profile.current.value = UserProfile("user-b", "Bea Roux", "bea", null, null, "Bea", "Roux")
        settle()

        assertEquals(ProfileState.Account("bea", "BR", AccountContent.Loading), viewModel.state.value)
        answer.complete(Result.Success(Unit))
    }

    @Test
    fun theAvatarIsTheAddressKeptForTheAccountAndFollowsIt() = runTest(dispatcher) {
        accountProfiles.kept.value = accountProfile(avatarUrl = "https://api.example.org/api/v1/user-profiles/user-a/avatar?v=1")
        val viewModel = accountViewModel()
        assertEquals("https://api.example.org/api/v1/user-profiles/user-a/avatar?v=1", viewModel.account.avatarUrl)
        assertEquals("AM", viewModel.account.initials)

        accountProfiles.kept.value = accountProfile(avatarUrl = "https://api.example.org/api/v1/user-profiles/user-a/avatar?v=12")
        settle()
        assertEquals("https://api.example.org/api/v1/user-profiles/user-a/avatar?v=12", viewModel.account.avatarUrl)
    }

    @Test
    fun anAccountWithNothingKeptOrWithoutAnAddressHasNoAvatar() = runTest(dispatcher) {
        val answer = pending()
        val viewModel = accountViewModel()
        assertNull(viewModel.account.avatarUrl)

        accountProfiles.kept.value = accountProfile(avatarUrl = null)
        answer.complete(Result.Success(Unit))
        settle()
        assertNull(viewModel.account.avatarUrl)
    }

    @Test
    fun anotherAccountNeverGetsTheAvatarOfThePreviousOne() = runTest(dispatcher) {
        accountProfiles.kept.value = accountProfile(avatarUrl = "https://api.example.org/api/v1/user-profiles/user-a/avatar?v=1")
        val viewModel = accountViewModel()

        // The repository gives the row of the new account, here none.
        accountProfiles.kept.value = null
        profile.current.value = UserProfile("user-b", "Bea Roux", "bea", null, null, "Bea", "Roux")
        settle()

        assertEquals("bea", viewModel.account.username)
        assertNull(viewModel.account.avatarUrl)
    }

    @Test
    fun aNewUsernameIsShownWithTheContentKept() = runTest(dispatcher) {
        accountProfiles.kept.value = accountProfile()
        val viewModel = accountViewModel()

        profile.current.value = alex.copy(preferredUsername = "flora")
        settle()

        assertEquals(ProfileState.Account("flora", "AM", AccountContent.Loaded(figures)), viewModel.state.value)
    }

    // ---- The two sections of an account ----

    private val quizzesPreview = MyQuizzesPreview(total = 4, quizzes = listOf(myQuiz("q1"), myQuiz("q2")))
    private val lastGames = listOf(pastGame("g1"), pastGame("g2", quizName = null))

    @Test
    fun aSectionShowsALoadingStateUntilItsOwnAnswerArrivesWhileTheFiguresAreShown() = runTest(dispatcher) {
        accountProfiles.kept.value = accountProfile()
        val quizzesAnswer = CompletableDeferred<EmptyResult<DataError>>()
        myQuizzes.onRefresh = { quizzesAnswer.await() }
        gameHistory.onRefresh = {
            gameHistory.kept.value = lastGames
            Result.Success(Unit)
        }

        val viewModel = accountViewModel()

        assertEquals(AccountContent.Loaded(figures), viewModel.account.content)
        assertEquals(ProfileSection.Loading, viewModel.account.myQuizzes)
        assertEquals(ProfileSection.Loaded(lastGames), viewModel.account.lastGames)

        myQuizzes.kept.value = quizzesPreview
        quizzesAnswer.complete(Result.Success(Unit))
        settle()

        assertEquals(ProfileSection.Loaded(quizzesPreview), viewModel.account.myQuizzes)
    }

    @Test
    fun theSectionsKeptAreShownAtOnceAndMarkedAsMaybeOutOfDateWhenTheirRequestFails() = runTest(dispatcher) {
        myQuizzes.kept.value = quizzesPreview
        gameHistory.kept.value = lastGames
        myQuizzes.onRefresh = fails(DataError.Remote.NO_INTERNET)

        val viewModel = accountViewModel()

        assertEquals(ProfileSection.Loaded(quizzesPreview, isStale = true), viewModel.account.myQuizzes)
        assertEquals(ProfileSection.Loaded(lastGames), viewModel.account.lastGames)
    }

    @Test
    fun aSectionThatFailsWithNothingKeptIsFailedAndItsRetryAsksForItAlone() = runTest(dispatcher) {
        myQuizzes.onRefresh = fails(DataError.Remote.NO_INTERNET)
        gameHistory.onRefresh = fails(DataError.Remote.SERVER)
        val viewModel = accountViewModel()

        assertEquals(ProfileSection.Failed, viewModel.account.myQuizzes)
        assertEquals(ProfileSection.Failed, viewModel.account.lastGames)

        myQuizzes.onRefresh = {
            myQuizzes.kept.value = quizzesPreview
            Result.Success(Unit)
        }
        viewModel.onAction(ProfileAction.OnRetryMyQuizzesClick)
        settle()

        assertEquals(ProfileSection.Loaded(quizzesPreview), viewModel.account.myQuizzes)
        assertEquals(ProfileSection.Failed, viewModel.account.lastGames)
        assertEquals(listOf(1, 2, 1), listOf(accountProfiles.refreshCalls, myQuizzes.refreshCalls, gameHistory.refreshCalls))

        gameHistory.onRefresh = {
            gameHistory.kept.value = lastGames
            Result.Success(Unit)
        }
        viewModel.onAction(ProfileAction.OnRetryLastGamesClick)
        settle()

        assertEquals(ProfileSection.Loaded(lastGames), viewModel.account.lastGames)
        assertEquals(listOf(1, 2, 2), listOf(accountProfiles.refreshCalls, myQuizzes.refreshCalls, gameHistory.refreshCalls))
    }

    @Test
    fun theSectionsAreLoadedWhileTheFiguresFailed() = runTest(dispatcher) {
        accountProfiles.onRefresh = fails(DataError.Remote.NO_INTERNET)
        myQuizzes.kept.value = quizzesPreview
        gameHistory.kept.value = emptyList()

        val account = accountViewModel().account

        assertEquals(AccountContent.Error(AccountErrorKind.NO_CONNECTION), account.content)
        assertEquals(ProfileSection.Loaded(quizzesPreview), account.myQuizzes)
        assertEquals(ProfileSection.Loaded(emptyList()), account.lastGames)
    }

    @Test
    fun theRetryOfTheFiguresAsksForTheTwoSectionsAgain() = runTest(dispatcher) {
        accountProfiles.onRefresh = fails(DataError.Remote.NO_INTERNET)
        myQuizzes.onRefresh = fails(DataError.Remote.NO_INTERNET)
        gameHistory.onRefresh = fails(DataError.Remote.NO_INTERNET)
        val viewModel = accountViewModel()
        accountProfiles.onRefresh = {
            accountProfiles.kept.value = accountProfile()
            Result.Success(Unit)
        }
        myQuizzes.onRefresh = {
            myQuizzes.kept.value = quizzesPreview
            Result.Success(Unit)
        }
        gameHistory.onRefresh = {
            gameHistory.kept.value = lastGames
            Result.Success(Unit)
        }

        viewModel.onAction(ProfileAction.OnRetryClick)
        settle()

        assertEquals(
            ProfileState.Account("alex", "AM", AccountContent.Loaded(figures), ProfileSection.Loaded(quizzesPreview), ProfileSection.Loaded(lastGames)),
            viewModel.state.value,
        )
    }

    @Test
    fun theSectionsAreAskedAgainAtEachReturnAndOnceTheGamesOfTheDeviceWereSent() = runTest(dispatcher) {
        gameHistory.kept.value = emptyList()
        val viewModel = accountViewModel()
        assertEquals(listOf(1, 1), listOf(myQuizzes.refreshCalls, gameHistory.refreshCalls))

        viewModel.onAction(ProfileAction.OnResume)
        settle()
        assertEquals(listOf(2, 2), listOf(myQuizzes.refreshCalls, gameHistory.refreshCalls))

        gameHistory.onRefresh = {
            gameHistory.kept.value = lastGames
            Result.Success(Unit)
        }
        gameSync.gamesSent.emit(Unit)
        settle()

        assertEquals(listOf(3, 3), listOf(myQuizzes.refreshCalls, gameHistory.refreshCalls))
        assertEquals(ProfileSection.Loaded(lastGames), viewModel.account.lastGames)
    }

    @Test
    fun aGuestNeverAsksForASection() = runTest(dispatcher) {
        val viewModel = viewModel()
        viewModel.onAction(ProfileAction.OnResume)
        viewModel.onAction(ProfileAction.OnRetryMyQuizzesClick)
        viewModel.onAction(ProfileAction.OnRetryLastGamesClick)
        settle()

        assertEquals(listOf(0, 0), listOf(myQuizzes.refreshCalls, gameHistory.refreshCalls))
    }

    @Test
    fun theFailureOfASectionIsNotCarriedOverToAnotherAccount() = runTest(dispatcher) {
        myQuizzes.onRefresh = fails(DataError.Remote.NO_INTERNET)
        val viewModel = accountViewModel()
        assertEquals(ProfileSection.Failed, viewModel.account.myQuizzes)

        val answer = CompletableDeferred<EmptyResult<DataError>>()
        myQuizzes.onRefresh = { answer.await() }
        profile.current.value = alex.copy(subject = "user-b")
        settle()

        assertEquals(ProfileSection.Loading, viewModel.account.myQuizzes)
        answer.complete(Result.Success(Unit))
    }

    @Test
    fun theCreditsOfTheProfileListThePhotosOfBothSections() = runTest(dispatcher) {
        myQuizzes.kept.value = quizzesPreview.copy(quizzes = listOf(myQuiz("q1"), myQuiz("q2", photo = null)))
        gameHistory.kept.value = lastGames

        // The quiz without a photo and the unavailable quiz have no credit.
        assertEquals(listOf("Quiz q1", "Quiz g1"), accountViewModel().account.photoCredits.map { it.title })
    }

    // --- Connection restored ---

    @Test
    fun keptContentShownAfterAFailedRequestIsRequestedAgainWhenTheConnectionIsRestored() = runTest(dispatcher) {
        accountProfiles.kept.value = accountProfile()
        accountProfiles.onRefresh = fails(DataError.Remote.NO_INTERNET)
        val viewModel = accountViewModel()
        assertEquals(AccountContent.Loaded(figures, isStale = true), viewModel.account.content)

        accountProfiles.onRefresh = { Result.Success(Unit) }
        connection.restore()
        settle()

        assertEquals(2, accountProfiles.refreshCalls)
        assertEquals(AccountContent.Loaded(figures), viewModel.account.content)
        // The two sections answered: only the part that failed is asked again.
        assertEquals(1, myQuizzes.refreshCalls)
        assertEquals(1, gameHistory.refreshCalls)
    }

    @Test
    fun theErrorWithRetryIsRequestedAgainWhenTheConnectionIsRestored() = runTest(dispatcher) {
        accountProfiles.onRefresh = fails(DataError.Remote.NO_INTERNET)
        val viewModel = accountViewModel()
        assertEquals(AccountContent.Error(AccountErrorKind.NO_CONNECTION), viewModel.account.content)

        accountProfiles.onRefresh = {
            accountProfiles.kept.value = accountProfile()
            Result.Success(Unit)
        }
        connection.restore()
        settle()

        assertEquals(2, accountProfiles.refreshCalls)
        assertEquals(AccountContent.Loaded(figures), viewModel.account.content)
    }

    @Test
    fun aFailedSectionIsRequestedAgainWhenTheConnectionIsRestored() = runTest(dispatcher) {
        accountProfiles.kept.value = accountProfile()
        myQuizzes.onRefresh = fails(DataError.Remote.NO_INTERNET)
        val viewModel = accountViewModel()
        assertEquals(ProfileSection.Failed, viewModel.account.myQuizzes)

        connection.restore()
        settle()

        assertEquals(2, myQuizzes.refreshCalls)
        assertEquals(1, accountProfiles.refreshCalls)
    }

    @Test
    fun contentReceivedFromTheServerIsNotRequestedAgainWhenTheConnectionIsRestored() = runTest(dispatcher) {
        accountProfiles.kept.value = accountProfile()
        val viewModel = accountViewModel()
        val before = viewModel.state.value

        connection.restore()
        settle()

        assertEquals(1, accountProfiles.refreshCalls)
        assertEquals(1, myQuizzes.refreshCalls)
        assertEquals(1, gameHistory.refreshCalls)
        assertEquals(before, viewModel.state.value)
    }
}
