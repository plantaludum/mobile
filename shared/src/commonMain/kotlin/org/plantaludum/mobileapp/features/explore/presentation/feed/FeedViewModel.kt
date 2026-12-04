package org.plantaludum.mobileapp.features.explore.presentation.feed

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

private val PAGE_SIZE = QuizRepository.DEFAULT_PAGE_SIZE

/**
 * Explore state holder: the EXP-01 discovery feed, untouched.
 *
 * Explorer has no filter or sort controls (user decision 2026-12-04, PLANT-47): it always loads
 * the default feed (`createdAt DESC`, cache and offline fallback included). Filters and sorting
 * live only in the Search tab.
 */
class FeedViewModel(
    private val quizRepository: QuizRepository,
    private val profileSource: ProfileSource,
) : ViewModel() {

    private val _state = MutableStateFlow(FeedState())
    val state = _state.asStateFlow()

    private var loadJob: Job? = null

    init {
        observeProfile()
        loadFirstPage()
    }

    fun onAction(action: FeedAction) {
        when (action) {
            FeedAction.OnRetry -> retry()
            FeedAction.OnLoadMore -> loadNextPage()
            FeedAction.OnSearchClick -> Logger.i { "Open search" }
            FeedAction.OnMenuClick -> Logger.i { "Open menu" }
            FeedAction.OnCreateQuiz -> Logger.i { "Create quiz" }
            // Handled by FeedScreenRoot (navigation).
            FeedAction.OnProfileClick -> Unit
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

    private fun observeProfile() = profileSource.profile
        .onEach { profile -> _state.update { it.copy(profile = profile) } }
        .launchIn(viewModelScope)
}

private fun DataError.Remote.toFeedError(): FeedError = when (this) {
    DataError.Remote.NO_INTERNET -> FeedError.NO_INTERNET
    DataError.Remote.REQUEST_TIMEOUT -> FeedError.TIMEOUT
    DataError.Remote.SERVER -> FeedError.SERVER
    DataError.Remote.TOO_MANY_REQUESTS, DataError.Remote.SERIALIZATION, DataError.Remote.UNKNOWN -> FeedError.UNKNOWN
}
