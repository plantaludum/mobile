package org.plantaludum.mobileapp.features.explore.presentation.feed

import org.plantaludum.mobileapp.core.network.ConnectionRestored
import org.plantaludum.mobileapp.core.network.NoConnectionRestored
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import co.touchlab.kermit.Logger
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.plantaludum.mobileapp.core.auth.service.ProfileSource
import org.plantaludum.mobileapp.core.domain.DataError
import org.plantaludum.mobileapp.core.domain.onError
import org.plantaludum.mobileapp.core.domain.onSuccess
import org.plantaludum.mobileapp.features.explore.domain.QuizPage
import org.plantaludum.mobileapp.features.explore.domain.QuizRepository
import org.plantaludum.mobileapp.features.favorites.domain.FavoriteRepository

private val PAGE_SIZE = QuizRepository.DEFAULT_PAGE_SIZE

/**
 * Explore state holder: the default discovery feed.
 *
 * Explorer has no filter or sort controls (user decision 2026-12-04, PLANT-47): it always loads
 * the default feed (order of the server, cache and offline fallback included). Filters and sorting
 * live only in the Search tab.
 */
class FeedViewModel(
    private val quizRepository: QuizRepository,
    private val profileSource: ProfileSource,
    private val favoriteRepository: FavoriteRepository,
    private val connection: ConnectionRestored = NoConnectionRestored,
) : ViewModel() {

    private val _state = MutableStateFlow(FeedState())
    val state = _state.asStateFlow()

    private var loadJob: Job? = null

    init {
        observeProfile()
        observeFavorites()
        loadFirstPage()
        connection.restored.onEach { reloadAfterRestoredConnection() }.launchIn(viewModelScope)
    }

    fun onAction(action: FeedAction) {
        when (action) {
            FeedAction.OnRetry -> retry()
            FeedAction.OnLoadMore -> loadNextPage()
            FeedAction.OnSearchClick -> Logger.i { "Open search" }
            // Handled by FeedScreenRoot (navigation).
            FeedAction.OnMenuClick, FeedAction.OnProfileClick, FeedAction.OnFavoritesClick, FeedAction.OnCreateQuiz, is FeedAction.OnQuizClick, is FeedAction.OnAuthorClick -> Unit
            is FeedAction.OnToggleFavorite -> viewModelScope.launch { favoriteRepository.toggle(action.quiz) }
        }
    }

    private fun retry() {
        if (_state.value.loadMoreError && _state.value.quizzes.isNotEmpty()) {
            _state.update { it.copy(loadMoreError = false) }
            loadNextPage()
        } else {
            loadFirstPage()
        }
    }

    /** A list received from the server stays as it is: only a fallback or a failure is loaded again. */
    private fun reloadAfterRestoredConnection() {
        val current = _state.value
        when {
            current.isFromCache && current.quizzes.isNotEmpty() -> replaceSavedList()
            current.error != null -> loadFirstPage()
            current.loadMoreError -> retry()
        }
    }

    /**
     * Loads the first page behind the saved list and shows it only when it comes from the server:
     * a reload that fails leaves the saved list, its pages and its position as they were.
     */
    private fun replaceSavedList() {
        if (loadJob?.isActive == true) return
        loadJob = viewModelScope.launch {
            quizRepository
                .getQuizzes(page = 0, size = PAGE_SIZE)
                .onSuccess { page ->
                    if (!page.isFromCache) {
                        applyFirstPage(page)
                        _state.update { it.copy(listResets = it.listResets + 1) }
                    }
                }
        }
    }

    private fun loadFirstPage() {
        if (loadJob?.isActive == true) return
        loadJob = viewModelScope.launch {
            _state.update { it.copy(isLoading = true, error = null, loadMoreError = false) }
            quizRepository
                .getQuizzes(page = 0, size = PAGE_SIZE)
                .onSuccess { page -> applyFirstPage(page) }
                .onError { error ->
                    Logger.e { "Failed to load quizzes: $error" }
                    _state.update {
                        it.copy(isLoading = false, hasLoaded = true, error = error.toFeedError())
                    }
                }
        }
    }

    private fun applyFirstPage(page: QuizPage) {
        rememberFavoriteSnapshots(page)
        _state.update {
            it.copy(
                quizzes = page.quizzes,
                isLoading = false,
                hasLoaded = true,
                error = null,
                loadMoreError = false,
                page = page.page,
                totalPages = page.totalPages,
                endReached = page.page + 1 >= page.totalPages,
                isFromCache = page.isFromCache,
            )
        }
    }

    private fun loadNextPage() {
        val current = _state.value
        if (current.isLoading || current.isLoadingMore || current.endReached || current.loadMoreError) return
        // Nothing on screen means there is no page to extend (error/empty state).
        if (current.quizzes.isEmpty()) return
        loadJob = viewModelScope.launch {
            _state.update { it.copy(isLoadingMore = true) }
            quizRepository
                .getQuizzes(page = current.page + 1, size = PAGE_SIZE)
                .onSuccess { page -> applyNextPage(page) }
                .onError { error ->
                    Logger.e { "Failed to load next quiz page: $error" }
                    // Non-blocking: the quizzes already on screen stay, the footer offers retry.
                    _state.update { it.copy(isLoadingMore = false, loadMoreError = true) }
                }
        }
    }

    private fun applyNextPage(page: QuizPage) {
        rememberFavoriteSnapshots(page)
        _state.update { state ->
            state.copy(
                quizzes = (state.quizzes + page.quizzes).distinctBy { it.id },
                isLoadingMore = false,
                loadMoreError = false,
                page = page.page,
                totalPages = page.totalPages,
                // A cache-served page can be empty past the cached end: stop cleanly.
                endReached = page.quizzes.isEmpty() || page.page + 1 >= page.totalPages,
                isFromCache = state.isFromCache || page.isFromCache,
            )
        }
    }

    // A favorite pulled from another device only has its id: seeing its card here stores the
    // snapshot that the offline favorites list needs.
    private fun rememberFavoriteSnapshots(page: QuizPage) {
        viewModelScope.launch { favoriteRepository.rememberSnapshots(page.quizzes) }
    }

    private fun observeFavorites() = favoriteRepository.favoriteIds
        .onEach { ids -> _state.update { it.copy(favoriteIds = ids) } }
        .launchIn(viewModelScope)

    private fun observeProfile() = profileSource.profile
        .onEach { profile -> _state.update { it.copy(profile = profile) } }
        .launchIn(viewModelScope)
}

internal fun DataError.Remote.toFeedError(): FeedError = when (this) {
    DataError.Remote.NO_INTERNET -> FeedError.NO_INTERNET
    DataError.Remote.REQUEST_TIMEOUT -> FeedError.TIMEOUT
    DataError.Remote.SERVER -> FeedError.SERVER
    DataError.Remote.TOO_MANY_REQUESTS, DataError.Remote.SERIALIZATION, DataError.Remote.UNKNOWN -> FeedError.UNKNOWN
}
