package org.plantaludum.mobileapp.features.credits.presentation.libraries

import org.plantaludum.mobileapp.features.credits.domain.Library

data class LibrariesState(
    val isLoading: Boolean = true,
    /** The list bundled with the app could not be read. */
    val hasFailed: Boolean = false,
    val libraries: List<Library> = emptyList(),
)

sealed interface LibrariesAction {
    data object OnBackClick : LibrariesAction
    data class OnLibraryClick(val id: String) : LibrariesAction
    data object OnRetryClick : LibrariesAction
}

/** The version and the licence of a library on one line, each left out when it is not known. */
internal fun Library.versionAndLicense(): String = listOfNotNull(version, licenseName).joinToString(" · ")
