package org.plantaludum.mobileapp.features.`species-detail`.presentation.`species-detail`

import org.plantaludum.mobileapp.features.`species-detail`.domain.SpeciesDescription
import org.plantaludum.mobileapp.features.`species-detail`.domain.SpeciesDetailError
import org.plantaludum.mobileapp.features.`species-detail`.domain.SpeciesPhotosPage
import org.plantaludum.mobileapp.features.`species-detail`.domain.SpeciesTaxon
import org.plantaludum.mobileapp.features.`species-detail`.domain.VernacularNameGroup

/** Silent reads of the photos of a species that the API is still fetching, before giving up. */
internal const val MAX_PHOTOS_RETRIES = 3

/** Pause between two silent reads of the photos; the API waits up to 4 s itself. */
internal const val PHOTOS_RETRY_DELAY_MS = 3_000L

sealed interface SpeciesDetailState {
    /** Until the taxon is read. */
    data object Loading : SpeciesDetailState

    /** No taxon has this id. */
    data object NotFound : SpeciesDetailState

    /** The taxon could not be read, so nothing of the detail is shown. */
    data class Error(val error: SpeciesDetailError) : SpeciesDetailState

    /** The taxon is read. Each other part fills in when its own read answers. */
    data class Content(
        val taxon: SpeciesTaxon,
        val names: SpeciesPart<List<VernacularNameGroup>> = SpeciesPart.Loading,
        val description: SpeciesPart<SpeciesDescription> = SpeciesPart.Loading,
        val photos: SpeciesPhotos = SpeciesPhotos.Loading,
        /** At least one part comes from the copy kept on the device and may be out of date. */
        val isFromDevice: Boolean = false,
        /** The line whose sources are shown in the sheet; null when the sheet is closed. */
        val sourcesOf: SheetLine? = null,
    ) : SpeciesDetailState {
        /** True when the names, the description or the photos could not be loaded. */
        val hasFailedParts: Boolean
            get() = names is SpeciesPart.Failed || description is SpeciesPart.Failed || photos is SpeciesPhotos.Failed
    }
}

/** A part of the detail that is read after the taxon and that the detail is shown without. */
sealed interface SpeciesPart<out T> {
    data object Loading : SpeciesPart<Nothing>

    data class Loaded<T>(val value: T) : SpeciesPart<T>

    data object Failed : SpeciesPart<Nothing>
}

/** The photos part of the detail, which feeds the header. */
sealed interface SpeciesPhotos {
    /** The first read has not answered, or the API is still fetching photos and the app reads again. */
    data object Loading : SpeciesPhotos

    /** [page] holds at least one photo. */
    data class Loaded(val page: SpeciesPhotosPage) : SpeciesPhotos

    /** The species has no photo, or none arrived during the silent reads. */
    data object None : SpeciesPhotos

    data object Failed : SpeciesPhotos
}

sealed interface SpeciesDetailAction {
    data object OnBack : SpeciesDetailAction

    /** Retry of the error state: the detail loads again from the loading state. */
    data object OnRetry : SpeciesDetailAction

    /** Retry of the line at the end of the detail: only the parts that failed are read again. */
    data object OnRetryParts : SpeciesDetailAction

    /** A tap on the header photo: opens the gallery. */
    data object OnPhotoClick : SpeciesDetailAction

    /** A tap on a look-alike that has a taxon: opens its detail. */
    data class OnLookAlikeClick(val taxonId: String) : SpeciesDetailAction

    /** A tap on a line that holds a description value: opens the sheet of its sources. */
    data class OnLineClick(val line: SheetLine) : SpeciesDetailAction

    data object OnSourcesDismissed : SpeciesDetailAction
}
