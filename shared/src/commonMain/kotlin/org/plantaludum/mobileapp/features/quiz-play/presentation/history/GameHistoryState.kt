package org.plantaludum.mobileapp.features.`quiz-play`.presentation.history

import org.plantaludum.mobileapp.core.domain.LoadFailure
import org.plantaludum.mobileapp.features.`quiz-play`.domain.PastGame
import org.plantaludum.mobileapp.features.`quiz-play`.domain.PastGameGroup

data class GameHistoryState(
    /** The games loaded so far under their periods, the latest first. */
    val groups: List<PastGameGroup> = emptyList(),
    /** The first page is loading. */
    val isLoading: Boolean = true,
    /** The first page failed: nothing is listed. */
    val failure: LoadFailure? = null,
    val isLoadingNextPage: Boolean = false,
    /** A next page failed: the games already listed stay, with "Retry" under them. */
    val hasNextPageFailed: Boolean = false,
) {
    val games: List<PastGame> get() = groups.flatMap { it.games }

    /** The account finished no game. */
    val isEmpty: Boolean get() = !isLoading && failure == null && groups.isEmpty()
}

sealed interface GameHistoryAction {
    data object OnBackClick : GameHistoryAction

    /** A game whose quiz is available: opens the detail of the quiz. */
    data class OnGameClick(val quizId: String) : GameHistoryAction
    data object OnExploreClick : GameHistoryAction

    /** "Retry" of the first page. */
    data object OnRetryClick : GameHistoryAction

    /** The list shows one of its last games. */
    data object OnNearEnd : GameHistoryAction
    data object OnRetryNextPageClick : GameHistoryAction

    /** The screen is shown again, so the current week may have changed. */
    data object OnResume : GameHistoryAction
}
