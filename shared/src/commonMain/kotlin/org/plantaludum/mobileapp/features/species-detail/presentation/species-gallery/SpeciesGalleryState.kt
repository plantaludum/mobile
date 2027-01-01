package org.plantaludum.mobileapp.features.`species-detail`.presentation.`species-gallery`

import org.plantaludum.mobileapp.core.i18n.LocaleFormatter
import org.plantaludum.mobileapp.core.ui.components.photoCreditText
import org.plantaludum.mobileapp.features.`species-detail`.domain.SpeciesDetailError
import org.plantaludum.mobileapp.features.`species-detail`.domain.SpeciesPhoto
import org.plantaludum.mobileapp.features.`species-detail`.domain.SpeciesTaxon

enum class SpeciesGalleryLayout { GRID, LIST }

data class SpeciesGalleryState(
    /** Names the gallery. Null until the taxon is read, and when it could not be read. */
    val taxon: SpeciesTaxon? = null,
    /** The photos loaded so far, the most recent observation first. */
    val photos: List<SpeciesPhoto> = emptyList(),
    /** Photos of the species across all pages. */
    val totalPhotos: Int = 0,
    /** The first page is loading. */
    val isLoading: Boolean = true,
    /** The first page failed: no photo is shown. */
    val failure: SpeciesDetailError? = null,
    val isLoadingNextPage: Boolean = false,
    /** A next page failed: the photos already shown stay, with a retry after them. */
    val hasNextPageFailed: Boolean = false,
    val layout: SpeciesGalleryLayout = SpeciesGalleryLayout.GRID,
    /** Index in [photos] of the photo shown in full screen; null when none is. */
    val shownPhoto: Int? = null,
    /** Index in [photos] of the photo last shown in full screen, which the gallery returns to. */
    val position: Int = 0,
) {
    val hasNoPhoto: Boolean get() = !isLoading && failure == null && photos.isEmpty()
}

sealed interface SpeciesGalleryAction {
    data object OnBack : SpeciesGalleryAction

    /** Retry of the first page. */
    data object OnRetry : SpeciesGalleryAction

    /** The grid or the list shows one of its last photos. */
    data object OnNearEnd : SpeciesGalleryAction

    data object OnRetryNextPage : SpeciesGalleryAction

    /** The control that switches between the grid and the list. */
    data object OnLayoutToggle : SpeciesGalleryAction

    /** A tap on a photo of the grid or of the list: shows it in full screen. */
    data class OnPhotoClick(val index: Int) : SpeciesGalleryAction

    /** A swipe in full screen brought the photo [index]. */
    data class OnPhotoShown(val index: Int) : SpeciesGalleryAction

    data object OnPhotoClosed : SpeciesGalleryAction
}

/** The texts shown with a photo. [date] and [place] are null when the observation does not hold them. */
data class SpeciesPhotoDetails(val credit: String, val date: String?, val place: SpeciesPhotoPlace?)

/** At least one of the two is set. [country] is named in the language of the app, [locality] as the source wrote it. */
data class SpeciesPhotoPlace(val locality: String?, val country: String?)

fun speciesPhotoDetails(photo: SpeciesPhoto, formatter: LocaleFormatter): SpeciesPhotoDetails {
    val locality = photo.locality.blankToNull()
    val country = photo.countryCode.blankToNull()?.let(formatter::countryName)
    return SpeciesPhotoDetails(
        credit = speciesPhotoCredit(photo),
        date = photo.eventDate.blankToNull()?.let(formatter::formatDate),
        place = if (locality != null || country != null) SpeciesPhotoPlace(locality, country) else null,
    )
}

private fun String?.blankToNull(): String? = this?.trim()?.ifEmpty { null }

/** The author and the licence of [photo], as every layout of the gallery words them. */
fun speciesPhotoCredit(photo: SpeciesPhoto): String = photoCreditText(photo.attributionText, photo.licenseType)
