package org.plantaludum.mobileapp.features.favorites.presentation

import org.plantaludum.mobileapp.features.explore.domain.Quiz
import org.plantaludum.mobileapp.features.explore.presentation.feed.FeedError

/**
 * Everything the favorites screen renders. [quizzes] are the cards loaded so far (server pages
 * when signed in, the local store when anonymous or offline); only those still in [favoriteIds]
 * are shown, so a heart removed on this screen hides its card at once.
 */
data class FavoritesState(
    val quizzes: List<Quiz> = emptyList(),
    val favoriteIds: Set<String> = emptySet(),
    val isLoading: Boolean = false,
    val isLoadingMore: Boolean = false,
    val error: FeedError? = null,
    val loadMoreError: Boolean = false,
    val hasLoaded: Boolean = false,
    /** Last server page loaded; -1 before the first one. */
    val page: Int = -1,
    val totalPages: Int = 0,
    val endReached: Boolean = false,
    /** The list comes from the local store because the server could not be reached. */
    val isFromCache: Boolean = false,
) {
    val visibleQuizzes: List<Quiz>
        get() = quizzes.filter { it.id in favoriteIds }

    /** Loaded, nothing to show and nothing more to fetch: the explicit empty state. */
    val isEmpty: Boolean
        get() = hasLoaded && !isLoading && error == null && endReached && visibleQuizzes.isEmpty()
}

sealed interface FavoritesAction {
    data object OnRetry : FavoritesAction
    data object OnLoadMore : FavoritesAction
    data class OnToggleFavorite(val quiz: Quiz) : FavoritesAction
    data object OnBack : FavoritesAction
    data class OnQuizClick(val quizId: String) : FavoritesAction

    /** A tap on the author name of a card: opens the profile of the author. */
    data class OnAuthorClick(val authorId: String, val authorName: String) : FavoritesAction

    /** A tap on a species of the carousel of a card: opens the page of the species. */
    data class OnSpeciesClick(val taxonId: String) : FavoritesAction
}
