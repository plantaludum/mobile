package org.plantaludum.mobileapp.features.search.presentation.search

sealed interface SearchAction {
    /** The text field changed; the ViewModel debounces before querying (FR-002). */
    data class OnQueryChange(val query: String) : SearchAction

    /** Reloads the first page, or the failed next page when one is pending (FR-012). */
    data object OnRetry : SearchAction

    /** Infinite scroll: asks for the next page when the end of the list is reached (FR-010). */
    data object OnLoadMore : SearchAction
}
