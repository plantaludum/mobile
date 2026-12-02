package org.plantaludum.mobileapp.features.explore.presentation.feed

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import co.touchlab.kermit.Logger
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.plantaludum.mobileapp.core.auth.service.ProfileSource
import org.plantaludum.mobileapp.core.domain.DataError
import org.plantaludum.mobileapp.core.domain.Result
import org.plantaludum.mobileapp.core.domain.onError
import org.plantaludum.mobileapp.core.domain.onSuccess
import org.plantaludum.mobileapp.features.explore.domain.FilteredQuizRepository
import org.plantaludum.mobileapp.features.explore.domain.QuizFilters
import org.plantaludum.mobileapp.features.explore.domain.QuizOrigin
import org.plantaludum.mobileapp.features.explore.domain.QuizPage
import org.plantaludum.mobileapp.features.explore.domain.QuizRepository

private val PAGE_SIZE = QuizRepository.DEFAULT_PAGE_SIZE

/**
 * Explore state holder.
 *
 * The default filter set ([QuizFilters.ExploreDefault]) keeps the EXP-01 feed and its cache;
 * any other origin/sort goes through [FilteredQuizRepository], network only.
 *
 * Filter changes adopt the search screen's obsolescence token: the in-flight load is cancelled
 * and a late answer carrying an older token is dropped, so two filter sets can never mix.
 */
class FeedViewModel(
    private val quizRepository: QuizRepository,
    private val filteredQuizRepository: FilteredQuizRepository,
    private val profileSource: ProfileSource,
) : ViewModel() {

    private val _state = MutableStateFlow(FeedState())
    val state = _state.asStateFlow()

    /** One-shot "the list restarted": the screen scrolls back to the first item. */
    private val _scrollToTopEvents = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val scrollToTopEvents = _scrollToTopEvents.asSharedFlow()

    private var loadJob: Job? = null

    /**
     * Monotonic token identifying the request whose answer may be applied. Bumped on every
     * first-page query (filter change, reset, retry); a response carrying an older token is
     * dropped.
     */
    private var requestToken = 0

    /** Subject seen on the previous profile emission, to react to logout/account changes only. */
    private var lastSubject: String? = null

    init {
        observeProfile()
        loadFirstPage()
    }

    fun onAction(action: FeedAction) {
        when (action) {
            FeedAction.OnRetry -> retry()
            FeedAction.OnLoadMore -> loadNextPage()
            FeedAction.OnOpenFilters -> _state.update { it.copy(isFilterSheetOpen = true) }
            FeedAction.OnDismissFilters -> _state.update { it.copy(isFilterSheetOpen = false) }
            is FeedAction.OnOriginChange -> changeOrigin(action.origin)
            is FeedAction.OnSortChange -> changeFilters(_state.value.filters.copy(sort = action.sort))
            FeedAction.OnResetFilters, FeedAction.OnShowAllQuizzes -> resetFilters()
            FeedAction.OnSearchClick -> Logger.i { "Open search" }
            FeedAction.OnMenuClick -> Logger.i { "Open menu" }
            FeedAction.OnCreateQuiz -> Logger.i { "Create quiz" }
            // Handled by FeedScreenRoot (navigation).
            FeedAction.OnProfileClick -> Unit
        }
    }

    private fun changeOrigin(origin: QuizOrigin) {
        // "My quizzes" is only meaningful for an identifiable user; the sheet already hides it.
        if (origin == QuizOrigin.MINE && !_state.value.canFilterMine) return
        changeFilters(_state.value.filters.copy(origin = origin))
    }

    private fun changeFilters(filters: QuizFilters) {
        if (filters == _state.value.filters) return
        _state.update { it.copy(filters = filters) }
        reloadFirstPage()
    }

    private fun resetFilters() {
        _state.update {
            it.copy(filters = QuizFilters.ExploreDefault, isFilterSheetOpen = false)
        }
        reloadFirstPage()
    }

    /** Cancel whatever is in flight, restart at page 0 and send the list back to the top. */
    private fun reloadFirstPage() {
        _scrollToTopEvents.tryEmit(Unit)
        loadFirstPage(restart = true)
    }

    private fun retry() {
        if (_state.value.loadMoreError && _state.value.quizzes.isNotEmpty()) {
            _state.update { it.copy(loadMoreError = false) }
            loadNextPage()
        } else {
            // Same guard as before EXP-02B: a retry never stacks another first-page request.
            loadFirstPage()
        }
    }

    private fun loadFirstPage(restart: Boolean = false) {
        if (!restart && loadJob?.isActive == true) return
        if (restart) loadJob?.cancel()

        val token = ++requestToken
        loadJob = viewModelScope.launch {
            val filters = _state.value.filters
            _state.update {
                it.copy(
                    isLoading = true,
                    isLoadingMore = false,
                    error = null,
                    loadMoreError = false,
                )
            }
            val result = fetchFirstPage(filters)
            // A newer filter set owns the screen: this answer is obsolete.
            if (token != requestToken) return@launch
            result
                .onSuccess { page -> applyFirstPage(page) }
                .onError { error ->
                    Logger.e { "Failed to load quizzes: $error" }
                    _state.update {
                        it.copy(
                            // Never leave the previous filter's quizzes under the new choice:
                            // clearing makes the error state (and "See all quizzes") visible.
                            quizzes = emptyList(),
                            isLoading = false,
                            isLoadingMore = false,
                            hasLoaded = true,
                            error = error.toFeedError(),
                            isFromCache = false,
                            page = 0,
                            totalPages = 0,
                            endReached = false,
                        )
                    }
                }
        }
    }

    private suspend fun fetchFirstPage(filters: QuizFilters): Result<QuizPage, DataError.Remote> =
        if (filters == QuizFilters.ExploreDefault) {
            // Untouched Explorer: the EXP-01 feed keeps its cache and offline fallback.
            quizRepository.getQuizzes(page = 0, size = PAGE_SIZE)
        } else {
            filteredQuizRepository.getQuizzes(
                filters = filters,
                authorId = authorIdFor(filters),
                page = 0,
                size = PAGE_SIZE,
            )
        }

    private fun applyFirstPage(page: QuizPage) {
        _state.update {
            it.copy(
                quizzes = page.quizzes,
                isLoading = false,
                isLoadingMore = false,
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

        val token = requestToken
        val filters = current.filters
        loadJob = viewModelScope.launch {
            _state.update { it.copy(isLoadingMore = true) }
            val result = fetchNextPage(filters, current.page + 1)
            // A filter change since this page started: drop it rather than mixing lists.
            if (token != requestToken) return@launch
            result
                .onSuccess { page -> applyNextPage(page) }
                .onError { error ->
                    Logger.e { "Failed to load next quiz page: $error" }
                    // Non-blocking: the quizzes already on screen stay, the footer offers retry.
                    _state.update { it.copy(isLoadingMore = false, loadMoreError = true) }
                }
        }
    }

    private suspend fun fetchNextPage(
        filters: QuizFilters,
        page: Int,
    ): Result<QuizPage, DataError.Remote> =
        if (filters == QuizFilters.ExploreDefault) {
            quizRepository.getQuizzes(page = page, size = PAGE_SIZE)
        } else {
            filteredQuizRepository.getQuizzes(
                filters = filters,
                authorId = authorIdFor(filters),
                page = page,
                size = PAGE_SIZE,
            )
        }

    private fun applyNextPage(page: QuizPage) {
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

    private fun authorIdFor(filters: QuizFilters): String? =
        if (filters.origin == QuizOrigin.MINE) _state.value.profile?.subject else null

    private fun observeProfile() = profileSource.profile
        .onEach { profile ->
            val subject = profile?.subject
            val previousSubject = lastSubject
            _state.update { it.copy(profile = profile, canFilterMine = subject != null) }

            // "My quizzes" active and the signed-in user is lost or swapped (logout, session
            // expiry, another account): fall back to "All" and reload. Reacting to this
            // transition only — not to every profile emission — avoids a reload on refresh.
            if (_state.value.filters.origin == QuizOrigin.MINE && subject != previousSubject) {
                _state.update { it.copy(filters = it.filters.copy(origin = QuizOrigin.ALL)) }
                reloadFirstPage()
            }
            lastSubject = subject
        }
        .launchIn(viewModelScope)
}

private fun DataError.Remote.toFeedError(): FeedError = when (this) {
    DataError.Remote.NO_INTERNET -> FeedError.NO_INTERNET
    DataError.Remote.REQUEST_TIMEOUT -> FeedError.TIMEOUT
    DataError.Remote.SERVER -> FeedError.SERVER
    DataError.Remote.TOO_MANY_REQUESTS, DataError.Remote.SERIALIZATION, DataError.Remote.UNKNOWN -> FeedError.UNKNOWN
}
