package org.plantaludum.mobileapp.features.search

import org.plantaludum.mobileapp.core.network.FakeConnectionRestored
import org.plantaludum.mobileapp.core.analytics.AnalyticsCall
import org.plantaludum.mobileapp.core.analytics.AnalyticsEvent
import org.plantaludum.mobileapp.core.analytics.RecordingAnalytics
import org.plantaludum.mobileapp.features.explore.domain.QuizSort
import org.plantaludum.mobileapp.features.favorites.FakeFavoriteRepository
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.plantaludum.mobileapp.core.auth.model.UserProfile
import org.plantaludum.mobileapp.core.auth.service.ProfileSource
import org.plantaludum.mobileapp.core.domain.DataError
import org.plantaludum.mobileapp.core.domain.Result
import org.plantaludum.mobileapp.features.explore.domain.Quiz
import org.plantaludum.mobileapp.features.explore.domain.QuizFilters
import org.plantaludum.mobileapp.features.explore.domain.QuizPage
import org.plantaludum.mobileapp.features.explore.domain.QuizRepository
import org.plantaludum.mobileapp.features.explore.domain.QuizSpecies
import org.plantaludum.mobileapp.features.search.domain.SearchQuizRepository
import org.plantaludum.mobileapp.features.search.presentation.search.SearchAction
import org.plantaludum.mobileapp.features.search.presentation.search.SearchError
import org.plantaludum.mobileapp.features.search.presentation.search.SearchState
import org.plantaludum.mobileapp.features.search.presentation.search.SearchViewModel
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

private fun testQuiz(id: String) = Quiz(
    id = id,
    name = "Quiz $id",
    species = listOf(QuizSpecies("1", "Sci 1", "Vern 1")),
    createdAt = "2026-01-01T10:00:00",
)

@OptIn(ExperimentalCoroutinesApi::class)
class SearchViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private data class Request(val name: String, val page: Int, val size: Int)

    private class FakeProfileSource : ProfileSource {
        override val profile = MutableStateFlow<UserProfile?>(null)
    }

    private class FakeSearchRepository : SearchQuizRepository {
        val requests = mutableListOf<Request>()
        val results = mutableMapOf<Pair<String, Int>, Result<QuizPage, DataError.Remote>>()
        /** When true each search call suspends on a fresh gate until the test completes it. */
        var gated = false
        val gates = mutableListOf<CompletableDeferred<Unit>>()

        override suspend fun searchQuizzes(
            name: String,
            filters: QuizFilters,
            authorId: String?,
            page: Int,
            size: Int,
        ): Result<QuizPage, DataError.Remote> {
            requests += Request(name, page, size)
            if (gated) {
                val gate = CompletableDeferred<Unit>()
                gates += gate
                gate.await()
            }
            return results[name to page] ?: Result.Error(DataError.Remote.NO_INTERNET)
        }

        fun succeed(name: String, page: Int, vararg ids: String, totalPages: Int = 1) {
            results[name to page] = Result.Success(
                QuizPage(
                    quizzes = ids.map { testQuiz(it) },
                    page = page,
                    totalPages = totalPages,
                )
            )
        }

        fun fail(name: String, page: Int, error: DataError.Remote = DataError.Remote.NO_INTERNET) {
            results[name to page] = Result.Error(error)
        }
    }

    // --- Initial states ---

    @Test
    fun opensInTheInvitationStateWithoutQuerying() = runTest(dispatcher) {
        val repo = FakeSearchRepository()
        val viewModel = SearchViewModel(repo, FakeProfileSource(), FakeFavoriteRepository())

        advanceUntilIdle()

        assertTrue(viewModel.state.value.isInvitation)
        assertFalse(viewModel.state.value.hasLoaded)
        assertTrue(repo.requests.isEmpty(), "no request before the threshold")
    }

    @Test
    fun oneCharacterShowsTheTooShortStateWithoutQuerying() = runTest(dispatcher) {
        val repo = FakeSearchRepository()
        val viewModel = SearchViewModel(repo, FakeProfileSource(), FakeFavoriteRepository())

        viewModel.onAction(SearchAction.OnQueryChange("f"))
        advanceUntilIdle()

        assertTrue(viewModel.state.value.isTooShort)
        assertFalse(viewModel.state.value.isInvitation)
        assertTrue(repo.requests.isEmpty(), "1 character never queries")
    }

    @Test
    fun blankQueryStaysOnTheInvitationWithoutQuerying() = runTest(dispatcher) {
        val repo = FakeSearchRepository()
        val viewModel = SearchViewModel(repo, FakeProfileSource(), FakeFavoriteRepository())

        viewModel.onAction(SearchAction.OnQueryChange("   "))
        advanceUntilIdle()

        assertTrue(viewModel.state.value.isInvitation)
        assertTrue(repo.requests.isEmpty())
    }

    @Test
    fun thresholdIsMeasuredAfterTrimming() = runTest(dispatcher) {
        val repo = FakeSearchRepository()
        repo.succeed("fl", page = 0, "a")
        val viewModel = SearchViewModel(repo, FakeProfileSource(), FakeFavoriteRepository())

        viewModel.onAction(SearchAction.OnQueryChange("  fl  "))
        advanceUntilIdle()

        assertEquals(listOf("fl"), repo.requests.map { it.name }, "trimmed term is sent")
        assertEquals(listOf("a"), viewModel.state.value.quizzes.map { it.id })
    }

    // --- Debounce ---

    @Test
    fun oneRequestPerTypingPause() = runTest(dispatcher) {
        val repo = FakeSearchRepository()
        repo.succeed("flor", page = 0, "a")
        val viewModel = SearchViewModel(repo, FakeProfileSource(), FakeFavoriteRepository())

        viewModel.onAction(SearchAction.OnQueryChange("fl"))
        viewModel.onAction(SearchAction.OnQueryChange("flo"))
        viewModel.onAction(SearchAction.OnQueryChange("flor"))
        runCurrent()

        advanceTimeBy(SearchState.DEBOUNCE_MILLIS - 1)
        runCurrent()
        assertTrue(repo.requests.isEmpty(), "nothing is sent before the pause elapses")

        advanceTimeBy(1)
        runCurrent()
        advanceUntilIdle()

        assertEquals(listOf("flor"), repo.requests.map { it.name }, "a burst of keys yields one query")
    }

    @Test
    fun typingKeepsThePreviousResultsDuringTheDebounceThenRestartsTheList() = runTest(dispatcher) {
        val repo = FakeSearchRepository()
        repo.succeed("flore", page = 0, "a", "b")
        repo.succeed("papa", page = 0, "c")
        val viewModel = SearchViewModel(repo, FakeProfileSource(), FakeFavoriteRepository())

        viewModel.onAction(SearchAction.OnQueryChange("flore"))
        advanceUntilIdle()
        assertEquals(listOf("a", "b"), viewModel.state.value.quizzes.map { it.id })

        // Hold the next answer so the loading state can be observed.
        repo.gated = true
        viewModel.onAction(SearchAction.OnQueryChange("papa"))
        advanceTimeBy(SearchState.DEBOUNCE_MILLIS - 1)
        runCurrent()
        assertEquals(listOf("a", "b"), viewModel.state.value.quizzes.map { it.id }, "old list visible while typing")

        advanceTimeBy(1)
        runCurrent()
        assertTrue(viewModel.state.value.isFirstPageLoading, "the list restarts for the new term")
        assertEquals(emptyList(), viewModel.state.value.quizzes)

        repo.gates.single().complete(Unit)
        advanceUntilIdle()
        assertEquals(listOf("c"), viewModel.state.value.quizzes.map { it.id })
        assertEquals("papa", viewModel.state.value.term)
        assertEquals(0, viewModel.state.value.page)
    }

    // --- Results, ordering, empty state ---

    @Test
    fun validTermShowsTheServerResultsInServerOrder() = runTest(dispatcher) {
        val repo = FakeSearchRepository()
        repo.succeed("flore", page = 0, "b", "a")
        val viewModel = SearchViewModel(repo, FakeProfileSource(), FakeFavoriteRepository())

        viewModel.onAction(SearchAction.OnQueryChange("flore"))
        advanceUntilIdle()

        val state = viewModel.state.value
        assertEquals(listOf("b", "a"), state.quizzes.map { it.id }, "no client sorting")
        assertEquals("flore", state.term)
        assertTrue(state.hasLoaded)
        assertFalse(state.isLoading)
        assertNull(state.error)
        assertTrue(state.endReached)
        assertEquals(listOf(Request("flore", 0, QuizRepository.DEFAULT_PAGE_SIZE)), repo.requests)
    }

    @Test
    fun emptyResultShowsAnExplicitEmptyStateDistinctFromTheInvitation() = runTest(dispatcher) {
        val repo = FakeSearchRepository()
        repo.results["zzz" to 0] = Result.Success(QuizPage(emptyList(), page = 0, totalPages = 0))
        val viewModel = SearchViewModel(repo, FakeProfileSource(), FakeFavoriteRepository())

        viewModel.onAction(SearchAction.OnQueryChange("zzz"))
        advanceUntilIdle()

        val state = viewModel.state.value
        assertTrue(state.isEmpty)
        assertFalse(state.isInvitation)
        assertFalse(state.isTooShort)
        assertFalse(state.isLoading)
        assertNull(state.error)
    }

    @Test
    fun firstPageErrorIsRetryable() = runTest(dispatcher) {
        val repo = FakeSearchRepository()
        repo.fail("flore", page = 0, DataError.Remote.NO_INTERNET)
        val viewModel = SearchViewModel(repo, FakeProfileSource(), FakeFavoriteRepository())

        viewModel.onAction(SearchAction.OnQueryChange("flore"))
        advanceUntilIdle()

        assertEquals(SearchError.NO_INTERNET, viewModel.state.value.error)
        assertTrue(viewModel.state.value.hasLoaded)
        assertFalse(viewModel.state.value.isEmpty, "an error is not an empty result")
        assertEquals(1, repo.requests.size)

        repo.succeed("flore", page = 0, "a")
        viewModel.onAction(SearchAction.OnRetry)
        advanceUntilIdle()

        assertNull(viewModel.state.value.error)
        assertEquals(listOf("a"), viewModel.state.value.quizzes.map { it.id })
    }

    @Test
    fun serverErrorMapsToTheFailureKinds() = runTest(dispatcher) {
        val repo = FakeSearchRepository()
        repo.fail("a1", page = 0, DataError.Remote.REQUEST_TIMEOUT)
        repo.fail("a2", page = 0, DataError.Remote.SERVER)
        repo.fail("a3", page = 0, DataError.Remote.SERIALIZATION)
        val viewModel = SearchViewModel(repo, FakeProfileSource(), FakeFavoriteRepository())

        viewModel.onAction(SearchAction.OnQueryChange("a1"))
        advanceUntilIdle()
        assertEquals(SearchError.TIMEOUT, viewModel.state.value.error)

        viewModel.onAction(SearchAction.OnQueryChange("a2"))
        advanceUntilIdle()
        assertEquals(SearchError.SERVER, viewModel.state.value.error)

        viewModel.onAction(SearchAction.OnQueryChange("a3"))
        advanceUntilIdle()
        assertEquals(SearchError.UNKNOWN, viewModel.state.value.error)
    }

    // --- Obsolescence ---

    @Test
    fun aLateAnswerForThePreviousTermIsNeverApplied() = runTest(dispatcher) {
        val repo = FakeSearchRepository().apply { gated = true }
        repo.succeed("flore", page = 0, "old")
        repo.succeed("papa", page = 0, "new")
        val viewModel = SearchViewModel(repo, FakeProfileSource(), FakeFavoriteRepository())

        viewModel.onAction(SearchAction.OnQueryChange("flore"))
        advanceTimeBy(SearchState.DEBOUNCE_MILLIS)
        runCurrent()
        assertEquals(1, repo.requests.size, "first request in flight")

        viewModel.onAction(SearchAction.OnQueryChange("papa"))
        advanceTimeBy(SearchState.DEBOUNCE_MILLIS)
        runCurrent()
        assertEquals(2, repo.requests.size, "second request in flight")

        // The old answer lands after the term changed: it must be dropped.
        repo.gates[0].complete(Unit)
        advanceUntilIdle()
        assertEquals("papa", viewModel.state.value.term)
        assertEquals(emptyList(), viewModel.state.value.quizzes, "no stale result may be shown")
        assertTrue(viewModel.state.value.isLoading)

        repo.gates[1].complete(Unit)
        advanceUntilIdle()
        assertEquals(listOf("new"), viewModel.state.value.quizzes.map { it.id })
    }

    @Test
    fun goingBelowTheThresholdCancelsTheInFlightSearch() = runTest(dispatcher) {
        val repo = FakeSearchRepository().apply { gated = true }
        repo.succeed("flore", page = 0, "a")
        val viewModel = SearchViewModel(repo, FakeProfileSource(), FakeFavoriteRepository())

        viewModel.onAction(SearchAction.OnQueryChange("flore"))
        advanceTimeBy(SearchState.DEBOUNCE_MILLIS)
        runCurrent()
        assertEquals(1, repo.requests.size)

        viewModel.onAction(SearchAction.OnQueryChange("f"))
        advanceUntilIdle()

        repo.gates[0].complete(Unit)
        advanceUntilIdle()

        assertTrue(viewModel.state.value.isTooShort)
        assertEquals(emptyList(), viewModel.state.value.quizzes)
        assertFalse(viewModel.state.value.hasLoaded)
    }

    @Test
    fun clearingTheFieldReturnsToTheInvitationAndCancelsTheSearch() = runTest(dispatcher) {
        // The search bar's clear button (round 4, PLANT-47) sends an empty query.
        val repo = FakeSearchRepository()
        repo.succeed("flore", page = 0, "a")
        repo.succeed("papa", page = 0, "b")
        val viewModel = SearchViewModel(repo, FakeProfileSource(), FakeFavoriteRepository())

        viewModel.onAction(SearchAction.OnQueryChange("flore"))
        advanceUntilIdle()
        assertEquals(listOf("a"), viewModel.state.value.quizzes.map { it.id })

        // Typing then clearing within the debounce window: the pending query never leaves.
        viewModel.onAction(SearchAction.OnQueryChange("papa"))
        viewModel.onAction(SearchAction.OnQueryChange(""))
        advanceUntilIdle()

        val state = viewModel.state.value
        assertTrue(state.isInvitation)
        assertEquals("", state.query)
        assertNull(state.term)
        assertEquals(emptyList(), state.quizzes)
        assertEquals(listOf("flore"), repo.requests.map { it.name }, "no request after the clear")

        // Typing again runs the usual debounced flow.
        viewModel.onAction(SearchAction.OnQueryChange("papa"))
        advanceTimeBy(SearchState.DEBOUNCE_MILLIS)
        runCurrent()
        advanceUntilIdle()
        assertEquals(listOf("b"), viewModel.state.value.quizzes.map { it.id })
    }

    // --- Infinite scroll ---

    @Test
    fun loadMoreAppendsTheNextPageAndStopsAtTheEnd() = runTest(dispatcher) {
        val repo = FakeSearchRepository()
        repo.succeed("flore", page = 0, "a", totalPages = 2)
        repo.succeed("flore", page = 1, "b", totalPages = 2)
        val viewModel = SearchViewModel(repo, FakeProfileSource(), FakeFavoriteRepository())

        viewModel.onAction(SearchAction.OnQueryChange("flore"))
        advanceUntilIdle()
        assertFalse(viewModel.state.value.endReached)

        viewModel.onAction(SearchAction.OnLoadMore)
        advanceUntilIdle()

        assertEquals(listOf("a", "b"), viewModel.state.value.quizzes.map { it.id })
        assertTrue(viewModel.state.value.endReached)

        viewModel.onAction(SearchAction.OnLoadMore)
        advanceUntilIdle()
        assertEquals(2, repo.requests.size, "no request past the last page")
    }

    @Test
    fun loadMoreDeduplicatesById() = runTest(dispatcher) {
        val repo = FakeSearchRepository()
        repo.succeed("flore", page = 0, "a", totalPages = 2)
        repo.succeed("flore", page = 1, "a", "b", totalPages = 2)
        val viewModel = SearchViewModel(repo, FakeProfileSource(), FakeFavoriteRepository())

        viewModel.onAction(SearchAction.OnQueryChange("flore"))
        advanceUntilIdle()
        viewModel.onAction(SearchAction.OnLoadMore)
        advanceUntilIdle()

        assertEquals(listOf("a", "b"), viewModel.state.value.quizzes.map { it.id })
    }

    @Test
    fun loadMoreErrorKeepsResultsAndRetryResumesTheSamePage() = runTest(dispatcher) {
        val repo = FakeSearchRepository()
        repo.succeed("flore", page = 0, "a", totalPages = 2)
        repo.fail("flore", page = 1, DataError.Remote.SERVER)
        val viewModel = SearchViewModel(repo, FakeProfileSource(), FakeFavoriteRepository())

        viewModel.onAction(SearchAction.OnQueryChange("flore"))
        advanceUntilIdle()
        viewModel.onAction(SearchAction.OnLoadMore)
        advanceUntilIdle()

        assertTrue(viewModel.state.value.loadMoreError)
        assertEquals(listOf("a"), viewModel.state.value.quizzes.map { it.id }, "results stay visible")
        assertNull(viewModel.state.value.error, "a page failure is not a first-page error")
        assertFalse(viewModel.state.value.isLoadingMore)

        repo.succeed("flore", page = 1, "b", totalPages = 2)
        viewModel.onAction(SearchAction.OnRetry)
        advanceUntilIdle()

        assertFalse(viewModel.state.value.loadMoreError)
        assertEquals(listOf("a", "b"), viewModel.state.value.quizzes.map { it.id })
        assertEquals(listOf(0, 1, 1), repo.requests.map { it.page }, "retry reloads page 1")
    }

    @Test
    fun loadMoreIsIgnoredWithoutAResultOnScreen() = runTest(dispatcher) {
        val repo = FakeSearchRepository()
        val viewModel = SearchViewModel(repo, FakeProfileSource(), FakeFavoriteRepository())

        viewModel.onAction(SearchAction.OnLoadMore)
        advanceUntilIdle()

        assertTrue(repo.requests.isEmpty(), "no term yet: nothing to page through")
    }

    // --- Bounds and delegation (no client filtering) ---

    @Test
    fun theTermIsBoundedToTheMaximumLength() = runTest(dispatcher) {
        val repo = FakeSearchRepository()
        val viewModel = SearchViewModel(repo, FakeProfileSource(), FakeFavoriteRepository())

        viewModel.onAction(SearchAction.OnQueryChange("x".repeat(150)))
        advanceUntilIdle()

        assertEquals(SearchState.MAX_QUERY_LENGTH, viewModel.state.value.query.length)
        assertEquals(SearchState.MAX_QUERY_LENGTH, repo.requests.single().name.length)
    }

    @Test
    fun resultsAreShownUntouchedAsTheServerReturnedThem() = runTest(dispatcher) {
        val repo = FakeSearchRepository()
        repo.succeed("flore", page = 0, "a", "b", "c")
        val viewModel = SearchViewModel(repo, FakeProfileSource(), FakeFavoriteRepository())

        viewModel.onAction(SearchAction.OnQueryChange("flore"))
        advanceUntilIdle()

        val state = viewModel.state.value
        assertEquals(
            listOf("a", "b", "c"),
            state.quizzes.map { it.id },
            "permissions and visibility are enforced server-side; the client keeps the page",
        )
        assertEquals(1, repo.requests.size)
        assertNotNull(state.term)
    }

    // --- Favorites ---

    @Test
    fun resultCardsShowTheSharedFavoriteStateAndToggleIt() = runTest(dispatcher) {
        val repo = FakeSearchRepository().apply { succeed("fleur", 0, "a", "b") }
        val favorites = FakeFavoriteRepository(initial = setOf("b"))
        val viewModel = SearchViewModel(repo, FakeProfileSource(), favorites)

        viewModel.onAction(SearchAction.OnQueryChange("fleur"))
        advanceUntilIdle()
        assertEquals(setOf("b"), viewModel.state.value.favoriteIds)
        assertEquals(listOf("a", "b"), favorites.snapshots)

        viewModel.onAction(SearchAction.OnToggleFavorite(viewModel.state.value.quizzes.first()))
        advanceUntilIdle()

        assertEquals(listOf("a"), favorites.toggled)
        assertEquals(setOf("a", "b"), viewModel.state.value.favoriteIds)
    }

    // --- Scroll position (gate 3, return from a quiz detail) ---

    @Test
    fun aNewTermAsksForTheTopOnceAndAReturningScreenGetsNoReplay() = runTest(dispatcher) {
        val repo = FakeSearchRepository()
        repo.succeed("fleur", page = 0, "a", "b", totalPages = 2)
        repo.succeed("fleur", page = 1, "c")
        val viewModel = SearchViewModel(repo, FakeProfileSource(), FakeFavoriteRepository())
        val firstScreen = mutableListOf<Unit>()
        val collector = backgroundScope.launch { viewModel.scrollToTopEvents.collect { firstScreen += it } }
        runCurrent()

        viewModel.onAction(SearchAction.OnQueryChange("fleur"))
        advanceUntilIdle()
        viewModel.onAction(SearchAction.OnLoadMore)
        advanceUntilIdle()
        assertEquals(1, firstScreen.size, "one restart for the new term, none for the next page")

        // The screen leaves for the detail, then comes back and subscribes again.
        collector.cancel()
        val returningScreen = mutableListOf<Unit>()
        backgroundScope.launch { viewModel.scrollToTopEvents.collect { returningScreen += it } }
        advanceUntilIdle()
        assertEquals(0, returningScreen.size, "coming back must keep the restored scroll position")
        assertEquals(listOf("a", "b", "c"), viewModel.state.value.quizzes.map { it.id })
    }

    @Test
    fun typingSeveralCharactersBeforeTheResultsReportsOneSearchWithoutItsTerm() = runTest(dispatcher) {
        val analytics = RecordingAnalytics().apply { setEnabled(true) }
        val repo = FakeSearchRepository().apply { succeed("orchid", 0, "q1") }
        val viewModel = SearchViewModel(repo, FakeProfileSource(), FakeFavoriteRepository(), analytics)

        "orchid".indices.forEach { end ->
            viewModel.onAction(SearchAction.OnQueryChange("orchid".take(end + 1)))
            advanceTimeBy(SearchState.DEBOUNCE_MILLIS / 2)
        }
        advanceUntilIdle()

        assertEquals(listOf(AnalyticsCall.Capture(AnalyticsEvent.SearchPerformed)), analytics.calls.drop(1))
        assertEquals(1, repo.requests.size)
    }

    @Test
    fun aFilterChangeOnTheSameTermIsNotAnotherSearchAndANewTermIs() = runTest(dispatcher) {
        val analytics = RecordingAnalytics().apply { setEnabled(true) }
        val repo = FakeSearchRepository().apply {
            succeed("orchid", 0, "q1")
            succeed("fern", 0, "q2")
        }
        val viewModel = SearchViewModel(repo, FakeProfileSource(), FakeFavoriteRepository(), analytics)
        viewModel.onAction(SearchAction.OnQueryChange("orchid"))
        advanceUntilIdle()

        viewModel.onAction(SearchAction.OnSortChange(QuizSort.POPULAR))
        advanceUntilIdle()
        assertEquals(2, repo.requests.size)
        assertEquals(1, analytics.events.size)

        viewModel.onAction(SearchAction.OnQueryChange("fern"))
        advanceUntilIdle()
        assertEquals(2, analytics.events.size)
    }

    @Test
    fun aSearchThatFailsIsNotReported() = runTest(dispatcher) {
        val analytics = RecordingAnalytics().apply { setEnabled(true) }
        val repo = FakeSearchRepository().apply { fail("orchid", 0) }
        val viewModel = SearchViewModel(repo, FakeProfileSource(), FakeFavoriteRepository(), analytics)

        viewModel.onAction(SearchAction.OnQueryChange("orchid"))
        advanceUntilIdle()

        assertTrue(analytics.events.isEmpty())
    }

    // --- Connection restored ---

    private val connection = FakeConnectionRestored()

    private fun restorable(repo: FakeSearchRepository) =
        SearchViewModel(repo, FakeProfileSource(), FakeFavoriteRepository(), connection = connection)

    @Test
    fun aFailedSearchIsSentAgainWhenTheConnectionIsRestored() = runTest(dispatcher) {
        val repo = FakeSearchRepository()
        repo.fail("flore", page = 0)
        val viewModel = restorable(repo)
        viewModel.onAction(SearchAction.OnQueryChange("flore"))
        advanceUntilIdle()
        assertEquals(SearchError.NO_INTERNET, viewModel.state.value.error)

        repo.succeed("flore", page = 0, "a")
        connection.restore()
        advanceUntilIdle()

        assertEquals(2, repo.requests.size)
        assertEquals(repo.requests[0], repo.requests[1])
        assertEquals(listOf("a"), viewModel.state.value.quizzes.map { it.id })
    }

    @Test
    fun aFailedNextPageOfResultsIsSentAgainWhenTheConnectionIsRestored() = runTest(dispatcher) {
        val repo = FakeSearchRepository()
        repo.succeed("flore", page = 0, "a", totalPages = 2)
        repo.fail("flore", page = 1, DataError.Remote.SERVER)
        val viewModel = restorable(repo)
        viewModel.onAction(SearchAction.OnQueryChange("flore"))
        advanceUntilIdle()
        viewModel.onAction(SearchAction.OnLoadMore)
        advanceUntilIdle()
        assertTrue(viewModel.state.value.loadMoreError)

        repo.succeed("flore", page = 1, "b", totalPages = 2)
        connection.restore()
        advanceUntilIdle()

        assertEquals(listOf(0, 1, 1), repo.requests.map { it.page })
        assertEquals(listOf("a", "b"), viewModel.state.value.quizzes.map { it.id })
    }

    @Test
    fun resultsReceivedFromTheServerDoNotChangeWhenTheConnectionIsRestored() = runTest(dispatcher) {
        val repo = FakeSearchRepository()
        repo.succeed("flore", page = 0, "a")
        val viewModel = restorable(repo)
        viewModel.onAction(SearchAction.OnQueryChange("flore"))
        advanceUntilIdle()
        val before = viewModel.state.value

        connection.restore()
        advanceUntilIdle()

        assertEquals(1, repo.requests.size)
        assertEquals(before, viewModel.state.value)
    }
}
