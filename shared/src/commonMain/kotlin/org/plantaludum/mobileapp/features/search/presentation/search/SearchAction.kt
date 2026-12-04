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

    /** Opens the sheet and starts from the applied choices. */
    data object OnOpenFilters : SearchAction

    /** Closes the sheet and discards its pending choices. */
    data object OnDismissFilters : SearchAction

    /** Pending choice inside the sheet (no request until [OnApplyFilters]). */
    data class OnOriginChange(val origin: QuizOrigin) : SearchAction

    /** Pending choice inside the sheet (no request until [OnApplyFilters]). */
    data class OnSortChange(val sort: QuizSort) : SearchAction

    /** Resets the sheet's pending choices to the tab defaults; [OnApplyFilters] commits. */
    data object OnResetFilters : SearchAction

    /** One-tap reset from the filtered empty state: clears the applied filters and restarts. */
    data object OnClearFilters : SearchAction

    /** Commits the pending choices, closes the sheet and restarts the search immediately. */
    data object OnApplyFilters : SearchAction
}
