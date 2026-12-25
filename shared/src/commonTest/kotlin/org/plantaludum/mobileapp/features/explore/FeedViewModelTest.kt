package org.plantaludum.mobileapp.features.explore

import org.plantaludum.mobileapp.core.network.FakeConnectionRestored
import org.plantaludum.mobileapp.features.favorites.FakeFavoriteRepository
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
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
import org.plantaludum.mobileapp.features.explore.domain.Quiz
import org.plantaludum.mobileapp.features.explore.domain.QuizPage
import org.plantaludum.mobileapp.features.explore.domain.QuizRepository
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

@OptIn(ExperimentalCoroutinesApi::class)
class FeedViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private class FakeProfileSource : ProfileSource {
        override val profile = MutableStateFlow<UserProfile?>(null)
    }

    private class FakeQuizRepository(
        val pages: MutableMap<Int, Result<QuizPage, DataError.Remote>> = mutableMapOf(),
    ) : QuizRepository {
        val requestedPages = mutableListOf<Int>()
        var gate: CompletableDeferred<Unit>? = null

        override suspend fun getQuizzes(page: Int, size: Int): Result<QuizPage, DataError.Remote> {
            requestedPages += page
            gate?.await()
            return pages[page] ?: Result.Error(DataError.Remote.NO_INTERNET)
        }
    }

    private fun quiz(id: String) = Quiz(
        id = id,
        name = "Quiz $id",
        species = listOf(QuizSpecies("1", "Sci 1", "Vern 1")),
        createdAt = "2026-01-01T10:00:00",
    )

    private fun page(vararg ids: String, page: Int = 0, totalPages: Int = 1, fromCache: Boolean = false) =
        Result.Success(QuizPage(ids.map { quiz(it) }, page, totalPages, fromCache))

    @Test
    fun startsInLoadingThenShowsTheList() = runTest(dispatcher) {
        val gate = CompletableDeferred<Unit>()
        val repo = FakeQuizRepository(mutableMapOf(0 to page("a"))).apply { this.gate = gate }
        val viewModel = FeedViewModel(repo, FakeProfileSource(), FakeFavoriteRepository())

        runCurrent()
        assertTrue(viewModel.state.value.isLoading)
        assertFalse(viewModel.state.value.hasLoaded)

        gate.complete(Unit)
        advanceUntilIdle()

        assertEquals(listOf("a"), viewModel.state.value.quizzes.map { it.id })
        assertFalse(viewModel.state.value.isLoading)
        assertTrue(viewModel.state.value.hasLoaded)
        assertTrue(viewModel.state.value.endReached)
        assertNull(viewModel.state.value.error)
    }

    @Test
    fun emptyCatalogueShowsTheEmptyState() = runTest(dispatcher) {
        val repo = FakeQuizRepository(mutableMapOf(0 to Result.Success(QuizPage(emptyList(), 0, 0))))
        val viewModel = FeedViewModel(repo, FakeProfileSource(), FakeFavoriteRepository())

        advanceUntilIdle()

        assertTrue(viewModel.state.value.isEmpty)
        assertFalse(viewModel.state.value.isLoading)
        assertNull(viewModel.state.value.error)
    }

    @Test
    fun errorThenRetryRecovers() = runTest(dispatcher) {
        val repo = FakeQuizRepository(mutableMapOf(0 to Result.Error(DataError.Remote.NO_INTERNET)))
        val viewModel = FeedViewModel(repo, FakeProfileSource(), FakeFavoriteRepository())

        advanceUntilIdle()
        assertEquals(FeedError.NO_INTERNET, viewModel.state.value.error)
        assertFalse(viewModel.state.value.isEmpty)

        repo.pages[0] = page("a")
        viewModel.onAction(FeedAction.OnRetry)
        advanceUntilIdle()

        assertNull(viewModel.state.value.error)
        assertEquals(listOf("a"), viewModel.state.value.quizzes.map { it.id })
    }

    @Test
    fun loadMoreAppendsTheNextPageAndStopsAtTheEnd() = runTest(dispatcher) {
        val repo = FakeQuizRepository(
            mutableMapOf(
                0 to page("a", page = 0, totalPages = 2),
                1 to page("b", page = 1, totalPages = 2),
            )
        )
        val viewModel = FeedViewModel(repo, FakeProfileSource(), FakeFavoriteRepository())
        advanceUntilIdle()
        assertFalse(viewModel.state.value.endReached)

        viewModel.onAction(FeedAction.OnLoadMore)
        advanceUntilIdle()

        assertEquals(listOf("a", "b"), viewModel.state.value.quizzes.map { it.id })
        assertTrue(viewModel.state.value.endReached)

        viewModel.onAction(FeedAction.OnLoadMore)
        advanceUntilIdle()
        assertEquals(listOf(0, 1), repo.requestedPages, "no request past the last page")
    }

    @Test
    fun theListKeepsTheOrderOfTheRepositoryWhateverTheCreationDates() = runTest(dispatcher) {
        fun quizOf(id: String, createdAt: String) = quiz(id).copy(createdAt = createdAt)
        val repo = FakeQuizRepository(
            mutableMapOf(
                0 to Result.Success(QuizPage(listOf(quizOf("old-french", "2025-01-01T10:00:00"), quizOf("english", "2026-02-01T10:00:00")), 0, 2)),
                1 to Result.Success(QuizPage(listOf(quizOf("recent-finnish", "2026-03-01T10:00:00"), quizOf("no-language", "2024-01-01T10:00:00")), 1, 2)),
            )
        )
        val viewModel = FeedViewModel(repo, FakeProfileSource(), FakeFavoriteRepository())
        advanceUntilIdle()
        assertEquals(listOf("old-french", "english"), viewModel.state.value.quizzes.map { it.id })

        viewModel.onAction(FeedAction.OnLoadMore)
        advanceUntilIdle()

        assertEquals(listOf("old-french", "english", "recent-finnish", "no-language"), viewModel.state.value.quizzes.map { it.id })
    }

    @Test
    fun loadMoreErrorKeepsTheListAndRetries() = runTest(dispatcher) {
        val repo = FakeQuizRepository(
            mutableMapOf(
                0 to page("a", page = 0, totalPages = 2),
                1 to Result.Error(DataError.Remote.SERVER),
            )
        )
        val viewModel = FeedViewModel(repo, FakeProfileSource(), FakeFavoriteRepository())
        advanceUntilIdle()

        viewModel.onAction(FeedAction.OnLoadMore)
        advanceUntilIdle()

        assertEquals(listOf("a"), viewModel.state.value.quizzes.map { it.id })
        assertTrue(viewModel.state.value.loadMoreError)
        assertFalse(viewModel.state.value.isLoadingMore)
        assertNull(viewModel.state.value.error)

        repo.pages[1] = page("b", page = 1, totalPages = 2)
        viewModel.onAction(FeedAction.OnRetry)
        advanceUntilIdle()

        assertFalse(viewModel.state.value.loadMoreError)
        assertEquals(listOf("a", "b"), viewModel.state.value.quizzes.map { it.id })
    }

    @Test
    fun cacheServedListIsFlaggedAsSaved() = runTest(dispatcher) {
        val repo = FakeQuizRepository(
            mutableMapOf(0 to page("a", fromCache = true))
        )
        val viewModel = FeedViewModel(repo, FakeProfileSource(), FakeFavoriteRepository())

        advanceUntilIdle()

        assertTrue(viewModel.state.value.isFromCache)
        assertEquals(listOf("a"), viewModel.state.value.quizzes.map { it.id })
    }

    @Test
    fun cardsShowTheSharedFavoriteStateAndToggleIt() = runTest(dispatcher) {
        val repo = FakeQuizRepository(mutableMapOf(0 to page("a", "b")))
        val favorites = FakeFavoriteRepository(initial = setOf("a"))
        val viewModel = FeedViewModel(repo, FakeProfileSource(), favorites)

        advanceUntilIdle()
        assertEquals(setOf("a"), viewModel.state.value.favoriteIds)
        assertEquals(listOf("a", "b"), favorites.snapshots)

        viewModel.onAction(FeedAction.OnToggleFavorite(quiz("a")))
        advanceUntilIdle()

        assertEquals(listOf("a"), favorites.toggled)
        assertEquals(emptySet(), viewModel.state.value.favoriteIds)
        assertEquals(listOf("a", "b"), viewModel.state.value.quizzes.map { it.id })
    }

    // --- Connection restored ---

    private val connection = FakeConnectionRestored()

    private fun feed(repo: FakeQuizRepository) = FeedViewModel(repo, FakeProfileSource(), FakeFavoriteRepository(), connection)

    @Test
    fun freshContentIsNotLoadedAgainWhenTheConnectionIsRestored() = runTest(dispatcher) {
        val repo = FakeQuizRepository(mutableMapOf(0 to page("a")))
        val viewModel = feed(repo)
        advanceUntilIdle()
        val before = viewModel.state.value

        connection.restore()
        advanceUntilIdle()

        assertEquals(listOf(0), repo.requestedPages)
        assertEquals(before, viewModel.state.value)
    }

    @Test
    fun savedContentIsReplacedByTheFreshFirstPageWhenTheConnectionIsRestored() = runTest(dispatcher) {
        val repo = FakeQuizRepository(
            mutableMapOf(0 to page("a", totalPages = 2, fromCache = true), 1 to page("b", page = 1, totalPages = 2, fromCache = true)),
        )
        val viewModel = feed(repo)
        advanceUntilIdle()
        viewModel.onAction(FeedAction.OnLoadMore)
        advanceUntilIdle()
        assertEquals(listOf("a", "b"), viewModel.state.value.quizzes.map { it.id })

        repo.pages[0] = page("c", "d")
        connection.restore()
        advanceUntilIdle()

        assertEquals(listOf(0, 1, 0), repo.requestedPages)
        assertEquals(listOf("c", "d"), viewModel.state.value.quizzes.map { it.id })
        assertFalse(viewModel.state.value.isFromCache)
        assertEquals(1, viewModel.state.value.listResets)
    }

    @Test
    fun aReloadThatFailsLeavesTheSavedListAsItWas() = runTest(dispatcher) {
        val repo = FakeQuizRepository(
            mutableMapOf(0 to page("a", totalPages = 2, fromCache = true), 1 to page("b", page = 1, totalPages = 2, fromCache = true)),
        )
        val viewModel = feed(repo)
        advanceUntilIdle()
        viewModel.onAction(FeedAction.OnLoadMore)
        advanceUntilIdle()
        val before = viewModel.state.value

        // The repository falls back to its saved first page.
        connection.restore()
        advanceUntilIdle()
        assertEquals(before, viewModel.state.value)

        repo.pages[0] = Result.Error(DataError.Remote.SERVER)
        connection.restore()
        advanceUntilIdle()
        assertEquals(before, viewModel.state.value)
    }

    @Test
    fun theErrorStateLoadsTheFirstPageWhenTheConnectionIsRestored() = runTest(dispatcher) {
        val repo = FakeQuizRepository(mutableMapOf(0 to Result.Error(DataError.Remote.NO_INTERNET)))
        val viewModel = feed(repo)
        advanceUntilIdle()
        assertEquals(FeedError.NO_INTERNET, viewModel.state.value.error)

        repo.pages[0] = page("a")
        connection.restore()
        advanceUntilIdle()

        assertNull(viewModel.state.value.error)
        assertEquals(listOf("a"), viewModel.state.value.quizzes.map { it.id })
    }

    @Test
    fun aFailedNextPageIsTheOnlyPageRequestedWhenTheConnectionIsRestored() = runTest(dispatcher) {
        val repo = FakeQuizRepository(mutableMapOf(0 to page("a", totalPages = 2)))
        val viewModel = feed(repo)
        advanceUntilIdle()
        viewModel.onAction(FeedAction.OnLoadMore)
        advanceUntilIdle()
        assertTrue(viewModel.state.value.loadMoreError)

        repo.pages[1] = page("b", page = 1, totalPages = 2)
        connection.restore()
        advanceUntilIdle()

        assertEquals(listOf(0, 1, 1), repo.requestedPages)
        assertEquals(listOf("a", "b"), viewModel.state.value.quizzes.map { it.id })
        assertEquals(0, viewModel.state.value.listResets)
    }
}
