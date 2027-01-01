package org.plantaludum.mobileapp.features.`species-detail`.domain

import org.plantaludum.mobileapp.core.domain.Result

/**
 * What one read of a species detail answered. [fromDevice] is true when the API could not be
 * reached and [value] is the copy kept on the device, which may be out of date.
 */
data class SpeciesDetailRead<out T>(val value: T, val fromDevice: Boolean = false)

typealias SpeciesDetailResult<T> = Result<SpeciesDetailRead<T>, SpeciesDetailError>

/** Photos of one page of the gallery, which is also the size of the first page kept on the device. */
const val SPECIES_PHOTOS_PAGE_SIZE = 20

/**
 * The four reads of a species detail. Each one asks the API first, in the language of the
 * device, and falls back to the copy kept on the device only when the API cannot be reached.
 * The reads do not depend on each other, so a caller can make them together and repeat one
 * alone.
 */
interface SpeciesDetailRepository {
    /** The only read a detail cannot be shown without. [SpeciesDetailError.NotFound] when no taxon has this id. */
    suspend fun taxon(taxonId: String): SpeciesDetailResult<SpeciesTaxon>

    /** The groups in the order the API serves them. Empty for a taxon without a vernacular name. */
    suspend fun vernacularNames(taxonId: String): SpeciesDetailResult<List<VernacularNameGroup>>

    /** A taxon without a description answers one without sections, not an error. */
    suspend fun description(taxonId: String): SpeciesDetailResult<SpeciesDescription>

    /**
     * The first page of the photos. The API can hold this read for a few seconds while it fetches
     * the photos of a taxon that has none, so a screen never waits for it. A page without items
     * whose [SpeciesPhotosPage.pending] is true is worth reading again.
     */
    suspend fun photos(taxonId: String): SpeciesDetailResult<SpeciesPhotosPage>

    /**
     * The page [page] of the photos, from 0, for the gallery. The page 0 is [photos]. A later page
     * is never kept on the device, so it fails when the API cannot be reached.
     */
    suspend fun photosPage(taxonId: String, page: Int): SpeciesDetailResult<SpeciesPhotosPage>
}
