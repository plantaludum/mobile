package org.plantaludum.mobileapp.features.explore.presentation.feed

import org.plantaludum.mobileapp.features.explore.domain.QuizOrigin
import org.plantaludum.mobileapp.features.explore.domain.QuizSort

sealed interface FeedAction {
    data object OnSearchClick : FeedAction
    data object OnMenuClick : FeedAction
    data object OnProfileClick : FeedAction
    data object OnCreateQuiz : FeedAction

    /** Reloads the first page (empty state, error, or user pull-to-retry). */
    data object OnRetry : FeedAction

    /** Infinite scroll: asks for the next page when the end of the list is reached. */
    data object OnLoadMore : FeedAction

    data object OnOpenFilters : FeedAction
    data object OnDismissFilters : FeedAction
    data class OnOriginChange(val origin: QuizOrigin) : FeedAction
    data class OnSortChange(val sort: QuizSort) : FeedAction

    /** Back to the tab default in one tap, then reload from page 0 (FR-007). */
    data object OnResetFilters : FeedAction

    /** "See all quizzes" from a filtered error: same effect as reset (FR-010). */
    data object OnShowAllQuizzes : FeedAction
}
