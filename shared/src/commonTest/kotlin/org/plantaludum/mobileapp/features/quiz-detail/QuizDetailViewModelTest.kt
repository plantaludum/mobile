package org.plantaludum.mobileapp.features.`quiz-detail`

import kotlinx.coroutines.launch
import org.plantaludum.mobileapp.core.network.FakeConnectionRestored
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeoutOrNull
import org.plantaludum.mobileapp.core.domain.DataError
import org.plantaludum.mobileapp.features.`quiz-detail`.domain.ObservationsAvailability.PENDING
import org.plantaludum.mobileapp.features.`quiz-detail`.domain.ObservationsAvailability.READY
import org.plantaludum.mobileapp.features.`quiz-detail`.domain.ObservationsAvailability.UNAVAILABLE
import org.plantaludum.mobileapp.features.`quiz-detail`.domain.QuizDetailResult
import org.plantaludum.mobileapp.features.`quiz-detail`.presentation.QuizDetailAction
import org.plantaludum.mobileapp.features.`quiz-detail`.presentation.QuizDetailEvent
import org.plantaludum.mobileapp.features.`quiz-detail`.presentation.QuizDetailState
import org.plantaludum.mobileapp.features.`quiz-detail`.presentation.QuizDetailViewModel
import org.plantaludum.mobileapp.features.favorites.FakeFavoriteRepository
import org.plantaludum.mobileapp.features.favorites.quiz
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class QuizDetailViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    @BeforeTest
    fun setUp() = Dispatchers.setMain(dispatcher)

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private fun viewModel(repository: FakeQuizDetailRepository, favorites: FakeFavoriteRepository = FakeFavoriteRepository()) =
        QuizDetailViewModel("q1", repository, favorites)

    private fun loaded(vararg availability: org.plantaludum.mobileapp.features.`quiz-detail`.domain.ObservationsAvailability) =
        QuizDetailResult.Loaded(quizDetail("q1", *availability))

    private val QuizDetailViewModel.content get() = state.value as QuizDetailState.Content

    @Test
    fun loadsTheDetailWithoutRetryWhenNothingIsPending() = runTest(dispatcher) {
        val repository = FakeQuizDetailRepository(loaded(READY, UNAVAILABLE))
        val viewModel = viewModel(repository)

        advanceUntilIdle()

        assertEquals(listOf(READY, UNAVAILABLE), viewModel.content.displayedSpecies.map { it.availability })
        assertEquals(1, repository.loads)
    }

    @Test
    fun pendingSpeciesAreLoadedAgainThreeTimesThreeSecondsApartThenShownUnavailable() = runTest(dispatcher) {
        val repository = FakeQuizDetailRepository(loaded(READY, PENDING))
        val viewModel = viewModel(repository)

        runCurrent()
        assertEquals(1, repository.loads)
        advanceTimeBy(2_999); runCurrent()
        assertEquals(1, repository.loads)
        advanceTimeBy(1); runCurrent()
        assertEquals(2, repository.loads)
        advanceUntilIdle()

        assertEquals(4, repository.loads)
        assertEquals(listOf(READY, UNAVAILABLE), viewModel.content.displayedSpecies.map { it.availability })
    }

    @Test
    fun retriesStopAsSoonAsNothingIsPending() = runTest(dispatcher) {
        val repository = FakeQuizDetailRepository(loaded(PENDING), loaded(READY))
        val viewModel = viewModel(repository)

        advanceUntilIdle()

        assertEquals(2, repository.loads)
        assertEquals(listOf(READY), viewModel.content.displayedSpecies.map { it.availability })
    }

    @Test
    fun aFailedRetryKeepsTheShownDetailAndStops() = runTest(dispatcher) {
        val repository = FakeQuizDetailRepository(loaded(READY, PENDING), QuizDetailResult.Error(DataError.Remote.NO_INTERNET))
        val viewModel = viewModel(repository)

        advanceUntilIdle()

        assertEquals(2, repository.loads)
        assertEquals("q1", viewModel.content.detail.id)
        assertEquals(UNAVAILABLE, viewModel.content.displayedSpecies[1].availability)
    }

    @Test
    fun leavingTheScreenStopsTheRetries() = runTest(dispatcher) {
        val repository = FakeQuizDetailRepository(loaded(PENDING))
        val viewModel = viewModel(repository)
        runCurrent()

        viewModel.viewModelScope.coroutineContext[kotlinx.coroutines.Job]!!.cancel()
        advanceUntilIdle()

        assertEquals(1, repository.loads)
    }

    @Test
    fun notFoundAndErrorsAreDistinctStatesAndRetryStartsOver() = runTest(dispatcher) {
        val notFound = viewModel(FakeQuizDetailRepository(QuizDetailResult.NotFound))
        advanceUntilIdle()
        assertIs<QuizDetailState.NotFound>(notFound.state.value)

        val repository = FakeQuizDetailRepository(QuizDetailResult.Error(DataError.Remote.SERVER), loaded(READY))
        val failing = viewModel(repository)
        advanceUntilIdle()
        assertEquals(QuizDetailState.Error(DataError.Remote.SERVER), failing.state.value)

        failing.onAction(QuizDetailAction.OnRetry)
        advanceUntilIdle()
        assertIs<QuizDetailState.Content>(failing.state.value)
    }

    @Test
    fun theHeartFollowsTheSharedStoreAndTogglesTheDerivedQuiz() = runTest(dispatcher) {
        val favorites = FakeFavoriteRepository(initial = setOf("q1"))
        val viewModel = viewModel(FakeQuizDetailRepository(loaded(READY)), favorites)
        advanceUntilIdle()
        assertTrue(viewModel.content.isFavorite)

        viewModel.onAction(QuizDetailAction.OnToggleFavorite)
        advanceUntilIdle()

        assertEquals(listOf("q1"), favorites.toggled)
        assertEquals(false, viewModel.content.isFavorite)
    }

    @Test
    fun anOfflineFavoriteShowsItsSnapshot() = runTest(dispatcher) {
        val viewModel = viewModel(FakeQuizDetailRepository(QuizDetailResult.OfflineSnapshot(quiz("q1"))), FakeFavoriteRepository(setOf("q1")))
        advanceUntilIdle()
        assertEquals(QuizDetailState.Snapshot(quiz("q1"), isFavorite = true), viewModel.state.value)
    }

    @Test
    fun playOpensTheGameSettingsOnAQuizLoadedFromTheApi() = runTest(dispatcher) {
        val viewModel = viewModel(FakeQuizDetailRepository(loaded(READY)))
        advanceUntilIdle()

        viewModel.onAction(QuizDetailAction.OnPlayClick)
        advanceUntilIdle()

        assertEquals(QuizDetailEvent.OpenGameSettings, viewModel.events.first())
    }

    @Test
    fun playOnAnOfflineFavoriteAsksForAConnectionAndOpensNoSettings() = runTest(dispatcher) {
        val viewModel = viewModel(FakeQuizDetailRepository(QuizDetailResult.OfflineSnapshot(quiz("q1"))), FakeFavoriteRepository(setOf("q1")))
        advanceUntilIdle()

        viewModel.onAction(QuizDetailAction.OnPlayClick)
        advanceUntilIdle()

        assertEquals(QuizDetailEvent.ShowConnectionNeeded, viewModel.events.first())
        assertEquals(QuizDetailState.Snapshot(quiz("q1"), isFavorite = true), viewModel.state.value)
    }

    @Test
    fun playDoesNothingWhileNoQuizIsShown() = runTest(dispatcher) {
        val viewModel = viewModel(FakeQuizDetailRepository(QuizDetailResult.NotFound))
        advanceUntilIdle()

        viewModel.onAction(QuizDetailAction.OnPlayClick)
        advanceUntilIdle()

        assertNull(withTimeoutOrNull(1_000) { viewModel.events.first() })
    }

    /** A detail request that stays in flight until the test lets it answer. */
    private class GatedRepository(private val answer: QuizDetailResult) : org.plantaludum.mobileapp.features.`quiz-detail`.domain.QuizDetailRepository {
        val gate = kotlinx.coroutines.CompletableDeferred<Unit>()
        override suspend fun load(quizId: String): QuizDetailResult {
            gate.await()
            return answer
        }
    }

    @Test
    fun aFavoriteThatTheStoreReportsDuringTheRequestIsShownLiked() = runTest(dispatcher) {
        // Gate 3: the heart showed "not liked" for a liked quiz because the store emitted while the
        // detail was loading.
        val favorites = FakeFavoriteRepository()
        val repository = GatedRepository(loaded(READY))
        val viewModel = QuizDetailViewModel("q1", repository, favorites)
        runCurrent()

        favorites.toggle(quiz("q1"))
        runCurrent()
        repository.gate.complete(Unit)
        advanceUntilIdle()

        assertTrue(viewModel.content.isFavorite)
    }

    @Test
    fun theHeartFollowsTheStoreAfterTheDetailIsShown() = runTest(dispatcher) {
        val favorites = FakeFavoriteRepository()
        val viewModel = viewModel(FakeQuizDetailRepository(loaded(READY)), favorites)
        advanceUntilIdle()
        assertEquals(false, viewModel.content.isFavorite)

        favorites.toggle(quiz("q1"))
        advanceUntilIdle()

        assertTrue(viewModel.content.isFavorite)
    }

    // --- Connection restored ---

    private val connection = FakeConnectionRestored()

    private fun restorable(repository: FakeQuizDetailRepository) = QuizDetailViewModel("q1", repository, FakeFavoriteRepository(), connection)

    @Test
    fun theSavedDetailIsReplacedByTheFullOneWhenTheConnectionIsRestored() = runTest(dispatcher) {
        val repository = FakeQuizDetailRepository(QuizDetailResult.OfflineSnapshot(quiz("q1")), loaded(READY))
        val viewModel = restorable(repository)
        advanceUntilIdle()
        assertIs<QuizDetailState.Snapshot>(viewModel.state.value)

        connection.restore()
        advanceUntilIdle()

        assertEquals(2, repository.loads)
        assertEquals("q1", viewModel.content.detail.id)
    }

    @Test
    fun aReloadThatFailsKeepsTheSavedDetailOnScreenAllAlong() = runTest(dispatcher) {
        val repository = FakeQuizDetailRepository(
            QuizDetailResult.OfflineSnapshot(quiz("q1")),
            QuizDetailResult.Error(DataError.Remote.NO_INTERNET),
        )
        val viewModel = restorable(repository)
        advanceUntilIdle()
        val seen = mutableListOf<QuizDetailState>()
        backgroundScope.launch { viewModel.state.collect { seen += it } }

        connection.restore()
        advanceUntilIdle()

        assertEquals(2, repository.loads)
        assertEquals(1, seen.size)
        assertIs<QuizDetailState.Snapshot>(seen.single())
    }

    @Test
    fun theErrorStateLoadsTheDetailWhenTheConnectionIsRestored() = runTest(dispatcher) {
        val repository = FakeQuizDetailRepository(QuizDetailResult.Error(DataError.Remote.NO_INTERNET), loaded(READY))
        val viewModel = restorable(repository)
        advanceUntilIdle()
        assertIs<QuizDetailState.Error>(viewModel.state.value)

        connection.restore()
        advanceUntilIdle()

        assertEquals(2, repository.loads)
        assertEquals("q1", viewModel.content.detail.id)
    }

    @Test
    fun aQuizThatIsNoLongerAvailableIsNotLoadedAgain() = runTest(dispatcher) {
        val repository = FakeQuizDetailRepository(QuizDetailResult.NotFound)
        val viewModel = restorable(repository)
        advanceUntilIdle()

        connection.restore()
        advanceUntilIdle()

        assertEquals(1, repository.loads)
        assertEquals(QuizDetailState.NotFound, viewModel.state.value)
    }

    @Test
    fun aDetailReceivedFromTheServerIsNotLoadedAgain() = runTest(dispatcher) {
        val repository = FakeQuizDetailRepository(loaded(READY))
        val viewModel = restorable(repository)
        advanceUntilIdle()

        connection.restore()
        advanceUntilIdle()

        assertEquals(1, repository.loads)
    }
}
