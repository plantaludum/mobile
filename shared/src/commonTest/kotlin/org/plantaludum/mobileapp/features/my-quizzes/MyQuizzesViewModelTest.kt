package org.plantaludum.mobileapp.features.`my-quizzes`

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
import org.plantaludum.mobileapp.core.domain.LoadFailure
import org.plantaludum.mobileapp.core.domain.Result
import org.plantaludum.mobileapp.core.ui.components.PhotoCredit
import org.plantaludum.mobileapp.features.`my-quizzes`.domain.MyQuizzesFilter
import org.plantaludum.mobileapp.features.`my-quizzes`.domain.QuizVisibility
import org.plantaludum.mobileapp.features.`my-quizzes`.presentation.MyQuizzesAction
import org.plantaludum.mobileapp.features.`my-quizzes`.presentation.MyQuizzesState
import org.plantaludum.mobileapp.features.`my-quizzes`.presentation.MyQuizzesViewModel
import org.plantaludum.mobileapp.features.`quiz-create`.FakeQuizDeleteRepository
import org.plantaludum.mobileapp.features.`quiz-create`.domain.QuizDeleteError
import org.plantaludum.mobileapp.features.`my-quizzes`.presentation.MyQuizzesEvent
import kotlinx.coroutines.flow.first
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class MyQuizzesViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    @BeforeTest
    fun setUp() = Dispatchers.setMain(dispatcher)

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private val repository = FakeMyQuizzesRepository()
    private val deletion = FakeQuizDeleteRepository()

    private val all = MyQuizzesFilter.ALL
    private val public = MyQuizzesFilter.PUBLIC
    private val private = MyQuizzesFilter.PRIVATE

    private fun quizzes(range: Iterable<Int>, visibility: QuizVisibility = QuizVisibility.PUBLIC) =
        range.map { myQuiz("q$it", visibility) }.toTypedArray()

    private fun TestScope.viewModel(): MyQuizzesViewModel = MyQuizzesViewModel(repository, deletion).also { advanceUntilIdle() }

    private fun TestScope.select(viewModel: MyQuizzesViewModel, filter: MyQuizzesFilter) {
        viewModel.onAction(MyQuizzesAction.OnFilterSelect(filter))
        advanceUntilIdle()
    }

    private val MyQuizzesViewModel.ids get() = state.value.quizzes.map { it.id }

    /** Holds back the answers of [filter] until the deferred returned is completed. */
    private fun hold(filter: MyQuizzesFilter): CompletableDeferred<Unit> {
        val gate = CompletableDeferred<Unit>()
        val before = repository.beforePage
        repository.beforePage = { asked, page ->
            before(asked, page)
            if (asked == filter) gate.await()
        }
        return gate
    }

    @Test
    fun theScreenOpensOnAllWithALoadingStateThenListsTheQuizzesAndTheirNumber() = runTest(dispatcher) {
        repository.answers[all to 0] = Result.Success(myQuizPage(*quizzes(1..4), total = 4))
        val gate = hold(all)

        val viewModel = MyQuizzesViewModel(repository, deletion)
        advanceUntilIdle()
        assertEquals(MyQuizzesState(), viewModel.state.value)
        assertTrue(viewModel.state.value.isLoading)

        gate.complete(Unit)
        advanceUntilIdle()

        val state = viewModel.state.value
        assertEquals(all, state.filter)
        assertEquals(4, state.total)
        assertEquals(listOf("q1", "q2", "q3", "q4"), viewModel.ids)
        assertFalse(state.isLoading)
        assertFalse(state.hasNoQuiz)
        assertEquals(listOf(all to 0), repository.pageCalls)
    }

    @Test
    fun aFilterListsItsQuizzesFromTheTopAndKeepsTheNumberOfAll() = runTest(dispatcher) {
        repository.answers[all to 0] = Result.Success(myQuizPage(*quizzes(1..4), total = 4))
        repository.answers[private to 0] = Result.Success(myQuizPage(*quizzes(3..4, QuizVisibility.PRIVATE), total = 2))
        val viewModel = viewModel()

        select(viewModel, private)

        assertEquals(private, viewModel.state.value.filter)
        assertEquals(listOf("q3", "q4"), viewModel.ids)
        assertEquals(4, viewModel.state.value.total)
        // The number of "All" is known: it is not asked again.
        assertEquals(listOf(all to 0, private to 0), repository.pageCalls)

        select(viewModel, all)
        assertEquals(listOf("q1", "q2", "q3", "q4"), viewModel.ids)
    }

    @Test
    fun selectingTheSelectedFilterAsksNothing() = runTest(dispatcher) {
        repository.answers[all to 0] = Result.Success(myQuizPage(*quizzes(1..2)))
        val viewModel = viewModel()

        select(viewModel, all)

        assertEquals(listOf(all to 0), repository.pageCalls)
    }

    @Test
    fun aFilterWithoutAMatchKeepsTheFiltersAndIsNotTheEmptyState() = runTest(dispatcher) {
        repository.answers[all to 0] = Result.Success(myQuizPage(*quizzes(1..2, QuizVisibility.PRIVATE), total = 2))
        repository.answers[public to 0] = Result.Success(myQuizPage(total = 0))
        val viewModel = viewModel()

        select(viewModel, public)

        assertTrue(viewModel.state.value.hasNoMatch)
        assertFalse(viewModel.state.value.hasNoQuiz)
        assertEquals(2, viewModel.state.value.total)
    }

    @Test
    fun aUserWithoutAnyQuizSeesTheEmptyState() = runTest(dispatcher) {
        repository.answers[all to 0] = Result.Success(myQuizPage(total = 0))
        repository.answers[public to 0] = Result.Success(myQuizPage(total = 0))

        val viewModel = viewModel()

        assertTrue(viewModel.state.value.hasNoQuiz)
        assertFalse(viewModel.state.value.hasNoMatch)
        assertEquals(0, viewModel.state.value.total)

        // Under another filter too: there is no quiz of any visibility.
        select(viewModel, public)
        assertTrue(viewModel.state.value.hasNoQuiz)
    }

    @Test
    fun theNextPageIsAddedWhenTheListNearsItsEndAndTheLastPageAsksNoMore() = runTest(dispatcher) {
        repository.answers[all to 0] = Result.Success(myQuizPage(*quizzes(1..20), totalPages = 2, total = 25))
        repository.answers[all to 1] = Result.Success(myQuizPage(*quizzes(21..25), page = 1, totalPages = 2, total = 25))
        val viewModel = viewModel()

        viewModel.onAction(MyQuizzesAction.OnNearEnd)
        assertTrue(viewModel.state.value.isLoadingNextPage)
        // The end stays in view while the page loads: one request only.
        viewModel.onAction(MyQuizzesAction.OnNearEnd)
        advanceUntilIdle()

        assertEquals((1..25).map { "q$it" }, viewModel.ids)
        assertFalse(viewModel.state.value.isLoadingNextPage)

        viewModel.onAction(MyQuizzesAction.OnNearEnd)
        advanceUntilIdle()
        assertEquals(listOf(all to 0, all to 1), repository.pageCalls)
    }

    @Test
    fun aNextPageThatFailsKeepsTheQuizzesListedAndRetryLoadsIt() = runTest(dispatcher) {
        repository.answers[all to 0] = Result.Success(myQuizPage(*quizzes(1..20), totalPages = 2, total = 25))
        val viewModel = viewModel()

        viewModel.onAction(MyQuizzesAction.OnNearEnd)
        advanceUntilIdle()

        assertTrue(viewModel.state.value.hasNextPageFailed)
        assertNull(viewModel.state.value.failure)
        assertEquals(20, viewModel.ids.size)

        // The end of the list is still in view: nothing is asked until the user retries.
        viewModel.onAction(MyQuizzesAction.OnNearEnd)
        advanceUntilIdle()
        assertEquals(listOf(all to 0, all to 1), repository.pageCalls)

        repository.answers[all to 1] = Result.Success(myQuizPage(*quizzes(21..25), page = 1, totalPages = 2, total = 25))
        viewModel.onAction(MyQuizzesAction.OnRetryNextPageClick)
        advanceUntilIdle()

        assertFalse(viewModel.state.value.hasNextPageFailed)
        assertEquals(25, viewModel.ids.size)
    }

    @Test
    fun aQuizShiftedToTheNextPageByANewOneIsListedOnce() = runTest(dispatcher) {
        repository.answers[all to 0] = Result.Success(myQuizPage(*quizzes(1..20), totalPages = 2, total = 21))
        repository.answers[all to 1] = Result.Success(myQuizPage(*quizzes(20..21), page = 1, totalPages = 2, total = 22))
        val viewModel = viewModel()

        viewModel.onAction(MyQuizzesAction.OnNearEnd)
        advanceUntilIdle()

        assertEquals((1..21).map { "q$it" }, viewModel.ids)
    }

    @Test
    fun aFailedFirstPageIsWordedByItsKindKeepsTheFilterAndRetryLoadsIt() = runTest(dispatcher) {
        val viewModel = viewModel()
        assertEquals(LoadFailure.NO_CONNECTION, viewModel.state.value.failure)
        assertEquals(emptyList(), viewModel.ids)

        repository.answers[private to 0] = Result.Error(DataError.Remote.SERVER)
        select(viewModel, private)
        assertEquals(LoadFailure.OTHER, viewModel.state.value.failure)
        assertEquals(private, viewModel.state.value.filter)
        assertFalse(viewModel.state.value.hasNoQuiz || viewModel.state.value.hasNoMatch)

        repository.answers[private to 0] = Result.Success(myQuizPage(myQuiz("q1", QuizVisibility.PRIVATE)))
        repository.answers[all to 0] = Result.Success(myQuizPage(*quizzes(1..3), total = 3))
        viewModel.onAction(MyQuizzesAction.OnRetryClick)
        advanceUntilIdle()

        assertNull(viewModel.state.value.failure)
        assertEquals(listOf("q1"), viewModel.ids)
        // The number of "All" was never read: the retry under a filter asks for it too.
        assertEquals(3, viewModel.state.value.total)
    }

    @Test
    fun theLateAnswerOfAFormerFilterIsIgnored() = runTest(dispatcher) {
        repository.answers[all to 0] = Result.Success(myQuizPage(*quizzes(1..4), total = 4))
        repository.answers[private to 0] = Result.Success(myQuizPage(myQuiz("private", QuizVisibility.PRIVATE)))
        repository.answers[public to 0] = Result.Success(myQuizPage(myQuiz("public")))
        val viewModel = viewModel()
        val privateAnswer = hold(private)

        select(viewModel, private)
        select(viewModel, public)
        assertEquals(listOf("public"), viewModel.ids)

        privateAnswer.complete(Unit)
        advanceUntilIdle()

        assertEquals(public, viewModel.state.value.filter)
        assertEquals(listOf("public"), viewModel.ids)
        assertFalse(viewModel.state.value.isLoading)
    }

    @Test
    fun afterACreationTheFirstPageAndTheNumberOfAllAreReadAgainUnderTheSameFilter() = runTest(dispatcher) {
        repository.answers[all to 0] = Result.Success(myQuizPage(*quizzes(1..4), total = 4))
        repository.answers[private to 0] = Result.Success(myQuizPage(myQuiz("q4", QuizVisibility.PRIVATE)))
        val viewModel = viewModel()
        select(viewModel, private)

        repository.answers[all to 0] = Result.Success(myQuizPage(*quizzes(0..4), total = 5))
        repository.answers[private to 0] = Result.Success(myQuizPage(myQuiz("q0", QuizVisibility.PRIVATE), myQuiz("q4", QuizVisibility.PRIVATE)))
        viewModel.onAction(MyQuizzesAction.OnQuizzesChanged)
        advanceUntilIdle()

        assertEquals(private, viewModel.state.value.filter)
        assertEquals(listOf("q0", "q4"), viewModel.ids)
        assertEquals(5, viewModel.state.value.total)

        select(viewModel, all)
        assertEquals("q0", viewModel.ids.first())
    }

    @Test
    fun theCreditsListThePhotosShownUnderTheNameOfTheirQuiz() = runTest(dispatcher) {
        repository.answers[all to 0] = Result.Success(myQuizPage(myQuiz("q1"), myQuiz("q2", photo = null)))

        assertEquals(listOf(PhotoCredit("Quiz q1", "Alex — CC BY")), viewModel().state.value.photoCredits)
    }

    // --- Connection restored ---

    private val connection = FakeConnectionRestored()

    private fun TestScope.restorable(): MyQuizzesViewModel = MyQuizzesViewModel(repository, deletion, connection).also { advanceUntilIdle() }

    @Test
    fun aFailedFirstPageIsRequestedAgainWhenTheConnectionIsRestored() = runTest(dispatcher) {
        val viewModel = restorable()
        assertEquals(LoadFailure.NO_CONNECTION, viewModel.state.value.failure)

        repository.answers[all to 0] = Result.Success(myQuizPage(*quizzes(1..2)))
        connection.restore()
        advanceUntilIdle()

        assertEquals(listOf(all to 0, all to 0), repository.pageCalls)
        assertEquals(listOf("q1", "q2"), viewModel.ids)
    }

    @Test
    fun aFailedNextPageIsTheOnlyPageRequestedWhenTheConnectionIsRestored() = runTest(dispatcher) {
        repository.answers[all to 0] = Result.Success(myQuizPage(*quizzes(1..2), totalPages = 2, total = 3))
        val viewModel = restorable()
        viewModel.onAction(MyQuizzesAction.OnNearEnd)
        advanceUntilIdle()
        assertTrue(viewModel.state.value.hasNextPageFailed)

        repository.answers[all to 1] = Result.Success(myQuizPage(*quizzes(3..3), page = 1, totalPages = 2, total = 3))
        connection.restore()
        advanceUntilIdle()

        assertEquals(listOf(all to 0, all to 1, all to 1), repository.pageCalls)
        assertEquals(listOf("q1", "q2", "q3"), viewModel.ids)
    }

    @Test
    fun aListReceivedFromTheServerDoesNotChangeWhenTheConnectionIsRestored() = runTest(dispatcher) {
        repository.answers[all to 0] = Result.Success(myQuizPage(*quizzes(1..2)))
        val viewModel = restorable()
        val before = viewModel.state.value

        connection.restore()
        advanceUntilIdle()

        assertEquals(listOf(all to 0), repository.pageCalls)
        assertEquals(before, viewModel.state.value)
    }

    // --- Deletion ---

    private fun TestScope.delete(viewModel: MyQuizzesViewModel, id: String) {
        viewModel.onAction(MyQuizzesAction.OnDeleteClick(viewModel.state.value.quizzes.first { it.id == id }))
        viewModel.onAction(MyQuizzesAction.OnDeleteConfirmed)
        advanceUntilIdle()
    }

    @Test
    fun aSwipeToDeleteOnlyAsksAndACancelKeepsTheRow() = runTest(dispatcher) {
        repository.answers[all to 0] = Result.Success(myQuizPage(*quizzes(1..3)))
        val viewModel = viewModel()

        viewModel.onAction(MyQuizzesAction.OnDeleteClick(myQuiz("q2")))
        assertEquals("Quiz q2", viewModel.state.value.deletion?.quizName)
        viewModel.onAction(MyQuizzesAction.OnDeleteDismissed)
        advanceUntilIdle()

        assertNull(viewModel.state.value.deletion)
        assertEquals(listOf("q1", "q2", "q3"), viewModel.ids)
        assertTrue(deletion.deleted.isEmpty())
    }

    @Test
    fun aDeletedRowLeavesTheListWithoutAReload() = runTest(dispatcher) {
        repository.answers[all to 0] = Result.Success(myQuizPage(*quizzes(1..5)))
        repository.answers[public to 0] = Result.Success(myQuizPage(*quizzes(1..3)))
        val viewModel = viewModel()
        select(viewModel, public)
        val requests = repository.pageCalls.size

        delete(viewModel, "q2")

        val state = viewModel.state.value
        assertEquals(listOf("q1", "q3"), viewModel.ids)
        assertEquals(4, state.total)
        assertEquals(public, state.filter)
        assertNull(state.deletion)
        assertEquals(requests, repository.pageCalls.size)
        assertEquals(MyQuizzesEvent.ShowQuizDeleted("Quiz q2"), viewModel.events.first())
    }

    @Test
    fun theLastQuizDeletedGivesTheEmptyState() = runTest(dispatcher) {
        repository.answers[all to 0] = Result.Success(myQuizPage(myQuiz("q1")))
        val viewModel = viewModel()

        delete(viewModel, "q1")

        assertTrue(viewModel.state.value.hasNoQuiz)
        assertEquals(0, viewModel.state.value.total)
    }

    @Test
    fun theDialogIsLockedAndASecondTapSendsNothingWhileTheDeletionRuns() = runTest(dispatcher) {
        repository.answers[all to 0] = Result.Success(myQuizPage(*quizzes(1..2)))
        val viewModel = viewModel()
        deletion.gate = CompletableDeferred()

        delete(viewModel, "q1")
        viewModel.onAction(MyQuizzesAction.OnDeleteConfirmed)
        viewModel.onAction(MyQuizzesAction.OnDeleteDismissed)
        advanceUntilIdle()

        assertEquals(true, viewModel.state.value.deletion?.isDeleting)
        assertEquals(listOf("q1"), deletion.deleted)
    }

    @Test
    fun aFailedDeletionKeepsTheRowAndSaysWhy() = runTest(dispatcher) {
        repository.answers[all to 0] = Result.Success(myQuizPage(*quizzes(1..2)))
        deletion.answer = Result.Error(QuizDeleteError.NO_CONNECTION)
        val viewModel = viewModel()

        delete(viewModel, "q1")

        assertEquals(QuizDeleteError.NO_CONNECTION, viewModel.state.value.deletion?.error)
        assertEquals(listOf("q1", "q2"), viewModel.ids)
        assertEquals(2, viewModel.state.value.total)
    }

    @Test
    fun noQuizIsSkippedByTheNextPageAfterADeletion() = runTest(dispatcher) {
        repository.answers[all to 0] = Result.Success(myQuizPage(*quizzes(1..20), totalPages = 2, total = 25))
        val viewModel = viewModel()
        delete(viewModel, "q3")
        // The server now holds q21 at the end of its first page.
        repository.answers[all to 0] = Result.Success(myQuizPage(*quizzes((1..2) + (4..21)), totalPages = 2, total = 24))
        repository.answers[all to 1] = Result.Success(myQuizPage(*quizzes(22..25), page = 1, totalPages = 2, total = 24))

        viewModel.onAction(MyQuizzesAction.OnNearEnd)
        advanceUntilIdle()
        viewModel.onAction(MyQuizzesAction.OnNearEnd)
        advanceUntilIdle()

        assertEquals(((1..2) + (4..25)).map { "q$it" }, viewModel.ids)
    }

    @Test
    fun aQuizDeletedFromItsDetailIsNamedAndTheListIsLoadedAgain() = runTest(dispatcher) {
        repository.answers[all to 0] = Result.Success(myQuizPage(*quizzes(1..5)))
        val viewModel = viewModel()
        repository.answers[all to 0] = Result.Success(myQuizPage(*quizzes(2..5)))

        viewModel.onAction(MyQuizzesAction.OnQuizzesChanged)
        viewModel.onAction(MyQuizzesAction.OnQuizDeletedFromDetail("Quiz q1"))
        advanceUntilIdle()

        assertEquals(4, viewModel.state.value.total)
        assertEquals(listOf("q2", "q3", "q4", "q5"), viewModel.ids)
        assertEquals(MyQuizzesEvent.ShowQuizDeleted("Quiz q1"), viewModel.events.first())
    }

    @Test
    fun aQuizMadePrivateLeavesThePublicFilterAfterTheEdit() = runTest(dispatcher) {
        repository.answers[all to 0] = Result.Success(myQuizPage(*quizzes(1..3)))
        repository.answers[public to 0] = Result.Success(myQuizPage(*quizzes(1..3)))
        val viewModel = viewModel()
        select(viewModel, public)
        repository.answers[public to 0] = Result.Success(myQuizPage(*quizzes(2..3)))

        viewModel.onAction(MyQuizzesAction.OnQuizzesChanged)
        advanceUntilIdle()

        assertEquals(public, viewModel.state.value.filter)
        assertEquals(listOf("q2", "q3"), viewModel.ids)
        assertEquals(3, viewModel.state.value.total)
    }
}
