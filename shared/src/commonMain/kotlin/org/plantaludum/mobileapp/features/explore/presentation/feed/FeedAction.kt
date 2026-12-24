package org.plantaludum.mobileapp.features.explore.presentation.feed

import org.plantaludum.mobileapp.features.explore.domain.Quiz

sealed interface FeedAction {
    data object OnSearchClick : FeedAction
    data object OnMenuClick : FeedAction
    data object OnProfileClick : FeedAction
    data object OnCreateQuiz : FeedAction
    data object OnFavoritesClick : FeedAction

    /** Reloads the first page (empty state, error, or user pull-to-retry). */
    data object OnRetry : FeedAction

    /** Infinite scroll: asks for the next page when the end of the list is reached. */
    data object OnLoadMore : FeedAction

    /** A tap on a card body: opens the quiz detail. */
    data class OnQuizClick(val quizId: String) : FeedAction

    /** A tap on the author name of a card: opens the profile of the author. */
    data class OnAuthorClick(val authorId: String, val authorName: String) : FeedAction

    /** The heart of a card: adds or removes the quiz from the favorites. */
    data class OnToggleFavorite(val quiz: Quiz) : FeedAction
}
