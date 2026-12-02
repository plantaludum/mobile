package org.plantaludum.mobileapp.features.explore.presentation.feed

import org.plantaludum.mobileapp.core.auth.model.UserProfile
import org.plantaludum.mobileapp.features.explore.domain.Quiz
import org.plantaludum.mobileapp.features.explore.domain.QuizFilters

/**
 * Everything the Explore screen renders.
 *
 * Distinct flags rather than one enum so the UI can show the list, the footer spinner and an
 * offline banner at the same time. `error` only covers the first page; [loadMoreError] is a
 * non-blocking failure of the next page.
 */
data class FeedState(
    val quizzes: List<Quiz> = emptyList(),
    val isLoading: Boolean = false,
    val isLoadingMore: Boolean = false,
    val error: FeedError? = null,
    val loadMoreError: Boolean = false,
    /** True once a first load finished, so an empty list can be told apart from "not yet". */
    val hasLoaded: Boolean = false,
    val page: Int = 0,
    val totalPages: Int = 0,
    val endReached: Boolean = false,
    /** The list came from the local cache because the network failed (best-effort offline). */
    val isFromCache: Boolean = false,
    val profile: UserProfile? = null,
    /** Origin + sort chosen on this tab; [QuizFilters.ExploreDefault] is the untouched feed. */
    val filters: QuizFilters = QuizFilters.ExploreDefault,
    val isFilterSheetOpen: Boolean = false,
    /** True when the signed-in profile carries a subject (`MINE` can be offered). */
    val canFilterMine: Boolean = false,
) {
    /** Load finished with nothing to show and no error: render the explicit empty state. */
    val isEmpty: Boolean
        get() = hasLoaded && !isLoading && error == null && quizzes.isEmpty()

    /** Any origin/sort choice other than the Explorer default (network-only view). */
    val isFiltered: Boolean
        get() = filters != QuizFilters.ExploreDefault

    /** Number of active choices, shown on the filter button badge. */
    val activeFilterCount: Int
        get() = filters.activeCount(QuizFilters.ExploreDefault)

    /** A list is on screen while a new filter set loads (no white flash — M13). */
    val isReloadingWithList: Boolean
        get() = isLoading && quizzes.isNotEmpty()
}

/** First-page failure kinds, mapped to a localized message by the screen. */
enum class FeedError {
    NO_INTERNET,
    TIMEOUT,
    SERVER,
    UNKNOWN,
}
