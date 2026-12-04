package org.plantaludum.mobileapp.features.search.presentation.search

import org.plantaludum.mobileapp.features.explore.domain.Quiz
import org.plantaludum.mobileapp.features.explore.domain.QuizFilters

/**
 * Everything the Search screen renders.
 *
 * Distinct flags rather than one enum so the UI can show the list, the footer spinner and an
 * error footer at the same time. [error] only covers the first page; [loadMoreError] is a
 * non-blocking failure of the next page.
 */
data class SearchState(
    /** Raw text in the search field, shown as typed. */
    val query: String = "",
    /**
     * Normalized term the current results belong to (trimmed, ≥ [MIN_TERM_LENGTH] characters);
     * `null` when nothing has been searched yet or the input is not searchable.
     */
    val term: String? = null,
    val quizzes: List<Quiz> = emptyList(),
    val isLoading: Boolean = false,
    val isLoadingMore: Boolean = false,
    val error: SearchError? = null,
    val loadMoreError: Boolean = false,
    /** True once a search finished, so "no result" can be told apart from "not searched yet". */
    val hasLoaded: Boolean = false,
    val page: Int = 0,
    val totalPages: Int = 0,
    val endReached: Boolean = false,
    /** Origin + sort currently applied to the results; relevance and all origins by default. */
    val filters: QuizFilters = QuizFilters.SearchDefault,
    /**
     * Choices pending in the open sheet. The sheet applies them on "Appliquer" (deferred), so
     * navigating inside the sheet never fires a request; [filters] stays the applied set.
     */
    val draftFilters: QuizFilters = QuizFilters.SearchDefault,
    val isFilterSheetOpen: Boolean = false,
    /** True when the signed-in profile carries a subject (`MINE` can be offered). */
    val canFilterMine: Boolean = false,
) {
    /** Trimmed query — the only form ever sent to the server (`name` filter). */
    val normalizedQuery: String
        get() = query.trim()

    /** Nothing significant typed: invitation state, no request. */
    val isInvitation: Boolean
        get() = normalizedQuery.isEmpty()

    /** One character: ask for more, no request. */
    val isTooShort: Boolean
        get() = normalizedQuery.length in 1 until MIN_TERM_LENGTH

    /** A search finished with nothing to show: explicit empty state, distinct from [isInvitation]. */
    val isEmpty: Boolean
        get() = hasLoaded && !isLoading && error == null && quizzes.isEmpty() && !isTooShort

    /** First page in flight with nothing on screen yet. */
    val isFirstPageLoading: Boolean
        get() = isLoading && quizzes.isEmpty()

    /** Any origin/sort choice other than the Search default. */
    val isFiltered: Boolean
        get() = filters != QuizFilters.SearchDefault

    /** Number of active choices, shown on the filter button badge. */
    val activeFilterCount: Int
        get() = filters.activeCount(QuizFilters.SearchDefault)

    companion object {
        /** Significant characters required before a request is sent. */
        const val MIN_TERM_LENGTH = 2

        /** Client-side bound on the typed term (spec edge case: very long term). */
        const val MAX_QUERY_LENGTH = 100

        /** Pause after the last keystroke before searching. */
        const val DEBOUNCE_MILLIS = 300L
    }
}

/** First-page failure kinds, mapped to a localized message by the screen. */
enum class SearchError {
    NO_INTERNET,
    TIMEOUT,
    SERVER,
    UNKNOWN,
}
