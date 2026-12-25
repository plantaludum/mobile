package org.plantaludum.mobileapp.features.credits.presentation.`photo-credits`

import org.plantaludum.mobileapp.core.domain.LoadFailure
import org.plantaludum.mobileapp.core.ui.components.humanizeLicence
import org.plantaludum.mobileapp.features.credits.domain.PhotoSource

data class PhotoCreditsState(
    /** The sources loaded so far, in the order of the server. */
    val sources: List<PhotoSource> = emptyList(),
    /** The first page is loading. */
    val isLoading: Boolean = true,
    /** The first page failed: no source is listed. */
    val failure: LoadFailure? = null,
    val isLoadingNextPage: Boolean = false,
    /** A next page failed: the sources already listed stay, with "Retry" under them. */
    val hasNextPageFailed: Boolean = false,
) {
    /** The server answered, and no photo has a source yet. */
    val hasNoSource: Boolean get() = !isLoading && failure == null && sources.isEmpty()
}

sealed interface PhotoCreditsAction {
    data object OnBackClick : PhotoCreditsAction
    data object OnGbifClick : PhotoCreditsAction
    data class OnSourceClick(val url: String) : PhotoCreditsAction

    /** "Retry" of the first page. */
    data object OnRetryClick : PhotoCreditsAction

    /** The list shows one of its last sources. */
    data object OnNearEnd : PhotoCreditsAction
    data object OnRetryNextPageClick : PhotoCreditsAction
}

/** The publisher and the readable licence of a source on one line, each left out when it is not known. */
internal fun PhotoSource.publisherAndLicence(): String =
    listOfNotNull(publisher, humanizeLicence(licenseType)).joinToString(" · ")
