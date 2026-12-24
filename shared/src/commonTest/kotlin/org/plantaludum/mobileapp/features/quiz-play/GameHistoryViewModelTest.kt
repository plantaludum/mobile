package org.plantaludum.mobileapp.features.`quiz-play`

import org.plantaludum.mobileapp.core.network.FakeConnectionRestored
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.plantaludum.mobileapp.core.domain.DataError
import org.plantaludum.mobileapp.core.domain.FixedCalendar
import org.plantaludum.mobileapp.core.domain.LoadFailure
import org.plantaludum.mobileapp.core.domain.Result
import org.plantaludum.mobileapp.features.profile.paris
import org.plantaludum.mobileapp.features.profile.parisTime
import org.plantaludum.mobileapp.features.`quiz-play`.domain.GamePeriod
import org.plantaludum.mobileapp.features.`quiz-play`.domain.PastGame
import org.plantaludum.mobileapp.features.`quiz-play`.domain.PastGamePage
import org.plantaludum.mobileapp.features.`quiz-play`.presentation.history.GameHistoryAction
import org.plantaludum.mobileapp.features.`quiz-play`.presentation.history.GameHistoryState
import org.plantaludum.mobileapp.features.`quiz-play`.presentation.history.GameHistoryViewModel
import org.plantaludum.mobileapp.features.`quiz-play`.presentation.history.components.pastGameCredits
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class GameHistoryViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    @BeforeTest
    fun setUp() = Dispatchers.setMain(dispatcher)

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private val repository = FakeGameHistoryRepository()

    /** Wednesday 23 December 2026, at noon in Paris. */
    private val calendar = FixedCalendar(parisTime(2026, 12, 23), paris)

    private fun page(vararg games: PastGame, page: Int = 0, totalPages: Int = 1) = Result.Success(PastGamePage(games.toList(), page, totalPages))

    private fun TestScope.viewModel(): GameHistoryViewModel = GameHistoryViewModel(repository, calendar).also { advanceUntilIdle() }

    private val GameHistoryViewModel.periods get() = state.value.groups.map { group -> group.period to group.games.map { it.gameId } }

    @Test
    fun theScreenOpensOnALoadingStateThenListsTheGamesUnderTheirPeriods() = runTest(dispatcher) {
        repository.pages = listOf(
            page(pastGame("a", parisTime(2026, 12, 21)), pastGame("b", parisTime(2026, 12, 9)), pastGame("c", parisTime(2025, 12, 3))),
        )
        val gate = CompletableDeferred<Unit>()
        repository.beforePage = { gate.await() }

        val viewModel = GameHistoryViewModel(repository, calendar)
        advanceUntilIdle()
        assertEquals(GameHistoryState(), viewModel.state.value)
        assertTrue(viewModel.state.value.isLoading)
        assertFalse(viewModel.state.value.isEmpty)

        gate.complete(Unit)
        advanceUntilIdle()

        assertEquals(
            listOf(
                GamePeriod.ThisWeek to listOf("a"),
                GamePeriod.EarlierThisMonth(12) to listOf("b"),
                GamePeriod.Month(12, year = 2025) to listOf("c"),
            ),
            viewModel.periods,
        )
        assertFalse(viewModel.state.value.isLoading)
        assertEquals(listOf(0), repository.pageCalls)
    }

    @Test
    fun aGameOfTheNextPageJoinsTheGroupOfItsPeriodWithoutASecondTitle() = runTest(dispatcher) {
        repository.pages = listOf(
            page(pastGame("a", parisTime(2026, 12, 22)), pastGame("b", parisTime(2026, 11, 14)), totalPages = 2),
            page(pastGame("c", parisTime(2026, 11, 2)), pastGame("d", parisTime(2026, 10, 30)), page = 1, totalPages = 2),
        )
        val viewModel = viewModel()

        viewModel.onAction(GameHistoryAction.OnNearEnd)
        assertTrue(viewModel.state.value.isLoadingNextPage)
        // The end stays in view while the page loads: one request only.
        viewModel.onAction(GameHistoryAction.OnNearEnd)
        advanceUntilIdle()

        assertEquals(
            listOf(
                GamePeriod.ThisWeek to listOf("a"),
                GamePeriod.Month(11, year = null) to listOf("b", "c"),
                GamePeriod.Month(10, year = null) to listOf("d"),
            ),
            viewModel.periods,
        )
        assertFalse(viewModel.state.value.isLoadingNextPage)

        // The last page was read: the end of the list asks for nothing.
        viewModel.onAction(GameHistoryAction.OnNearEnd)
        advanceUntilIdle()
        assertEquals(listOf(0, 1), repository.pageCalls)
    }

    @Test
    fun aNextPageThatFailsKeepsTheGamesListedAndRetryLoadsIt() = runTest(dispatcher) {
        repository.pages = listOf(page(pastGame("a", parisTime(2026, 12, 22)), totalPages = 2))
        val viewModel = viewModel()

        viewModel.onAction(GameHistoryAction.OnNearEnd)
        advanceUntilIdle()

        assertTrue(viewModel.state.value.hasNextPageFailed)
        assertNull(viewModel.state.value.failure)
        assertEquals(listOf("a"), viewModel.state.value.games.map { it.gameId })

        // The end of the list is still in view: nothing is asked until the user retries.
        viewModel.onAction(GameHistoryAction.OnNearEnd)
        advanceUntilIdle()
        assertEquals(listOf(0, 1), repository.pageCalls)

        repository.pages = repository.pages + page(pastGame("b", parisTime(2026, 12, 21)), page = 1, totalPages = 2)
        viewModel.onAction(GameHistoryAction.OnRetryNextPageClick)
        advanceUntilIdle()

        assertFalse(viewModel.state.value.hasNextPageFailed)
        assertEquals(listOf(GamePeriod.ThisWeek to listOf("a", "b")), viewModel.periods)
    }

    @Test
    fun aGameShiftedToTheNextPageByANewOneIsListedOnce() = runTest(dispatcher) {
        repository.pages = listOf(
            page(pastGame("a", parisTime(2026, 12, 22)), pastGame("b", parisTime(2026, 12, 21)), totalPages = 2),
            page(pastGame("b", parisTime(2026, 12, 21)), pastGame("c", parisTime(2026, 12, 9)), page = 1, totalPages = 2),
        )
        val viewModel = viewModel()

        viewModel.onAction(GameHistoryAction.OnNearEnd)
        advanceUntilIdle()

        assertEquals(listOf("a", "b", "c"), viewModel.state.value.games.map { it.gameId })
    }

    @Test
    fun anAccountWithoutAnyFinishedGameSeesTheEmptyState() = runTest(dispatcher) {
        val viewModel = viewModel()

        assertTrue(viewModel.state.value.isEmpty)
        assertNull(viewModel.state.value.failure)

        viewModel.onAction(GameHistoryAction.OnNearEnd)
        advanceUntilIdle()
        assertEquals(listOf(0), repository.pageCalls)
    }

    @Test
    fun aFailedFirstPageIsWordedByItsKindAndRetryLoadsIt() = runTest(dispatcher) {
        repository.pages = listOf(Result.Error(DataError.Remote.NO_INTERNET))
        val viewModel = viewModel()
        assertEquals(LoadFailure.NO_CONNECTION, viewModel.state.value.failure)
        assertFalse(viewModel.state.value.isEmpty)

        repository.pages = listOf(Result.Error(DataError.Remote.SERVER))
        viewModel.onAction(GameHistoryAction.OnRetryClick)
        advanceUntilIdle()
        assertEquals(LoadFailure.OTHER, viewModel.state.value.failure)

        // The end of an empty list is in view: it asks for no next page of a list that failed.
        viewModel.onAction(GameHistoryAction.OnNearEnd)
        advanceUntilIdle()
        assertEquals(listOf(0, 0), repository.pageCalls)

        repository.pages = listOf(page(pastGame("a", parisTime(2026, 12, 22))))
        viewModel.onAction(GameHistoryAction.OnRetryClick)
        advanceUntilIdle()

        assertNull(viewModel.state.value.failure)
        assertEquals(listOf(GamePeriod.ThisWeek to listOf("a")), viewModel.periods)
    }

    @Test
    fun thePeriodsAreComputedAgainWhenTheScreenIsShownAgain() = runTest(dispatcher) {
        repository.pages = listOf(page(pastGame("a", parisTime(2026, 12, 22))))
        val viewModel = viewModel()
        assertEquals(listOf(GamePeriod.ThisWeek to listOf("a")), viewModel.periods)

        calendar.instant = parisTime(2026, 12, 28, hour = 8)
        viewModel.onAction(GameHistoryAction.OnResume)

        assertEquals(listOf(GamePeriod.EarlierThisMonth(12) to listOf("a")), viewModel.periods)
        assertEquals(listOf(0), repository.pageCalls)
    }

    @Test
    fun anUnavailableQuizAndAGameWithoutAPhotoHaveNoCredit() = runTest(dispatcher) {
        repository.pages = listOf(
            page(pastGame("a", parisTime(2026, 12, 22)), pastGame("b", parisTime(2026, 12, 22), quizName = null), pastGame("c", parisTime(2026, 12, 22), photo = null)),
        )

        val credits = pastGameCredits(viewModel().state.value.games)

        assertEquals(listOf("Quiz a"), credits.map { it.title })
        assertEquals("Alex — CC BY", credits.single().credit)
    }

    // --- Connection restored ---

    private val connection = FakeConnectionRestored()

    private fun TestScope.restorable(): GameHistoryViewModel =
        GameHistoryViewModel(repository, calendar, connection).also { advanceUntilIdle() }

    @Test
    fun aFailedFirstPageIsRequestedAgainWhenTheConnectionIsRestored() = runTest(dispatcher) {
        repository.pages = emptyList()
        val viewModel = restorable()
        assertEquals(LoadFailure.NO_CONNECTION, viewModel.state.value.failure)

        repository.pages = listOf(page(pastGame("a", parisTime(2026, 12, 21))))
        connection.restore()
        advanceUntilIdle()

        assertEquals(listOf(0, 0), repository.pageCalls)
        assertNull(viewModel.state.value.failure)
        assertEquals(listOf("a"), viewModel.periods.flatMap { it.second })
    }

    @Test
    fun aFailedNextPageIsTheOnlyPageRequestedWhenTheConnectionIsRestored() = runTest(dispatcher) {
        val first = page(pastGame("a", parisTime(2026, 12, 21)), totalPages = 2)
        repository.pages = listOf(first)
        val viewModel = restorable()
        viewModel.onAction(GameHistoryAction.OnNearEnd)
        advanceUntilIdle()
        assertTrue(viewModel.state.value.hasNextPageFailed)

        repository.pages = listOf(first, page(pastGame("b", parisTime(2026, 12, 9)), page = 1, totalPages = 2))
        connection.restore()
        advanceUntilIdle()

        assertEquals(listOf(0, 1, 1), repository.pageCalls)
        assertEquals(listOf("a", "b"), viewModel.periods.flatMap { it.second })
    }

    @Test
    fun aHistoryReceivedFromTheServerDoesNotChangeWhenTheConnectionIsRestored() = runTest(dispatcher) {
        repository.pages = listOf(page(pastGame("a", parisTime(2026, 12, 21))))
        val viewModel = restorable()
        val before = viewModel.state.value

        connection.restore()
        advanceUntilIdle()

        assertEquals(listOf(0), repository.pageCalls)
        assertEquals(before, viewModel.state.value)
    }
}
