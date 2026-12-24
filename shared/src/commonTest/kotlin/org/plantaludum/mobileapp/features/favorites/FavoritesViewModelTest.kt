package org.plantaludum.mobileapp.features.favorites

import org.plantaludum.mobileapp.core.network.FakeConnectionRestored
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.plantaludum.mobileapp.core.domain.DataError
import org.plantaludum.mobileapp.core.domain.Result
import org.plantaludum.mobileapp.features.explore.domain.QuizPage
import org.plantaludum.mobileapp.features.explore.presentation.feed.FeedError
import org.plantaludum.mobileapp.features.favorites.presentation.FavoritesAction
import org.plantaludum.mobileapp.features.favorites.presentation.FavoritesViewModel
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class FavoritesViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    @BeforeTest
    fun setUp() = Dispatchers.setMain(dispatcher)

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private fun ids(range: IntRange) = range.map { "q$it" }

    private fun page(ids: List<String>, page: Int, totalPages: Int) =
        Result.Success(QuizPage(ids.map(::quiz), page, totalPages))

    @Test
    fun anonymousListsTheLocalStoreWithoutNetwork() = runTest(dispatcher) {
        val favorites = FakeFavoriteRepository(initial = setOf("a", "b"), anonymousCards = listOf(quiz("a"), quiz("b")))
        val viewModel = FavoritesViewModel(favorites, FakeProfileSource(null))

        advanceUntilIdle()

        assertEquals(listOf("a", "b"), viewModel.state.value.visibleQuizzes.map { it.id })
        assertTrue(viewModel.state.value.endReached)
        assertFalse(viewModel.state.value.isFromCache)
        assertEquals(emptyList(), favorites.requestedPages)
        assertEquals(0, favorites.syncCalls)
    }

    @Test
    fun signedInSyncsThenShowsTheServerOrder() = runTest(dispatcher) {
        val favorites = FakeFavoriteRepository(initial = setOf("b", "a")).apply { pages[0] = page(listOf("b", "a"), 0, 1) }
        val viewModel = FavoritesViewModel(favorites, FakeProfileSource("user-1"))

        advanceUntilIdle()

        assertEquals(1, favorites.syncCalls)
        assertEquals(listOf("b", "a"), viewModel.state.value.visibleQuizzes.map { it.id })
        assertTrue(viewModel.state.value.endReached)
    }

    @Test
    fun aRemovedFavoriteDisappearsAtOnce() = runTest(dispatcher) {
        val favorites = FakeFavoriteRepository(initial = setOf("a", "b")).apply { pages[0] = page(listOf("a", "b"), 0, 1) }
        val viewModel = FavoritesViewModel(favorites, FakeProfileSource("user-1"))
        advanceUntilIdle()

        viewModel.onAction(FavoritesAction.OnToggleFavorite(quiz("a")))
        advanceUntilIdle()

        assertEquals(listOf("b"), viewModel.state.value.visibleQuizzes.map { it.id })
        assertEquals(listOf(0), favorites.requestedPages)
    }

    @Test
    fun paginationAfterARemovalSkipsThePageThatBringsNothingNew() = runTest(dispatcher) {
        val all = ids(1..25)
        val favorites = FakeFavoriteRepository(initial = all.toSet()).apply {
            pages[0] = page(all.take(20), 0, 2)
            pages[1] = page(all.drop(20), 1, 2)
        }
        val viewModel = FavoritesViewModel(favorites, FakeProfileSource("user-1"))
        advanceUntilIdle()

        viewModel.onAction(FavoritesAction.OnToggleFavorite(quiz("q1")))
        advanceUntilIdle()
        viewModel.onAction(FavoritesAction.OnLoadMore)
        advanceUntilIdle()

        assertEquals(listOf(0, 0, 1), favorites.requestedPages)
        assertEquals(all.drop(1), viewModel.state.value.visibleQuizzes.map { it.id })
        assertTrue(viewModel.state.value.endReached)
        assertFalse(viewModel.state.value.isLoadingMore)
    }

    @Test
    fun anEmptyListIsTheEmptyStateNotAnError() = runTest(dispatcher) {
        val favorites = FakeFavoriteRepository().apply { pages[0] = page(emptyList(), 0, 0) }
        val viewModel = FavoritesViewModel(favorites, FakeProfileSource("user-1"))
        advanceUntilIdle()

        assertTrue(viewModel.state.value.isEmpty)
        assertNull(viewModel.state.value.error)
    }

    @Test
    fun offlineWithLocalSnapshotsFallsBackWithTheBanner() = runTest(dispatcher) {
        val favorites = FakeFavoriteRepository(initial = setOf("a"), anonymousCards = listOf(quiz("a")))
        val viewModel = FavoritesViewModel(favorites, FakeProfileSource("user-1"))
        advanceUntilIdle()

        assertTrue(viewModel.state.value.isFromCache)
        assertEquals(listOf("a"), viewModel.state.value.visibleQuizzes.map { it.id })
        assertNull(viewModel.state.value.error)
    }

    @Test
    fun offlineWithoutSnapshotIsAnErrorThatRetryRecovers() = runTest(dispatcher) {
        val favorites = FakeFavoriteRepository(initial = setOf("a"))
        val viewModel = FavoritesViewModel(favorites, FakeProfileSource("user-1"))
        advanceUntilIdle()
        assertEquals(FeedError.NO_INTERNET, viewModel.state.value.error)

        favorites.pages[0] = page(listOf("a"), 0, 1)
        viewModel.onAction(FavoritesAction.OnRetry)
        advanceUntilIdle()

        assertNull(viewModel.state.value.error)
        assertEquals(listOf("a"), viewModel.state.value.visibleQuizzes.map { it.id })
        assertEquals(2, favorites.syncCalls)
    }

    @Test
    fun anAccountChangeReloadsTheList() = runTest(dispatcher) {
        val profile = FakeProfileSource("user-1")
        val favorites = FakeFavoriteRepository(initial = setOf("a", "b")).apply { pages[0] = page(listOf("a"), 0, 1) }
        val viewModel = FavoritesViewModel(favorites, profile)
        advanceUntilIdle()

        favorites.pages[0] = page(listOf("b"), 0, 1)
        profile.signIn("user-2")
        advanceUntilIdle()

        assertEquals(listOf("b"), viewModel.state.value.visibleQuizzes.map { it.id })
        assertEquals(listOf(0, 0), favorites.requestedPages)
    }

    @Test
    fun aFailedNextPageKeepsTheListAndOffersRetry() = runTest(dispatcher) {
        val all = ids(1..25)
        val favorites = FakeFavoriteRepository(initial = all.toSet()).apply { pages[0] = page(all.take(20), 0, 2) }
        val viewModel = FavoritesViewModel(favorites, FakeProfileSource("user-1"))
        advanceUntilIdle()

        viewModel.onAction(FavoritesAction.OnLoadMore)
        advanceUntilIdle()
        assertTrue(viewModel.state.value.loadMoreError)
        assertEquals(20, viewModel.state.value.visibleQuizzes.size)

        favorites.pages[1] = page(all.drop(20), 1, 2)
        viewModel.onAction(FavoritesAction.OnRetry)
        advanceUntilIdle()
        assertEquals(25, viewModel.state.value.visibleQuizzes.size)
    }

    // --- Connection restored ---

    private val connection = FakeConnectionRestored()

    /** A signed-in screen on the stored favorite "a", because the server list failed. */
    private fun savedFavorites() = FakeFavoriteRepository(initial = setOf("a", "b"), anonymousCards = listOf(quiz("a")))

    @Test
    fun theServerListIsNotLoadedAgainWhenTheConnectionIsRestored() = runTest(dispatcher) {
        val favorites = FakeFavoriteRepository(initial = setOf("a")).apply { pages[0] = page(listOf("a"), 0, 1) }
        val viewModel = FavoritesViewModel(favorites, FakeProfileSource("user-1"), connection)
        advanceUntilIdle()
        val before = viewModel.state.value

        connection.restore()
        advanceUntilIdle()

        assertEquals(listOf(0), favorites.requestedPages)
        assertEquals(before, viewModel.state.value)
    }

    @Test
    fun theStoredFavoritesAreReplacedByTheServerListWhenTheConnectionIsRestored() = runTest(dispatcher) {
        val favorites = savedFavorites()
        val viewModel = FavoritesViewModel(favorites, FakeProfileSource("user-1"), connection)
        advanceUntilIdle()
        assertTrue(viewModel.state.value.isFromCache)
        assertEquals(listOf("a"), viewModel.state.value.visibleQuizzes.map { it.id })

        favorites.pages[0] = page(listOf("b", "a"), 0, 1)
        connection.restore()
        advanceUntilIdle()

        assertEquals(listOf(0, 0), favorites.requestedPages)
        assertEquals(listOf("b", "a"), viewModel.state.value.visibleQuizzes.map { it.id })
        assertFalse(viewModel.state.value.isFromCache)
    }

    @Test
    fun aReloadThatFailsLeavesTheStoredFavorites() = runTest(dispatcher) {
        val favorites = savedFavorites()
        val viewModel = FavoritesViewModel(favorites, FakeProfileSource("user-1"), connection)
        advanceUntilIdle()
        val before = viewModel.state.value

        connection.restore()
        advanceUntilIdle()

        assertEquals(before, viewModel.state.value)
    }

    @Test
    fun theErrorStateLoadsTheServerListWhenTheConnectionIsRestored() = runTest(dispatcher) {
        val favorites = FakeFavoriteRepository(initial = setOf("a"))
        val viewModel = FavoritesViewModel(favorites, FakeProfileSource("user-1"), connection)
        advanceUntilIdle()
        assertEquals(FeedError.NO_INTERNET, viewModel.state.value.error)

        favorites.pages[0] = page(listOf("a"), 0, 1)
        connection.restore()
        advanceUntilIdle()

        assertNull(viewModel.state.value.error)
        assertEquals(listOf("a"), viewModel.state.value.visibleQuizzes.map { it.id })
    }

    @Test
    fun theLocalListOfAnAnonymousUserIsNotLoadedAgain() = runTest(dispatcher) {
        val favorites = FakeFavoriteRepository(initial = setOf("a"), anonymousCards = listOf(quiz("a")))
        val viewModel = FavoritesViewModel(favorites, FakeProfileSource(null), connection)
        advanceUntilIdle()

        connection.restore()
        advanceUntilIdle()

        assertEquals(emptyList(), favorites.requestedPages)
        assertEquals(0, favorites.syncCalls)
        assertEquals(listOf("a"), viewModel.state.value.visibleQuizzes.map { it.id })
    }
}
