package org.plantaludum.mobileapp.features.search.presentation.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import co.touchlab.kermit.Logger
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.plantaludum.mobileapp.core.domain.DataError
import org.plantaludum.mobileapp.core.domain.onError
import org.plantaludum.mobileapp.core.domain.onSuccess
import org.plantaludum.mobileapp.features.explore.domain.QuizPage
import org.plantaludum.mobileapp.features.explore.domain.QuizRepository
import org.plantaludum.mobileapp.features.search.domain.SearchQuizRepository

private val PAGE_SIZE = QuizRepository.DEFAULT_PAGE_SIZE

/**
 * Search state holder.
 *
 * - debounce: one request per typing pause ([SearchState.DEBOUNCE_MILLIS]);
 * - threshold: fewer than [SearchState.MIN_TERM_LENGTH] significant characters never query;
 * - obsolescence: every query change cancels the in-flight request and bumps [requestToken],
 *   so a late answer for an old term can never be applied;
 * - server-driven only: no local filtering, no sorting, no access to the Explorer cache —
 *   permissions and ordering come from the API exactly like the feed.
 */
class SearchViewModel(
    private val searchQuizRepository: SearchQuizRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(SearchState())
    val state = _state.asStateFlow()

    private var debounceJob: Job? = null
    private var searchJob: Job? = null

    /**
     * Monotonic token identifying the request whose answer may be applied. Bumped on every
     * text change and every new first-page query; a response carrying an older token is dropped.
     */
    private var requestToken = 0

    fun onAction(action: SearchAction) {
        when (action) {
            is SearchAction.OnQueryChange -> onQueryChange(action.query)
            SearchAction.OnRetry -> retry()
            SearchAction.OnLoadMore -> loadNextPage()
        }
    }

    private fun onQueryChange(rawQuery: String) {
        val query = rawQuery.take(SearchState.MAX_QUERY_LENGTH)

        // The text changed: whatever was in flight belongs to the previous term.
        debounceJob?.cancel()
        debounceJob = null
        searchJob?.cancel()
        searchJob = null
        requestToken++

        val term = query.trim()
        if (term.length < SearchState.MIN_TERM_LENGTH) {
            // Empty (invitation) or one character (too short): drop results, no request.
            _state.update {
                it.copy(
                    query = query,
                    term = null,
                    quizzes = emptyList(),
                    isLoading = false,
                    isLoadingMore = false,
                    error = null,
                    loadMoreError = false,
                    hasLoaded = false,
                    page = 0,
                    totalPages = 0,
                    endReached = false,
                )
            }
            return
        }

        // Keep the current list visible for the short debounce window, then replace it.
        _state.update { it.copy(query = query) }
        debounceJob = viewModelScope.launch {
            delay(SearchState.DEBOUNCE_MILLIS)
            searchFirstPage(term)
        }
    }

    private fun searchFirstPage(term: String) {
        debounceJob = null
        val token = ++requestToken
        _state.update {
            it.copy(
                term = term,
                quizzes = emptyList(),
                isLoading = true,
                isLoadingMore = false,
                error = null,
                loadMoreError = false,
                hasLoaded = false,
                page = 0,
                totalPages = 0,
                endReached = false,
            )
        }
        searchJob = viewModelScope.launch {
            val result = searchQuizRepository.searchQuizzes(term, page = 0, size = PAGE_SIZE)
            // Only the latest query may write state: an old answer is ignored.
            if (token != requestToken) return@launch
            result
                .onSuccess { page -> applyFirstPage(page) }
                .onError { error ->
                    Logger.e { "Quiz search failed for \"$term\": $error" }
                    _state.update {
                        it.copy(isLoading = false, hasLoaded = true, error = error.toSearchError())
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
                endReached = page.quizzes.isEmpty() || page.page + 1 >= page.totalPages,
            )
        }
    }

    private fun loadNextPage() {
        val current = _state.value
        val term = current.term ?: return
        if (current.isLoading || current.isLoadingMore || current.endReached || current.loadMoreError) return
        if (current.quizzes.isEmpty()) return

        val token = requestToken
        searchJob = viewModelScope.launch {
            _state.update { it.copy(isLoadingMore = true) }
            val result = searchQuizRepository.searchQuizzes(term, page = current.page + 1, size = PAGE_SIZE)
            if (token != requestToken) return@launch
            result
                .onSuccess { page -> applyNextPage(page) }
                .onError { error ->
                    Logger.e { "Failed to load the next search page: $error" }
                    // Non-blocking: the results already on screen stay, the footer offers retry.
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
                // An empty page past the last one stops the scroll cleanly.
                endReached = page.quizzes.isEmpty() || page.page + 1 >= page.totalPages,
            )
        }
    }

    private fun retry() {
        val current = _state.value
        if (current.loadMoreError && current.quizzes.isNotEmpty()) {
            _state.update { it.copy(loadMoreError = false) }
            loadNextPage()
            return
        }
        val term = current.term ?: return
        searchFirstPage(term)
    }
}

private fun DataError.Remote.toSearchError(): SearchError = when (this) {
    DataError.Remote.NO_INTERNET -> SearchError.NO_INTERNET
    DataError.Remote.REQUEST_TIMEOUT -> SearchError.TIMEOUT
    DataError.Remote.SERVER -> SearchError.SERVER
    DataError.Remote.TOO_MANY_REQUESTS, DataError.Remote.SERIALIZATION, DataError.Remote.UNKNOWN -> SearchError.UNKNOWN
}
