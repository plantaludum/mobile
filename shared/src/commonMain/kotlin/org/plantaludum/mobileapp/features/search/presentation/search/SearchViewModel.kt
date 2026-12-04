package org.plantaludum.mobileapp.features.search.presentation.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import co.touchlab.kermit.Logger
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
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
import org.plantaludum.mobileapp.core.domain.onError
import org.plantaludum.mobileapp.core.domain.onSuccess
import org.plantaludum.mobileapp.features.explore.domain.QuizFilters
import org.plantaludum.mobileapp.features.explore.domain.QuizOrigin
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
 * - filters: a filter or sort change bypasses the debounce and restarts immediately; the typed
 *   term is never reset by a filter change, and "Reset" keeps it (FR-007);
 * - server-driven only: no local filtering, no sorting, no access to the Explorer cache —
 *   permissions and ordering come from the API exactly like the feed.
 */
class SearchViewModel(
    private val searchQuizRepository: SearchQuizRepository,
    private val profileSource: ProfileSource,
) : ViewModel() {

    private val _state = MutableStateFlow(SearchState())
    val state = _state.asStateFlow()

    /** One-shot "the list restarted": the screen scrolls back to the first result. */
    private val _scrollToTopEvents = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val scrollToTopEvents = _scrollToTopEvents.asSharedFlow()

    private var debounceJob: Job? = null
    private var searchJob: Job? = null

    /**
     * Monotonic token identifying the request whose answer may be applied. Bumped on every
     * text change and every new first-page query; a response carrying an older token is dropped.
     */
    private var requestToken = 0

    /** Subject seen on the previous profile emission, to react to logout/account changes only. */
    private var lastSubject: String? = null

    /** Current signed-in subject, the only profile field Search needs (`MINE`). */
    private var profileSubject: String? = null

    init {
        observeProfile()
    }

    fun onAction(action: SearchAction) {
        when (action) {
            is SearchAction.OnQueryChange -> onQueryChange(action.query)
            SearchAction.OnRetry -> retry()
            SearchAction.OnLoadMore -> loadNextPage()
            SearchAction.OnOpenFilters -> _state.update {
                it.copy(isFilterSheetOpen = true, draftFilters = it.filters)
            }
            SearchAction.OnDismissFilters -> _state.update {
                it.copy(isFilterSheetOpen = false, draftFilters = it.filters)
            }
            is SearchAction.OnOriginChange -> changeDraftOrigin(action.origin)
            is SearchAction.OnSortChange -> _state.update {
                it.copy(draftFilters = it.draftFilters.copy(sort = action.sort))
            }
            SearchAction.OnResetFilters -> _state.update {
                it.copy(draftFilters = QuizFilters.SearchDefault)
            }
            SearchAction.OnClearFilters -> clearAppliedFilters()
            SearchAction.OnApplyFilters -> applyDraftFilters()
        }
    }

    private fun changeDraftOrigin(origin: QuizOrigin) {
        // "My quizzes" is only meaningful for an identifiable user; the sheet already hides it.
        if (origin == QuizOrigin.MINE && !_state.value.canFilterMine) return
        _state.update { it.copy(draftFilters = it.draftFilters.copy(origin = origin)) }
    }

    /**
     * Commits the sheet's pending choices: closes the sheet, restarts at page 0 and bypasses the
     * debounce (which only covers typing). With a too-short term the choice is kept for the next
     * search and no request is sent.
     */
    private fun applyDraftFilters() {
        val current = _state.value
        val applied = current.draftFilters
        if (applied == current.filters) {
            _state.update { it.copy(isFilterSheetOpen = false) }
            return
        }

        debounceJob?.cancel()
        debounceJob = null
        searchJob?.cancel()
        searchJob = null

        _state.update { it.copy(filters = applied, isFilterSheetOpen = false) }
        _scrollToTopEvents.tryEmit(Unit)

        val term = current.normalizedQuery
        if (term.length >= SearchState.MIN_TERM_LENGTH) {
            searchFirstPage(term)
        } else {
            // Nothing to query, but a late answer for the old set must still be ignored.
            requestToken++
        }
    }

    /**
     * One-tap escape from a filtered empty state: reset the applied filters and the draft to the
     * tab defaults, then restart. The regular Reset lives in the sheet and only edits the draft.
     */
    private fun clearAppliedFilters() {
        _state.update { it.copy(draftFilters = QuizFilters.SearchDefault) }
        applyDraftFilters()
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
            // Filters are deliberately untouched (D3).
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
        val filters = _state.value.filters
        val authorId = authorIdFor(filters)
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
            val result = searchQuizRepository.searchQuizzes(
                name = term,
                filters = filters,
                authorId = authorId,
                page = 0,
                size = PAGE_SIZE,
            )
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
        val filters = current.filters
        val authorId = authorIdFor(filters)
        searchJob = viewModelScope.launch {
            _state.update { it.copy(isLoadingMore = true) }
            val result = searchQuizRepository.searchQuizzes(
                name = term,
                filters = filters,
                authorId = authorId,
                page = current.page + 1,
                size = PAGE_SIZE,
            )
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

    private fun authorIdFor(filters: QuizFilters): String? =
        if (filters.origin == QuizOrigin.MINE) profileSubject else null

    private fun observeProfile() = profileSource.profile
        .onEach { profile ->
            val subject = profile?.subject
            val previousSubject = lastSubject
            profileSubject = subject
            _state.update { it.copy(canFilterMine = subject != null) }

            // "My quizzes" active and the signed-in user is lost or swapped (logout, session
            // expiry, another account): fall back to "All" and rerun the current term. Only this
            // transition triggers a request; a pending draft is normalised too.
            if (subject != previousSubject) {
                val before = _state.value.filters
                _state.update {
                    it.copy(
                        filters = it.filters.withAllOriginIfMine(),
                        draftFilters = it.draftFilters.withAllOriginIfMine(),
                    )
                }
                if (_state.value.filters != before) {
                    _scrollToTopEvents.tryEmit(Unit)
                    val term = _state.value.normalizedQuery
                    if (term.length >= SearchState.MIN_TERM_LENGTH) {
                        searchFirstPage(term)
                    } else {
                        requestToken++
                    }
                }
            }
            lastSubject = subject
        }
        .launchIn(viewModelScope)
}

private fun QuizFilters.withAllOriginIfMine(): QuizFilters =
    if (origin == QuizOrigin.MINE) copy(origin = QuizOrigin.ALL) else this

private fun DataError.Remote.toSearchError(): SearchError = when (this) {
    DataError.Remote.NO_INTERNET -> SearchError.NO_INTERNET
    DataError.Remote.REQUEST_TIMEOUT -> SearchError.TIMEOUT
    DataError.Remote.SERVER -> SearchError.SERVER
    DataError.Remote.TOO_MANY_REQUESTS, DataError.Remote.SERIALIZATION, DataError.Remote.UNKNOWN -> SearchError.UNKNOWN
}
