package org.plantaludum.mobileapp.features.explore

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.plantaludum.mobileapp.core.auth.model.UserProfile
import org.plantaludum.mobileapp.core.auth.service.ProfileSource
import org.plantaludum.mobileapp.core.domain.DataError
import org.plantaludum.mobileapp.core.domain.Result
import org.plantaludum.mobileapp.features.explore.domain.FilteredQuizRepository
import org.plantaludum.mobileapp.features.explore.domain.Quiz
import org.plantaludum.mobileapp.features.explore.domain.QuizFilters
import org.plantaludum.mobileapp.features.explore.domain.QuizOrigin
import org.plantaludum.mobileapp.features.explore.domain.QuizPage
import org.plantaludum.mobileapp.features.explore.domain.QuizRepository
import org.plantaludum.mobileapp.features.explore.domain.QuizSort
import org.plantaludum.mobileapp.features.explore.domain.QuizSpecies
import org.plantaludum.mobileapp.features.explore.presentation.feed.FeedAction
import org.plantaludum.mobileapp.features.explore.presentation.feed.FeedError
import org.plantaludum.mobileapp.features.explore.presentation.feed.FeedViewModel
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

private fun filterQuiz(id: String) = Quiz(
    id = id,
    name = "Quiz $id",
    species = listOf(QuizSpecies(1, "Sci 1", "Vern 1")),
    createdAt = "2026-01-01T10:00:00",
)

private fun filterPage(
    vararg ids: String,
    page: Int = 0,
    totalPages: Int = 1,
): Result.Success<QuizPage> = Result.Success(
    QuizPage(ids.map(::filterQuiz), page, totalPages),
)

private fun profile(subject: String?) = UserProfile(
    subject = subject,
    name = "Test User",
    preferredUsername = "test",
    email = "test@example.org",
    emailVerified = true,
    givenName = "Test",
    familyName = "User",
)

/**
 * Filter and sort behaviour of the Explore ViewModel: feed vs filtered path, obsolescence,
 * flags after a cancelled page load, error handling and "My quizzes" reconciliation.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class FeedViewModelFilterTest {

    private val dispatcher = StandardTestDispatcher()

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private class FakeProfileSource(initial: UserProfile? = null) : ProfileSource {
        override val profile = MutableStateFlow(initial)
    }

    private class FakeFeedRepository(
        var result: Result<QuizPage, DataError.Remote> = filterPage("feed"),
    ) : QuizRepository {
        val requestedPages = mutableListOf<Int>()

        override suspend fun getQuizzes(page: Int, size: Int): Result<QuizPage, DataError.Remote> {
            requestedPages += page
            return result
        }
    }

    private class FakeFilteredRepository : FilteredQuizRepository {
        data class Call(val filters: QuizFilters, val authorId: String?, val page: Int)

        val calls = mutableListOf<Call>()
        val results = mutableMapOf<Pair<QuizFilters, Int>, Result<QuizPage, DataError.Remote>>()

        /** When true each call suspends on a fresh gate until the test completes it. */
        var gated = false
        val gates = mutableListOf<CompletableDeferred<Unit>>()

        override suspend fun getQuizzes(
            filters: QuizFilters,
            authorId: String?,
            page: Int,
            size: Int,
        ): Result<QuizPage, DataError.Remote> {
            calls += Call(filters, authorId, page)
            if (gated) {
                val gate = CompletableDeferred<Unit>()
                gates += gate
                gate.await()
            }
            return results[filters to page] ?: Result.Error(DataError.Remote.NO_INTERNET)
        }

        fun succeed(filters: QuizFilters, page: Int, vararg ids: String, totalPages: Int = 1) {
            results[filters to page] = filterPage(*ids, page = page, totalPages = totalPages)
        }

        fun fail(
            filters: QuizFilters,
            page: Int,
            error: DataError.Remote = DataError.Remote.NO_INTERNET,
        ) {
            results[filters to page] = Result.Error(error)
        }
    }

    private fun viewModel(
        feed: FakeFeedRepository = FakeFeedRepository(),
        filtered: FakeFilteredRepository = FakeFilteredRepository(),
        profileSource: FakeProfileSource = FakeProfileSource(),
    ) = FeedViewModel(feed, filtered, profileSource)

    @Test
    fun defaultFiltersKeepUsingTheExp01Feed() = runTest(dispatcher) {
        val feed = FakeFeedRepository()
        val filtered = FakeFilteredRepository()

        val vm = viewModel(feed = feed, filtered = filtered)
        advanceUntilIdle()

        assertEquals(listOf(0), feed.requestedPages)
        assertTrue(filtered.calls.isEmpty(), "the untouched Explorer never hits the search endpoint")
        assertEquals(listOf("feed"), vm.state.value.quizzes.map { it.id })
        assertFalse(vm.state.value.isFiltered)
        assertEquals(0, vm.state.value.activeFilterCount)
    }

    @Test
    fun nonDefaultFiltersGoThroughTheFilteredRepository() = runTest(dispatcher) {
        val feed = FakeFeedRepository()
        val filtered = FakeFilteredRepository()
        val filters = QuizFilters(QuizOrigin.ALL, QuizSort.POPULAR)
        filtered.succeed(filters, 0, "popular")

        val vm = viewModel(feed = feed, filtered = filtered)
        advanceUntilIdle()

        vm.onAction(FeedAction.OnSortChange(QuizSort.POPULAR))
        advanceUntilIdle()

        assertEquals(listOf(FakeFilteredRepository.Call(filters, null, 0)), filtered.calls)
        assertEquals(listOf("popular"), vm.state.value.quizzes.map { it.id })
        assertTrue(vm.state.value.isFiltered)
        assertEquals(1, vm.state.value.activeFilterCount)
    }

    @Test
    fun aLateAnswerForThePreviousFilterIsNeverApplied() = runTest(dispatcher) {
        val filtered = FakeFilteredRepository().apply { gated = true }
        val official = QuizFilters(QuizOrigin.OFFICIAL, QuizSort.NEWEST)
        val community = QuizFilters(QuizOrigin.COMMUNITY, QuizSort.NEWEST)
        filtered.succeed(official, 0, "old")
        filtered.succeed(community, 0, "new")

        val vm = viewModel(filtered = filtered)
        advanceUntilIdle()

        vm.onAction(FeedAction.OnOriginChange(QuizOrigin.OFFICIAL))
        runCurrent()
        vm.onAction(FeedAction.OnOriginChange(QuizOrigin.COMMUNITY))
        runCurrent()
        assertEquals(2, filtered.gates.size, "both first pages are in flight")

        // The obsolete answer lands first: it must not replace the current view.
        filtered.gates[0].complete(Unit)
        advanceUntilIdle()
        assertEquals(QuizOrigin.COMMUNITY, vm.state.value.filters.origin)
        assertEquals(listOf("feed"), vm.state.value.quizzes.map { it.id }, "the kept list is not mixed")
        assertTrue(vm.state.value.isLoading)

        filtered.gates[1].complete(Unit)
        advanceUntilIdle()
        assertEquals(listOf("new"), vm.state.value.quizzes.map { it.id })
    }

    @Test
    fun aFilterChangeDuringLoadMoreResetsTheFlagsAndPaginationResumes() = runTest(dispatcher) {
        val filtered = FakeFilteredRepository()
        val official = QuizFilters(QuizOrigin.OFFICIAL, QuizSort.NEWEST)
        val community = QuizFilters(QuizOrigin.COMMUNITY, QuizSort.NEWEST)
        filtered.succeed(official, 0, "a", totalPages = 2)
        filtered.succeed(official, 1, "b", totalPages = 2)
        filtered.succeed(community, 0, "x", totalPages = 2)
        filtered.succeed(community, 1, "y", totalPages = 2)

        val vm = viewModel(filtered = filtered)
        advanceUntilIdle()

        vm.onAction(FeedAction.OnOriginChange(QuizOrigin.OFFICIAL))
        advanceUntilIdle()
        assertFalse(vm.state.value.endReached)

        // A next page is in flight when the filter changes: its cancellation must not leave
        // isLoadingMore stuck (that would block the new view's pagination).
        filtered.gated = true
        vm.onAction(FeedAction.OnLoadMore)
        runCurrent()
        assertTrue(vm.state.value.isLoadingMore)

        vm.onAction(FeedAction.OnOriginChange(QuizOrigin.COMMUNITY))
        runCurrent()
        assertFalse(vm.state.value.isLoadingMore, "reload resets isLoadingMore")
        assertFalse(vm.state.value.loadMoreError, "reload resets loadMoreError")

        filtered.gates.last().complete(Unit)
        advanceUntilIdle()
        assertEquals(listOf("x"), vm.state.value.quizzes.map { it.id })

        filtered.gated = false
        vm.onAction(FeedAction.OnLoadMore)
        advanceUntilIdle()

        assertEquals(listOf("x", "y"), vm.state.value.quizzes.map { it.id }, "pagination resumed")
        assertEquals(listOf(0, 1, 0, 1), filtered.calls.map { it.page })
    }

    @Test
    fun aFailedFilteredReloadClearsTheKeptListAndShowsTheError() = runTest(dispatcher) {
        val feed = FakeFeedRepository()
        val filtered = FakeFilteredRepository()
        val official = QuizFilters(QuizOrigin.OFFICIAL, QuizSort.NEWEST)
        filtered.fail(official, 0, DataError.Remote.NO_INTERNET)

        val vm = viewModel(feed = feed, filtered = filtered)
        advanceUntilIdle()
        assertEquals(listOf("feed"), vm.state.value.quizzes.map { it.id })

        vm.onAction(FeedAction.OnOriginChange(QuizOrigin.OFFICIAL))
        advanceUntilIdle()

        val state = vm.state.value
        assertEquals(emptyList(), state.quizzes, "the old list must not survive under a new filter")
        assertEquals(FeedError.NO_INTERNET, state.error)
        assertEquals(QuizOrigin.OFFICIAL, state.filters.origin)
        assertTrue(state.isFiltered)
        assertFalse(state.isFromCache)
    }

    @Test
    fun resetReturnsToTheFeedFirstPage() = runTest(dispatcher) {
        val feed = FakeFeedRepository()
        val filtered = FakeFilteredRepository()
        val official = QuizFilters(QuizOrigin.OFFICIAL, QuizSort.NEWEST)
        filtered.succeed(official, 0, "official")

        val vm = viewModel(feed = feed, filtered = filtered)
        advanceUntilIdle()
        vm.onAction(FeedAction.OnOriginChange(QuizOrigin.OFFICIAL))
        advanceUntilIdle()

        vm.onAction(FeedAction.OnResetFilters)
        advanceUntilIdle()

        assertEquals(QuizFilters.ExploreDefault, vm.state.value.filters)
        assertFalse(vm.state.value.isFiltered)
        assertEquals(listOf(0, 0), feed.requestedPages, "reset reloads the feed from page 0")
        assertEquals(1, filtered.calls.size, "no extra filtered request after reset")
    }

    @Test
    fun mineIsResetToAllWhenTheSubjectDisappears() = runTest(dispatcher) {
        val feed = FakeFeedRepository()
        val filtered = FakeFilteredRepository()
        val mine = QuizFilters(QuizOrigin.MINE, QuizSort.NEWEST)
        filtered.succeed(mine, 0, "my-quiz")
        val profileSource = FakeProfileSource(profile(subject = "subject-1"))

        val vm = viewModel(feed = feed, filtered = filtered, profileSource = profileSource)
        advanceUntilIdle()
        assertTrue(vm.state.value.canFilterMine)

        vm.onAction(FeedAction.OnOriginChange(QuizOrigin.MINE))
        advanceUntilIdle()
        assertEquals("subject-1", filtered.calls.last().authorId)
        assertEquals(QuizOrigin.MINE, vm.state.value.filters.origin)

        // Logout: the subject goes from non-null to null.
        profileSource.profile.value = null
        advanceUntilIdle()

        assertEquals(QuizFilters.ExploreDefault, vm.state.value.filters)
        assertFalse(vm.state.value.canFilterMine)
        assertEquals(2, feed.requestedPages.count { it == 0 }, "the default feed is reloaded")
    }

    @Test
    fun aProfileWithoutSubjectCannotFilterMine() = runTest(dispatcher) {
        val feed = FakeFeedRepository()
        val filtered = FakeFilteredRepository()
        val profileSource = FakeProfileSource(profile(subject = null))

        val vm = viewModel(feed = feed, filtered = filtered, profileSource = profileSource)
        advanceUntilIdle()

        assertFalse(vm.state.value.canFilterMine, "a profile without sub has no author id")

        vm.onAction(FeedAction.OnOriginChange(QuizOrigin.MINE))
        advanceUntilIdle()

        assertEquals(QuizFilters.ExploreDefault, vm.state.value.filters)
        assertTrue(filtered.calls.isEmpty())
        assertEquals(listOf(0), feed.requestedPages)
    }

    @Test
    fun theListStaysVisibleWhileAFilteredReloadLoads() = runTest(dispatcher) {
        val feed = FakeFeedRepository()
        val filtered = FakeFilteredRepository().apply { gated = true }
        val official = QuizFilters(QuizOrigin.OFFICIAL, QuizSort.NEWEST)
        filtered.succeed(official, 0, "b")

        val vm = viewModel(feed = feed, filtered = filtered)
        advanceUntilIdle()

        vm.onAction(FeedAction.OnOriginChange(QuizOrigin.OFFICIAL))
        runCurrent()

        assertTrue(vm.state.value.isLoading)
        assertEquals(listOf("feed"), vm.state.value.quizzes.map { it.id }, "no white flash")
        assertFalse(vm.state.value.isLoading && vm.state.value.quizzes.isEmpty())

        filtered.gates.single().complete(Unit)
        advanceUntilIdle()
        assertEquals(listOf("b"), vm.state.value.quizzes.map { it.id })
    }

    @Test
    fun aFilterChangeAsksTheScreenToScrollBackToTheTop() = runTest(dispatcher) {
        val filtered = FakeFilteredRepository()
        val filters = QuizFilters(QuizOrigin.ALL, QuizSort.PLANT_COUNT)
        filtered.succeed(filters, 0, "a")

        val vm = viewModel(filtered = filtered)
        advanceUntilIdle()

        val events = mutableListOf<Unit>()
        backgroundScope.launch(dispatcher) {
            vm.scrollToTopEvents.collect { events += it }
        }
        runCurrent()

        vm.onAction(FeedAction.OnSortChange(QuizSort.PLANT_COUNT))
        runCurrent()

        assertTrue(events.isNotEmpty(), "the list must restart at the top")
    }

    @Test
    fun filteredPaginationKeepsTheSameFiltersWithoutMixing() = runTest(dispatcher) {
        val filtered = FakeFilteredRepository()
        val filters = QuizFilters(QuizOrigin.OFFICIAL, QuizSort.POPULAR)
        filtered.succeed(QuizFilters(QuizOrigin.OFFICIAL, QuizSort.NEWEST), 0, "a", totalPages = 2)
        filtered.succeed(filters, 0, "a", totalPages = 2)
        filtered.succeed(filters, 1, "b", totalPages = 2)

        val vm = viewModel(filtered = filtered)
        advanceUntilIdle()

        vm.onAction(FeedAction.OnOriginChange(QuizOrigin.OFFICIAL))
        advanceUntilIdle()
        vm.onAction(FeedAction.OnSortChange(QuizSort.POPULAR))
        advanceUntilIdle()

        vm.onAction(FeedAction.OnLoadMore)
        advanceUntilIdle()

        assertEquals(listOf("a", "b"), vm.state.value.quizzes.map { it.id })
        assertEquals(listOf(0, 1), filtered.calls.drop(1).map { it.page })
        assertTrue(filtered.calls.drop(1).all { it.filters == filters }, "pages never mix filter sets")
        assertTrue(vm.state.value.endReached)
        assertNull(vm.state.value.error)
    }
}
