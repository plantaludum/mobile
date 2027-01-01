package org.plantaludum.mobileapp.features.search.presentation.search

import org.plantaludum.mobileapp.features.explore.domain.Quiz
import org.plantaludum.mobileapp.features.explore.domain.QuizOrigin
import org.plantaludum.mobileapp.features.explore.domain.QuizSort

sealed interface SearchAction {
    /** The text field changed; the ViewModel debounces before querying. */
    data class OnQueryChange(val query: String) : SearchAction

    /** Reloads the first page, or the failed next page when one is pending. */
    data object OnRetry : SearchAction

    /** Infinite scroll: asks for the next page when the end of the list is reached. */
    data object OnLoadMore : SearchAction

    /** A tap on a result card body: opens the quiz detail. */
    data class OnQuizClick(val quizId: String) : SearchAction

    /** A tap on the author name of a result card: opens the profile of the author. */
    data class OnAuthorClick(val authorId: String, val authorName: String) : SearchAction

    /** A tap on a species of the carousel of a result card: opens the page of the species. */
    data class OnSpeciesClick(val taxonId: String) : SearchAction

    /** Opens the sheet; the choices it shows are the applied ones. */
    data object OnOpenFilters : SearchAction

    /** Closes the sheet. Choices were already applied in real time, nothing is pending. */
    data object OnDismissFilters : SearchAction

    /** Applies the chosen origin immediately and restarts the search. */
    data class OnOriginChange(val origin: QuizOrigin) : SearchAction

    /** Applies the chosen sort immediately and restarts the search. */
    data class OnSortChange(val sort: QuizSort) : SearchAction

    /**
     * Immediate reset of the applied filters to the tab defaults (the sheet stays open); the
     * same action backs the filtered empty state's one-tap reset.
     */
    data object OnResetFilters : SearchAction

    /** The heart of a result card: adds or removes the quiz from the favorites. */
    data class OnToggleFavorite(val quiz: Quiz) : SearchAction
}
