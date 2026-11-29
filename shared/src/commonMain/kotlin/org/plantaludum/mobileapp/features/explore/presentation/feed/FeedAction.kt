package org.plantaludum.mobileapp.features.explore.presentation.feed

sealed interface FeedAction {
    data object OnSearchClick : FeedAction
    data object OnMenuClick : FeedAction
    data object OnProfileClick : FeedAction
    data object OnCreateQuiz : FeedAction

    /** Reloads the first page (empty state, error, or user pull-to-retry). */
    data object OnRetry : FeedAction

    /** Infinite scroll: asks for the next page when the end of the list is reached. */
    data object OnLoadMore : FeedAction
}
