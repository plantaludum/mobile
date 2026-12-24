package org.plantaludum.mobileapp.features.explore.presentation.feed

import org.plantaludum.mobileapp.core.auth.model.UserProfile
import org.plantaludum.mobileapp.features.explore.domain.Quiz

/**
 * Everything the Explore screen renders.
 *
 * Distinct flags rather than one enum so the UI can show the list and the footer spinner at the
 * same time. `error` only covers the first page; [loadMoreError] is a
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
    /**
     * The list came from the local cache because the network failed (best-effort offline). The
     * screen draws nothing for it: it tells that the list is loaded again when the connection is restored.
     */
    val isFromCache: Boolean = false,
    /** Times a fresh first page replaced a saved list. The screen returns to the top at each change. */
    val listResets: Int = 0,
    val profile: UserProfile? = null,
    /** Ids of the favorite quizzes, to draw each card's heart. */
    val favoriteIds: Set<String> = emptySet(),
) {
    /** Load finished with nothing to show and no error: render the explicit empty state. */
    val isEmpty: Boolean
        get() = hasLoaded && !isLoading && error == null && quizzes.isEmpty()
}

/** First-page failure kinds, mapped to a localized message by the screen. */
enum class FeedError {
    NO_INTERNET,
    TIMEOUT,
    SERVER,
    UNKNOWN,
}
