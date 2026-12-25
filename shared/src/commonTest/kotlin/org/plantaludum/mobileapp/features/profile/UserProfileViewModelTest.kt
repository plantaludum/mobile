package org.plantaludum.mobileapp.features.profile

import kotlin.test.assertNull
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import org.plantaludum.mobileapp.core.domain.DataError
import org.plantaludum.mobileapp.core.domain.FixedCalendar
import org.plantaludum.mobileapp.core.domain.Result
import org.plantaludum.mobileapp.core.ui.components.PhotoCredit
import org.plantaludum.mobileapp.features.profile.domain.MemberSince
import org.plantaludum.mobileapp.features.profile.domain.UserProfileError
import org.plantaludum.mobileapp.features.profile.presentation.AccountErrorKind
import org.plantaludum.mobileapp.features.profile.presentation.AccountFigures
import org.plantaludum.mobileapp.features.profile.presentation.ProfileSection
import org.plantaludum.mobileapp.features.profile.presentation.contentOrNull
import org.plantaludum.mobileapp.features.profile.presentation.user.UserFigures
import org.plantaludum.mobileapp.features.profile.presentation.user.UserProfileAction
import org.plantaludum.mobileapp.features.profile.presentation.user.UserProfileViewModel
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class UserProfileViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    @BeforeTest
    fun setUp() = Dispatchers.setMain(dispatcher)

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private val repository = FakeUserProfileRepository()
    private val calendar = FixedCalendar(localTime(WED), paris)

    private fun open(username: String = "flora_montana") = UserProfileViewModel(AUTHOR, username, repository, calendar)

    private fun TestScope.opened(username: String = "flora_montana") = open(username).also { advanceUntilIdle() }

    private val twelveQuizzes = publicQuizPage((1..10).map { publicQuiz("q$it") }, totalPages = 2, total = 12)

    @Test
    fun theNameThatWasTappedIsShownAtOnceWithALoadingStateUntilTheFiguresArrive() = runTest(dispatcher) {
        val gate = CompletableDeferred<Unit>()
        repository.beforeFigures = { gate.await() }

        val viewModel = opened()

        assertEquals("flora_montana", viewModel.state.value.username)
        assertEquals("F", viewModel.state.value.initial)
        assertEquals(UserFigures.Loading, viewModel.state.value.figures)

        gate.complete(Unit)
        advanceUntilIdle()

        assertEquals(
            UserFigures.Loaded(AccountFigures(memberSince = MemberSince.Years(2), finishedGames = 318, week = listOf(1, 2, 1, 0, 3, 1, 0))),
            viewModel.state.value.figures,
        )
    }

    @Test
    fun theProfileIsAskedAtEachOpening() = runTest(dispatcher) {
        opened()
        opened()

        assertEquals(listOf(AUTHOR, AUTHOR), repository.figuresCalls)
        assertEquals(listOf(AUTHOR, AUTHOR), repository.firstQuizzesCalls)
    }

    @Test
    fun aRenamedAuthorIsShownUnderTheNameReceived() = runTest(dispatcher) {
        repository.figures = Result.Success(userProfileFigures(username = "flora_alpina"))

        val viewModel = opened("flora_montana")

        assertEquals("flora_alpina", viewModel.state.value.username)
    }

    @Test
    fun anAuthorWithoutAnyGameAndWithoutAKnownDateHasZeroGamesAnEmptyWeekAndNoMemberSince() = runTest(dispatcher) {
        repository.figures = Result.Success(userProfileFigures(memberSince = null, completed = 0, counts = List(7) { 0 }))

        val viewModel = opened()

        assertEquals(
            UserFigures.Loaded(AccountFigures(memberSince = null, finishedGames = 0, week = List(7) { 0 })),
            viewModel.state.value.figures,
        )
    }

    @Test
    fun theWeekIsReadInTheZoneOfTheDeviceAndDaysOfAnotherWeekAreNotShown() = runTest(dispatcher) {
        // Wednesday noon in Paris is still Wednesday in Tokyo: the week received starts on the same Monday.
        calendar.timeZone = TimeZone.of("Asia/Tokyo")
        assertEquals(listOf(1, 2, 1, 0, 3, 1, 0), (opened().state.value.figures as UserFigures.Loaded).figures.week)

        repository.figures = Result.Success(userProfileFigures(monday = MONDAY.minus(DatePeriod(days = 7))))
        assertEquals(null, (opened().state.value.figures as UserFigures.Loaded).figures.week)
    }

    @Test
    fun withoutNetworkTheNameStaysWithAConnectionErrorAndRetryAsksTheFiguresAndTheQuizzesAgain() = runTest(dispatcher) {
        repository.figures = Result.Error(UserProfileError.NO_INTERNET)
        repository.firstQuizzes = Result.Error(DataError.Remote.NO_INTERNET)

        val viewModel = opened()

        assertEquals("flora_montana", viewModel.state.value.username)
        assertEquals(UserFigures.Error(AccountErrorKind.NO_CONNECTION), viewModel.state.value.figures)
        assertEquals(ProfileSection.Failed, viewModel.state.value.quizzes)

        repository.figures = Result.Success(userProfileFigures())
        repository.firstQuizzes = Result.Success(twelveQuizzes)
        viewModel.onAction(UserProfileAction.OnRetryClick)
        assertEquals(UserFigures.Loading, viewModel.state.value.figures)
        assertEquals(ProfileSection.Loading, viewModel.state.value.quizzes)
        advanceUntilIdle()

        assertTrue(viewModel.state.value.figures is UserFigures.Loaded)
        assertEquals(ProfileSection.Loaded(twelveQuizzes), viewModel.state.value.quizzes)
        assertEquals(2, repository.figuresCalls.size)
        assertEquals(2, repository.firstQuizzesCalls.size)
    }

    @Test
    fun aFailureOfTheServerIsAnotherError() = runTest(dispatcher) {
        repository.figures = Result.Error(UserProfileError.OTHER)

        assertEquals(UserFigures.Error(AccountErrorKind.OTHER), opened().state.value.figures)
    }

    @Test
    fun theQuizzesDoNotWaitForTheFigures() = runTest(dispatcher) {
        val gate = CompletableDeferred<Unit>()
        repository.beforeFigures = { gate.await() }
        repository.firstQuizzes = Result.Success(twelveQuizzes)

        val viewModel = opened()

        assertEquals(UserFigures.Loading, viewModel.state.value.figures)
        assertEquals(12, viewModel.state.value.quizzes.contentOrNull()?.total)
        assertEquals(10, viewModel.state.value.quizzes.contentOrNull()?.quizzes?.size)
        // The account may still turn out not to exist.
        assertFalse(viewModel.state.value.canOpenPublicQuizzes)

        gate.complete(Unit)
        advanceUntilIdle()
        assertTrue(viewModel.state.value.canOpenPublicQuizzes)
    }

    @Test
    fun aFailedSectionKeepsTheFiguresAndItsRetryAsksTheQuizzesAlone() = runTest(dispatcher) {
        repository.firstQuizzes = Result.Error(DataError.Remote.SERVER)

        val viewModel = opened()

        assertTrue(viewModel.state.value.figures is UserFigures.Loaded)
        assertEquals(ProfileSection.Failed, viewModel.state.value.quizzes)
        assertFalse(viewModel.state.value.canOpenPublicQuizzes)

        repository.firstQuizzes = Result.Success(twelveQuizzes)
        viewModel.onAction(UserProfileAction.OnRetryQuizzesClick)
        advanceUntilIdle()

        assertEquals(ProfileSection.Loaded(twelveQuizzes), viewModel.state.value.quizzes)
        assertEquals(1, repository.figuresCalls.size)
        assertEquals(2, repository.firstQuizzesCalls.size)
    }

    @Test
    fun anAuthorWithoutAPublicQuizHasASectionThatOpensNothing() = runTest(dispatcher) {
        val viewModel = opened()

        assertEquals(0, viewModel.state.value.quizzes.contentOrNull()?.total)
        assertFalse(viewModel.state.value.canOpenPublicQuizzes)
    }

    @Test
    fun anAccountThatNoLongerExistsHidesEvenTheQuizzesThatWereReceived() = runTest(dispatcher) {
        repository.figures = Result.Error(UserProfileError.NOT_FOUND)
        repository.firstQuizzes = Result.Success(twelveQuizzes)

        val state = opened().state.value

        assertEquals(UserFigures.NotFound, state.figures)
        assertTrue(state.isNotFound)
        assertFalse(state.canOpenPublicQuizzes)
        assertEquals(emptyList(), state.photoCredits)
    }

    @Test
    fun theCreditsAreThoseOfThePhotosOfTheCarouselUnderTheNameOfTheirQuiz() = runTest(dispatcher) {
        repository.firstQuizzes = Result.Success(publicQuizPage(listOf(publicQuiz("a"), publicQuiz("b", photo = false))))

        val credits = opened().state.value.photoCredits

        assertEquals(listOf("Quiz a"), credits.map(PhotoCredit::title))
        assertTrue(credits.single().credit.isNotBlank())
    }

    @Test
    fun theFirstLetterIsShownUntilTheProfileGivesTheAvatarAddress() = runTest(dispatcher) {
        val gate = CompletableDeferred<Unit>()
        repository.beforeFigures = { gate.await() }
        repository.figures = Result.Success(userProfileFigures(avatarUrl = "https://api.example.org/api/v1/user-profiles/author-0001/avatar?v=2"))

        val viewModel = opened()

        assertNull(viewModel.state.value.avatarUrl)
        assertEquals("F", viewModel.state.value.initial)

        gate.complete(Unit)
        advanceUntilIdle()

        assertEquals("https://api.example.org/api/v1/user-profiles/author-0001/avatar?v=2", viewModel.state.value.avatarUrl)
        assertEquals("F", viewModel.state.value.initial)
    }

    @Test
    fun aProfileWithoutAnAvatarAddressKeepsTheFirstLetter() = runTest(dispatcher) {
        repository.figures = Result.Success(userProfileFigures(avatarUrl = null))

        val viewModel = opened()

        assertNull(viewModel.state.value.avatarUrl)
        assertEquals("F", viewModel.state.value.initial)
    }

    @Test
    fun theAvatarIsTheFirstLetterOfTheNameInUppercase() = runTest(dispatcher) {
        repository.figures = Result.Success(userProfileFigures(username = "a"))
        assertEquals("A", opened("a").state.value.initial)

        repository.figures = Result.Success(userProfileFigures(username = "élodie"))
        assertEquals("É", opened("élodie").state.value.initial)
    }
}
