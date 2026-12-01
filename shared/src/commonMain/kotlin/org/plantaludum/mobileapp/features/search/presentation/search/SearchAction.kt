package org.plantaludum.mobileapp.features.search.presentation.search

sealed interface SearchAction {
    /** The text field changed; the ViewModel debounces before querying. */
    data class OnQueryChange(val query: String) : SearchAction

    /** Reloads the first page, or the failed next page when one is pending. */
    data object OnRetry : SearchAction

    /** Infinite scroll: asks for the next page when the end of the list is reached. */
    data object OnLoadMore : SearchAction
}
