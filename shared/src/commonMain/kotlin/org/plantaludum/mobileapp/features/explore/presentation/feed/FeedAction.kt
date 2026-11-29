package org.plantaludum.mobileapp.features.explore.presentation.feed

sealed interface FeedAction {
    data object OnSearchClick : FeedAction
    data object OnMenuClick : FeedAction
    data object OnProfileClick : FeedAction
    data object OnCreateQuiz : FeedAction
    data class OnQuizPlay(val quizId: String) : FeedAction
    data class OnQuizFavoriteToggle(val quizId: String) : FeedAction
    data class OnQuizShare(val quizId: String) : FeedAction
    data class OnQuizMenu(val quizId: String) : FeedAction
}