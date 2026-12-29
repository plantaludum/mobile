package org.plantaludum.mobileapp.features.`species-select`

import org.plantaludum.mobileapp.core.network.FakeConnectionRestored
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.plantaludum.mobileapp.core.domain.Result
import org.plantaludum.mobileapp.core.preferences.Appearance
import org.plantaludum.mobileapp.core.preferences.PlantNameDisplay
import org.plantaludum.mobileapp.core.preferences.UserPreferences
import org.plantaludum.mobileapp.features.`species-select`.domain.MediaUi
import org.plantaludum.mobileapp.features.`species-select`.domain.PreviewStatus
import org.plantaludum.mobileapp.features.`species-select`.domain.SpeciesPreview
import org.plantaludum.mobileapp.features.`species-select`.domain.SPECIES_DEBOUNCE_MILLIS
import org.plantaludum.mobileapp.features.`species-select`.domain.SpeciesCandidate
import org.plantaludum.mobileapp.features.`species-select`.domain.SpeciesPage
import org.plantaludum.mobileapp.features.`species-select`.domain.SpeciesSearchError
import org.plantaludum.mobileapp.features.`species-select`.domain.SpeciesSearchRepository
import org.plantaludum.mobileapp.features.`species-select`.presentation.SpeciesSelectAction
import org.plantaludum.mobileapp.features.`species-select`.presentation.SpeciesSelectEvent
import org.plantaludum.mobileapp.features.`species-select`.presentation.SpeciesSelectViewModel
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

private fun candidate(id: String) = SpeciesCandidate(id, "Species $id L.", "Espèce $id", photo = null)

private fun photo(id: String) = MediaUi("https://example.org/$id.jpg", "Jane", "CC_BY")

private fun pending(id: String) = candidate(id).copy(previewStatus = PreviewStatus.PENDING)

private fun ready(id: String) = SpeciesPreview(id, PreviewStatus.READY, photo(id))

private class FakeUserPreferences(show: Boolean = true) : UserPreferences {
    private val value = MutableStateFlow(show)
    override val showSpeciesPhotos: Flow<Boolean> = value
    override suspend fun setShowSpeciesPhotos(show: Boolean) {
        value.value = show
    }
    override val lastGameSettings: Flow<String?> = MutableStateFlow(null)
    override suspend fun setLastGameSettings(settings: String) = Unit
    override val appearance: Flow<Appearance> = MutableStateFlow(Appearance.System)
    override suspend fun setAppearance(appearance: Appearance) = Unit
    override val plantNameDisplay: Flow<PlantNameDisplay> = MutableStateFlow(PlantNameDisplay.BOTH)
    override suspend fun setPlantNameDisplay(display: PlantNameDisplay) = Unit
}

/** Pages of 5 over [catalogue]; [answers] overrides the answer of a given page. */
private class FakeSpeciesSearchRepository(
    private val catalogue: List<SpeciesCandidate> = (1..12).map { candidate("$it") },
) : SpeciesSearchRepository {
    data class Call(val term: String, val excluded: List<String>, val page: Int, val includePreview: Boolean = true)

    val previewCalls = mutableListOf<List<String>>()

    /** Answer of the next preview calls, in order; when empty, every asked id stays pending. */
    val previewAnswers = ArrayDeque<Result<List<SpeciesPreview>, SpeciesSearchError>>()

    override suspend fun previews(taxonIds: List<String>): Result<List<SpeciesPreview>, SpeciesSearchError> {
        previewCalls += taxonIds
        return previewAnswers.removeFirstOrNull()
            ?: Result.Success(taxonIds.map { SpeciesPreview(it, PreviewStatus.PENDING, null) })
    }

    val calls = mutableListOf<Call>()
    val answers = mutableMapOf<Int, Result<SpeciesPage, SpeciesSearchError>>()

    /** When set for a term, the call waits for it, so that a test can type during the request. */
    val gates = mutableMapOf<String, CompletableDeferred<Unit>>()

    override suspend fun search(
        term: String,
        excludeTaxonIds: List<String>,
        page: Int,
        includePreview: Boolean,
    ): Result<SpeciesPage, SpeciesSearchError> {
        calls += Call(term, excludeTaxonIds, page, includePreview)
        gates[term]?.await()
        answers[page]?.let { return it }
        val items = catalogue.drop(page * 5).take(5)
        return Result.Success(SpeciesPage(items, page, catalogue.size.toLong(), hasMore = (page + 1) * 5 < catalogue.size))
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class SpeciesSelectViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    @BeforeTest
    fun setUp() = Dispatchers.setMain(dispatcher)

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private fun viewModel(
        repository: FakeSpeciesSearchRepository = FakeSpeciesSearchRepository(),
        excluded: List<String> = listOf("90", "91"),
        remainingSlots: Int = 6,
        preferences: UserPreferences = FakeUserPreferences(),
    ) = SpeciesSelectViewModel(repository, preferences, excluded, remainingSlots)

    private fun TestScope.type(viewModel: SpeciesSelectViewModel, query: String) {
        viewModel.onAction(SpeciesSelectAction.OnQueryChange(query))
        advanceUntilIdle()
    }

    @Test
    fun theScreenOpensEmptyWithNothingSelected() {
        val state = viewModel().state.value

        assertNull(state.term)
        assertTrue(state.results.isEmpty())
        assertTrue(state.selected.isEmpty())
        assertFalse(state.canConfirm)
        assertEquals(6, state.remainingSlots)
    }

    @Test
    fun belowTwoCharactersNothingIsRequested() = runTest(dispatcher) {
        val repository = FakeSpeciesSearchRepository()
        val viewModel = viewModel(repository)

        type(viewModel, "p")
        type(viewModel, "  p  ")

        assertTrue(repository.calls.isEmpty())
        assertNull(viewModel.state.value.term)
    }

    @Test
    fun oneRequestPerTypingPause() = runTest(dispatcher) {
        val repository = FakeSpeciesSearchRepository()
        val viewModel = viewModel(repository)

        viewModel.onAction(SpeciesSelectAction.OnQueryChange("pa"))
        advanceTimeBy(SPECIES_DEBOUNCE_MILLIS / 2)
        viewModel.onAction(SpeciesSelectAction.OnQueryChange("pap"))
        advanceTimeBy(SPECIES_DEBOUNCE_MILLIS / 2)
        assertTrue(repository.calls.isEmpty())
        advanceUntilIdle()

        assertEquals(listOf(FakeSpeciesSearchRepository.Call("pap", listOf("90", "91"), 0)), repository.calls)
        assertEquals(5, viewModel.state.value.results.size)
    }

    @Test
    fun spacesAroundTheSameTermSendNoNewRequest() = runTest(dispatcher) {
        val repository = FakeSpeciesSearchRepository()
        val viewModel = viewModel(repository)

        type(viewModel, "pavot")
        type(viewModel, "pavot  ")

        assertEquals(1, repository.calls.size)
    }

    /**
     * The first keystroke cancels the request in flight, so only a new search can end its loading
     * state. Undoing that keystroke inside the debounce must therefore search again.
     */
    @Test
    fun anEditUndoneDuringASearchStillEndsTheLoading() = runTest(dispatcher) {
        val repository = FakeSpeciesSearchRepository().apply { gates["pa"] = CompletableDeferred() }
        val viewModel = viewModel(repository)

        viewModel.onAction(SpeciesSelectAction.OnQueryChange("pa"))
        advanceTimeBy(SPECIES_DEBOUNCE_MILLIS)
        runCurrent()
        assertTrue(viewModel.state.value.isLoading)

        viewModel.onAction(SpeciesSelectAction.OnQueryChange("pap"))
        advanceTimeBy(SPECIES_DEBOUNCE_MILLIS / 2)
        viewModel.onAction(SpeciesSelectAction.OnQueryChange("pa"))
        repository.gates.getValue("pa").complete(Unit)
        advanceUntilIdle()

        assertFalse(viewModel.state.value.isLoading)
    }

    @Test
    fun aLateAnswerForAnOldTermIsIgnored() = runTest(dispatcher) {
        val repository = FakeSpeciesSearchRepository().apply { gates["old"] = CompletableDeferred() }
        val viewModel = viewModel(repository)

        type(viewModel, "old")
        type(viewModel, "new")
        repository.gates.getValue("old").complete(Unit)
        advanceUntilIdle()

        assertEquals("new", viewModel.state.value.term)
        assertEquals(listOf("old", "new"), repository.calls.map { it.term })
    }

    @Test
    fun loadMoreAppendsTheNextPageUntilTheEndAndKeepsTheExclusion() = runTest(dispatcher) {
        val repository = FakeSpeciesSearchRepository()
        val viewModel = viewModel(repository)

        type(viewModel, "pa")
        viewModel.onAction(SpeciesSelectAction.OnLoadMore)
        advanceUntilIdle()
        viewModel.onAction(SpeciesSelectAction.OnLoadMore)
        advanceUntilIdle()

        val state = viewModel.state.value
        assertEquals((1..12).map { "$it" }, state.results.map { it.taxonId })
        assertFalse(state.hasMore)
        assertEquals(listOf(0, 1, 2), repository.calls.map { it.page })
        assertTrue(repository.calls.all { it.excluded == listOf("90", "91") })

        viewModel.onAction(SpeciesSelectAction.OnLoadMore)
        advanceUntilIdle()
        assertEquals(3, repository.calls.size)
    }

    @Test
    fun aFailingNextPageKeepsTheResultsAndCanBeRetried() = runTest(dispatcher) {
        val repository = FakeSpeciesSearchRepository().apply { answers[1] = Result.Error(SpeciesSearchError.Network) }
        val viewModel = viewModel(repository)

        type(viewModel, "pa")
        viewModel.onAction(SpeciesSelectAction.OnLoadMore)
        advanceUntilIdle()

        assertEquals(5, viewModel.state.value.results.size)
        assertTrue(viewModel.state.value.loadMoreError)
        assertNull(viewModel.state.value.error)

        repository.answers.remove(1)
        viewModel.onAction(SpeciesSelectAction.OnRetry)
        advanceUntilIdle()

        assertEquals(10, viewModel.state.value.results.size)
        assertFalse(viewModel.state.value.loadMoreError)
    }

    @Test
    fun aDuplicateAcrossPagesIsShownOnce() = runTest(dispatcher) {
        val repository = FakeSpeciesSearchRepository().apply {
            answers[1] = Result.Success(SpeciesPage(listOf(candidate("5"), candidate("6")), 1, 7, hasMore = false))
        }
        val viewModel = viewModel(repository)

        type(viewModel, "pa")
        viewModel.onAction(SpeciesSelectAction.OnLoadMore)
        advanceUntilIdle()

        assertEquals(listOf("1", "2", "3", "4", "5", "6"), viewModel.state.value.results.map { it.taxonId })
    }

    @Test
    fun toggleSelectsInOrderAndUnselects() = runTest(dispatcher) {
        val viewModel = viewModel()
        type(viewModel, "pa")

        viewModel.onAction(SpeciesSelectAction.OnToggle(candidate("3")))
        viewModel.onAction(SpeciesSelectAction.OnToggle(candidate("1")))
        viewModel.onAction(SpeciesSelectAction.OnToggle(candidate("2")))
        viewModel.onAction(SpeciesSelectAction.OnToggle(candidate("1")))

        assertEquals(listOf("3", "2"), viewModel.state.value.selected.map { it.taxonId })
    }

    @Test
    fun theRemainingSlotsCapTheSelection() = runTest(dispatcher) {
        val viewModel = viewModel(remainingSlots = 2)
        type(viewModel, "pa")

        viewModel.onAction(SpeciesSelectAction.OnToggle(candidate("1")))
        viewModel.onAction(SpeciesSelectAction.OnToggle(candidate("2")))
        viewModel.onAction(SpeciesSelectAction.OnToggle(candidate("3")))

        val state = viewModel.state.value
        assertEquals(listOf("1", "2"), state.selected.map { it.taxonId })
        assertTrue(state.isAtCapacity)
        assertFalse(state.isSelectable(candidate("3")))
        assertTrue(state.isSelectable(candidate("1")))

        viewModel.onAction(SpeciesSelectAction.OnToggle(candidate("1")))
        assertFalse(viewModel.state.value.isAtCapacity)
    }

    @Test
    fun theSelectionSurvivesAFailureAndANewSearch() = runTest(dispatcher) {
        val repository = FakeSpeciesSearchRepository()
        val viewModel = viewModel(repository)
        type(viewModel, "pa")
        viewModel.onAction(SpeciesSelectAction.OnToggle(candidate("2")))

        repository.answers[0] = Result.Error(SpeciesSearchError.Server)
        type(viewModel, "papaver")
        assertEquals(SpeciesSearchError.Server, viewModel.state.value.error)
        repository.answers.remove(0)
        type(viewModel, "bellis")

        assertEquals(listOf("2"), viewModel.state.value.selected.map { it.taxonId })
        assertTrue("2" in viewModel.state.value.selectedIds)
    }

    @Test
    fun anExpiredSessionIsAnErrorNotAnEmptyResult() = runTest(dispatcher) {
        val repository = FakeSpeciesSearchRepository().apply { answers[0] = Result.Error(SpeciesSearchError.Auth) }
        val viewModel = viewModel(repository)

        type(viewModel, "pa")

        assertEquals(SpeciesSearchError.Auth, viewModel.state.value.error)
        assertFalse(viewModel.state.value.isEmptyResult)
    }

    @Test
    fun aSearchWithoutMatchIsAnEmptyResult() = runTest(dispatcher) {
        val viewModel = viewModel(FakeSpeciesSearchRepository(catalogue = emptyList()))

        type(viewModel, "zz")

        assertTrue(viewModel.state.value.isEmptyResult)
        assertNull(viewModel.state.value.error)
    }

    @Test
    fun retryRepeatsAFailedFirstPage() = runTest(dispatcher) {
        val repository = FakeSpeciesSearchRepository().apply { answers[0] = Result.Error(SpeciesSearchError.Network) }
        val viewModel = viewModel(repository)
        type(viewModel, "pa")

        repository.answers.remove(0)
        viewModel.onAction(SpeciesSelectAction.OnRetry)
        advanceUntilIdle()

        assertNull(viewModel.state.value.error)
        assertEquals(5, viewModel.state.value.results.size)
    }

    @Test
    fun confirmIsIgnoredWithoutSelectionAndSendsTheSelectionInOrder() = runTest(dispatcher) {
        val viewModel = viewModel()
        type(viewModel, "pa")

        viewModel.onAction(SpeciesSelectAction.OnConfirm)
        viewModel.onAction(SpeciesSelectAction.OnToggle(candidate("4")))
        viewModel.onAction(SpeciesSelectAction.OnToggle(candidate("2")))
        viewModel.onAction(SpeciesSelectAction.OnConfirm)
        runCurrent()

        val event = viewModel.events.first()
        assertEquals(SpeciesSelectEvent.Confirmed(listOf(candidate("4"), candidate("2"))), event)
    }

    @Test
    fun cancelSendsNoSelection() = runTest(dispatcher) {
        val viewModel = viewModel()
        type(viewModel, "pa")
        viewModel.onAction(SpeciesSelectAction.OnToggle(candidate("1")))

        viewModel.onAction(SpeciesSelectAction.OnCancel)
        runCurrent()

        assertEquals(SpeciesSelectEvent.Cancelled, viewModel.events.first())
    }

    // --- Progressive previews and the photo toggle ---

    /** A first page whose two cards wait for their image. */
    private fun pendingPage() = FakeSpeciesSearchRepository().apply {
        answers[0] = Result.Success(SpeciesPage(listOf(pending("1"), pending("2")), 0, 2, hasMore = false))
    }

    /** Types a term and runs until its first page is applied, without running the preview waits. */
    private fun TestScope.search(viewModel: SpeciesSelectViewModel, term: String) {
        viewModel.onAction(SpeciesSelectAction.OnQueryChange(term))
        advanceTimeBy(SPECIES_DEBOUNCE_MILLIS)
        runCurrent()
    }

    private fun SpeciesSelectViewModel.statuses() = state.value.results.map { it.previewStatus }

    @Test
    fun pendingPreviewsAreAskedAfterOneTwoThreeAndThreeSecondsThenGivenUp() = runTest(dispatcher) {
        val repository = pendingPage()
        val viewModel = viewModel(repository)
        search(viewModel, "pa")

        val callsOverTime = listOf(999L, 1L, 2_000L, 3_000L, 3_000L, 60_000L).map {
            advanceTimeBy(it)
            runCurrent()
            repository.previewCalls.size
        }

        assertEquals(listOf(0, 1, 2, 3, 4, 4), callsOverTime)
        assertEquals(List(2) { PreviewStatus.UNAVAILABLE }, viewModel.statuses())
        assertEquals(listOf("1", "2"), viewModel.state.value.results.map { it.taxonId })
    }

    @Test
    fun onlyStillPendingIdsAreAskedAgainAndTheCardsKeepTheirPlaceAndSelection() = runTest(dispatcher) {
        val repository = pendingPage().apply {
            previewAnswers += Result.Success(listOf(ready("2"), SpeciesPreview("1", PreviewStatus.PENDING, null)))
            previewAnswers += Result.Success(listOf(ready("1")))
        }
        val viewModel = viewModel(repository)
        search(viewModel, "pa")
        viewModel.onAction(SpeciesSelectAction.OnToggle(pending("1")))

        advanceUntilIdle()

        assertEquals(listOf(listOf("1", "2"), listOf("1")), repository.previewCalls)
        assertEquals(listOf("1", "2"), viewModel.state.value.results.map { it.taxonId })
        assertEquals(listOf(photo("1"), photo("2")), viewModel.state.value.results.map { it.photo })
        assertEquals(setOf("1"), viewModel.state.value.selectedIds)
    }

    @Test
    fun aFailedAttemptChangesNothingAndTheNextOneCanSucceed() = runTest(dispatcher) {
        val repository = pendingPage().apply {
            previewAnswers += Result.Error(SpeciesSearchError.Network)
            previewAnswers += Result.Success(listOf(ready("1"), ready("2")))
        }
        val viewModel = viewModel(repository)
        search(viewModel, "pa")

        advanceTimeBy(1_000)
        runCurrent()
        assertEquals(List(2) { PreviewStatus.PENDING }, viewModel.statuses())
        assertNull(viewModel.state.value.error)
        advanceUntilIdle()

        assertEquals(List(2) { PreviewStatus.READY }, viewModel.statuses())
    }

    @Test
    fun aNewTermCancelsTheAttemptsOfThePreviousOne() = runTest(dispatcher) {
        val repository = pendingPage()
        val viewModel = viewModel(repository)
        search(viewModel, "pa")

        repository.answers.remove(0)
        type(viewModel, "bellis")

        assertTrue(repository.previewCalls.isEmpty())
    }

    @Test
    fun turningPhotosOffStopsTheAttemptsAndAsksNoImage() = runTest(dispatcher) {
        val repository = pendingPage()
        val viewModel = viewModel(repository)
        search(viewModel, "pa")

        viewModel.onAction(SpeciesSelectAction.OnTogglePhotos)
        advanceUntilIdle()

        assertFalse(viewModel.state.value.showPhotos)
        assertTrue(repository.previewCalls.isEmpty())
        assertEquals(2, viewModel.state.value.results.size)
        assertEquals(1, viewModel.state.value.resultsGeneration)

        type(viewModel, "bellis")

        assertFalse(repository.calls.last().includePreview)
        assertTrue(repository.previewCalls.isEmpty())
    }

    @Test
    fun turningPhotosOnSearchesTheTermAgainFromTheTopAndKeepsTheSelection() = runTest(dispatcher) {
        val repository = FakeSpeciesSearchRepository()
        val viewModel = viewModel(repository, preferences = FakeUserPreferences(show = false))
        type(viewModel, "pa")
        viewModel.onAction(SpeciesSelectAction.OnLoadMore)
        advanceUntilIdle()
        viewModel.onAction(SpeciesSelectAction.OnToggle(candidate("7")))

        viewModel.onAction(SpeciesSelectAction.OnTogglePhotos)
        advanceUntilIdle()

        assertEquals(FakeSpeciesSearchRepository.Call("pa", listOf("90", "91"), 0, includePreview = true), repository.calls.last())
        assertEquals(2, viewModel.state.value.resultsGeneration)
        assertEquals(5, viewModel.state.value.results.size)
        assertEquals(setOf("7"), viewModel.state.value.selectedIds)
    }

    @Test
    fun onlyAFirstPageSendsTheListBackToItsTop() = runTest(dispatcher) {
        val viewModel = viewModel()

        type(viewModel, "pa")
        assertEquals(1, viewModel.state.value.resultsGeneration)
        viewModel.onAction(SpeciesSelectAction.OnLoadMore)
        advanceUntilIdle()
        assertEquals(1, viewModel.state.value.resultsGeneration)
        type(viewModel, "bellis")
        assertEquals(2, viewModel.state.value.resultsGeneration)
    }

    @Test
    fun aNextPageFollowsItsOwnPendingPreviews() = runTest(dispatcher) {
        val repository = pendingPage().apply {
            answers[0] = Result.Success(SpeciesPage(listOf(pending("1")), 0, 2, hasMore = true))
            answers[1] = Result.Success(SpeciesPage(listOf(pending("2")), 1, 2, hasMore = false))
        }
        val viewModel = viewModel(repository)
        search(viewModel, "pa")

        viewModel.onAction(SpeciesSelectAction.OnLoadMore)
        advanceTimeBy(1_000)
        runCurrent()

        assertEquals(listOf(listOf("1"), listOf("2")), repository.previewCalls)
    }

    // --- Connection restored ---

    private val connection = FakeConnectionRestored()

    private fun restorable(repository: FakeSpeciesSearchRepository) =
        SpeciesSelectViewModel(repository, FakeUserPreferences(), listOf("90", "91"), 6, connection)

    @Test
    fun aFailedSearchIsSentAgainWhenTheConnectionIsRestored() = runTest(dispatcher) {
        val repository = FakeSpeciesSearchRepository().apply { answers[0] = Result.Error(SpeciesSearchError.Network) }
        val viewModel = restorable(repository)
        type(viewModel, "pa")
        assertEquals(SpeciesSearchError.Network, viewModel.state.value.error)

        repository.answers.remove(0)
        connection.restore()
        advanceUntilIdle()

        assertEquals(2, repository.calls.size)
        assertEquals(repository.calls[0], repository.calls[1])
        assertEquals(5, viewModel.state.value.results.size)
    }

    @Test
    fun aFailedNextPageOfSpeciesIsSentAgainWhenTheConnectionIsRestored() = runTest(dispatcher) {
        val repository = FakeSpeciesSearchRepository().apply { answers[1] = Result.Error(SpeciesSearchError.Network) }
        val viewModel = restorable(repository)
        type(viewModel, "pa")
        viewModel.onAction(SpeciesSelectAction.OnLoadMore)
        advanceUntilIdle()
        assertTrue(viewModel.state.value.loadMoreError)

        repository.answers.remove(1)
        connection.restore()
        advanceUntilIdle()

        assertEquals(listOf(0, 1, 1), repository.calls.map { it.page })
        assertEquals(10, viewModel.state.value.results.size)
    }

    @Test
    fun speciesReceivedFromTheServerDoNotChangeWhenTheConnectionIsRestored() = runTest(dispatcher) {
        val repository = FakeSpeciesSearchRepository()
        val viewModel = restorable(repository)
        type(viewModel, "pa")
        val before = viewModel.state.value

        connection.restore()
        advanceUntilIdle()

        assertEquals(1, repository.calls.size)
        assertEquals(before, viewModel.state.value)
    }
}
