package org.plantaludum.mobileapp.features.credits.presentation.`library-detail`

import org.plantaludum.mobileapp.features.credits.domain.Library

data class LibraryDetailState(
    val isLoading: Boolean = true,
    /** Null while the list is read, and when the library could not be shown. */
    val library: Library? = null,
    /** The list bundled with the app could not be read. */
    val hasFailed: Boolean = false,
    /** The list holds no library with the identifier of this page. */
    val isMissing: Boolean = false,
)

sealed interface LibraryDetailAction {
    data object OnBackClick : LibraryDetailAction

    /** The website entry: opens the address in the browser. */
    data class OnWebsiteClick(val url: String) : LibraryDetailAction
    data object OnRetryClick : LibraryDetailAction
}
