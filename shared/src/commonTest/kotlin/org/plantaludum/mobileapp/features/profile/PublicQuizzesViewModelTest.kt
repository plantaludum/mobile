package org.plantaludum.mobileapp.features.profile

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
import org.plantaludum.mobileapp.core.domain.LoadFailure
import org.plantaludum.mobileapp.core.domain.Result
import org.plantaludum.mobileapp.features.profile.presentation.publicquizzes.PublicQuizzesAction
import org.plantaludum.mobileapp.features.profile.presentation.publicquizzes.PublicQuizzesViewModel
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class PublicQuizzesViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    @BeforeTest
    fun setUp() = Dispatchers.setMain(dispatcher)

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private val repository = FakeUserProfileRepository()

    private fun page(range: IntRange, page: Int, totalPages: Int, total: Int) =
        Result.Success(publicQuizPage(range.map { publicQuiz("q$it") }, page, totalPages, total))

    private fun TestScope.opened() = PublicQuizzesViewModel(AUTHOR, "flora_montana", repository).also { advanceUntilIdle() }

    private fun TestScope.nearEnd(viewModel: PublicQuizzesViewModel) {
        viewModel.onAction(PublicQuizzesAction.OnNearEnd)
        advanceUntilIdle()
    }

    private val PublicQuizzesViewModel.ids get() = state.value.quizzes.map { it.id }

    @Test
    fun theScreenOpensWithTheNameAndALoadingStateThenListsTheFirstPage() = runTest(dispatcher) {
        repository.quizPages[0] = page(1..12, page = 0, totalPages = 1, total = 12)
        val gate = CompletableDeferred<Unit>()
        repository.beforePage = { gate.await() }

        val viewModel = opened()
        assertEquals("flora_montana", viewModel.state.value.username)
        assertTrue(viewModel.state.value.isLoading)

        gate.complete(Unit)
        advanceUntilIdle()

        assertFalse(viewModel.state.value.isLoading)
        assertEquals((1..12).map { "q$it" }, viewModel.ids)
        assertEquals(listOf(AUTHOR to 0), repository.pageCalls)
    }

    @Test
    fun fortyFiveQuizzesAreListedInThreePagesAndNothingIsAskedAfterTheLast() = runTest(dispatcher) {
        repository.quizPages[0] = page(1..20, page = 0, totalPages = 3, total = 45)
        repository.quizPages[1] = page(21..40, page = 1, totalPages = 3, total = 45)
        repository.quizPages[2] = page(41..45, page = 2, totalPages = 3, total = 45)
        val viewModel = opened()

        viewModel.onAction(PublicQuizzesAction.OnNearEnd)
        assertTrue(viewModel.state.value.isLoadingNextPage)
        // The end stays in view while the page loads: one request only.
        nearEnd(viewModel)
        nearEnd(viewModel)
        nearEnd(viewModel)

        assertEquals((1..45).map { "q$it" }, viewModel.ids)
        assertFalse(viewModel.state.value.isLoadingNextPage)
        assertEquals(listOf(AUTHOR to 0, AUTHOR to 1, AUTHOR to 2), repository.pageCalls)
    }

    @Test
    fun aNextPageThatFailsKeepsTheQuizzesListedAndRetryLoadsIt() = runTest(dispatcher) {
        repository.quizPages[0] = page(1..20, page = 0, totalPages = 2, total = 25)
        val viewModel = opened()

        nearEnd(viewModel)

        assertTrue(viewModel.state.value.hasNextPageFailed)
        assertNull(viewModel.state.value.failure)
        assertEquals(20, viewModel.ids.size)

        // The end of the list is still in view: nothing is asked until the user retries.
        nearEnd(viewModel)
        assertEquals(listOf(AUTHOR to 0, AUTHOR to 1), repository.pageCalls)

        repository.quizPages[1] = page(21..25, page = 1, totalPages = 2, total = 25)
        viewModel.onAction(PublicQuizzesAction.OnRetryNextPageClick)
        advanceUntilIdle()

        assertFalse(viewModel.state.value.hasNextPageFailed)
        assertEquals(25, viewModel.ids.size)
    }

    @Test
    fun aQuizShiftedToTheNextPageByANewOneIsListedOnce() = runTest(dispatcher) {
        repository.quizPages[0] = page(1..20, page = 0, totalPages = 2, total = 21)
        repository.quizPages[1] = page(20..21, page = 1, totalPages = 2, total = 22)
        val viewModel = opened()

        nearEnd(viewModel)

        assertEquals((1..21).map { "q$it" }, viewModel.ids)
    }

    @Test
    fun aFirstPageWithoutNetworkIsAConnectionFailureAndRetryLoadsIt() = runTest(dispatcher) {
        val viewModel = opened()

        assertEquals(LoadFailure.NO_CONNECTION, viewModel.state.value.failure)
        assertFalse(viewModel.state.value.isLoading)
        assertFalse(viewModel.state.value.hasNoQuiz)
        // A failed first page has no next one.
        nearEnd(viewModel)
        assertEquals(listOf(AUTHOR to 0), repository.pageCalls)

        repository.quizPages[0] = page(1..3, page = 0, totalPages = 1, total = 3)
        viewModel.onAction(PublicQuizzesAction.OnRetryClick)
        assertTrue(viewModel.state.value.isLoading)
        advanceUntilIdle()

        assertNull(viewModel.state.value.failure)
        assertEquals(listOf("q1", "q2", "q3"), viewModel.ids)
    }

    @Test
    fun aFirstPageRefusedByTheServerIsAnotherFailure() = runTest(dispatcher) {
        repository.quizPages[0] = Result.Error(DataError.Remote.SERVER)

        assertEquals(LoadFailure.OTHER, opened().state.value.failure)
    }

    @Test
    fun anAuthorWhoseLastPublicQuizIsGoneHasAnEmptyList() = runTest(dispatcher) {
        repository.quizPages[0] = page(IntRange.EMPTY, page = 0, totalPages = 0, total = 0)

        assertTrue(opened().state.value.hasNoQuiz)
    }

    @Test
    fun theCreditsAreThoseOfTheQuizzesListedThatShowAPhoto() = runTest(dispatcher) {
        repository.quizPages[0] = Result.Success(publicQuizPage(listOf(publicQuiz("a"), publicQuiz("b", photo = false))))

        assertEquals(listOf("Quiz a"), opened().state.value.photoCredits.map { it.title })
    }
}
