package org.plantaludum.mobileapp.features.search.presentation.search

import org.plantaludum.mobileapp.features.explore.domain.QuizOrigin
import org.plantaludum.mobileapp.features.explore.domain.QuizSort

sealed interface SearchAction {
    /** The text field changed; the ViewModel debounces before querying. */
    data class OnQueryChange(val query: String) : SearchAction

    /** Reloads the first page, or the failed next page when one is pending. */
    data object OnRetry : SearchAction

    /** Infinite scroll: asks for the next page when the end of the list is reached. */
    data object OnLoadMore : SearchAction

    data object OnOpenFilters : SearchAction
    data object OnDismissFilters : SearchAction
    data class OnOriginChange(val origin: QuizOrigin) : SearchAction
    data class OnSortChange(val sort: QuizSort) : SearchAction

    /** Back to the tab defaults; the typed term is kept and the search restarts (FR-007). */
    data object OnResetFilters : SearchAction
}
