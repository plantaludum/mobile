package org.plantaludum.mobileapp.features.`species-select`.data

import co.touchlab.kermit.Logger
import kotlinx.coroutines.CancellationException
import org.plantaludum.api.sdk.model.MediaDtoOut
import org.plantaludum.api.sdk.model.TaxonSearchDtoOut
import org.plantaludum.api.sdk.model.TaxonSearchPageDtoOut
import org.plantaludum.mobileapp.core.data.ApiClient
import org.plantaludum.mobileapp.core.domain.Result
import org.plantaludum.mobileapp.features.`species-select`.domain.MediaUi
import org.plantaludum.mobileapp.features.`species-select`.domain.SPECIES_MAX_PHOTOS
import org.plantaludum.mobileapp.features.`species-select`.domain.SPECIES_PAGE_SIZE
import org.plantaludum.mobileapp.features.`species-select`.domain.SpeciesCandidate
import org.plantaludum.mobileapp.features.`species-select`.domain.SpeciesPage
import org.plantaludum.mobileapp.features.`species-select`.domain.SpeciesSearchError
import org.plantaludum.mobileapp.features.`species-select`.domain.SpeciesSearchRepository

/**
 * Searches taxa through the SDK. Names and photos come from the answer only: nothing is read from
 * or written to the local cache, and no other endpoint completes the photos.
 */
class DefaultSpeciesSearchRepository(
    private val apiClient: ApiClient,
) : SpeciesSearchRepository {

    // safeCall folds the 4xx statuses into UNKNOWN, but an expired session must not look like an
    // empty result, so the status is read here.
    override suspend fun search(
        term: String,
        excludeTaxonIds: List<Long>,
        page: Int,
    ): Result<SpeciesPage, SpeciesSearchError> {
        val response = try {
            apiClient.taxa.searchTaxons(
                q = term.trim(),
                page = page,
                size = SPECIES_PAGE_SIZE,
                excludeTaxonIds = excludeTaxonIds.takeIf { it.isNotEmpty() },
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Logger.w(e) { "Species search request failed" }
            return Result.Error(SpeciesSearchError.Network)
        }
        return when (val status = response.status) {
            in 200..299 -> try {
                Result.Success(response.body().toPage())
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Logger.e(e) { "Species search page could not be read" }
                Result.Error(SpeciesSearchError.Unknown)
            }
            400 -> Result.Error(SpeciesSearchError.Validation)
            401, 403 -> Result.Error(SpeciesSearchError.Auth)
            in 500..599 -> Result.Error(SpeciesSearchError.Server)
            else -> {
                Logger.w { "Unexpected HTTP status $status for the species search" }
                Result.Error(SpeciesSearchError.Unknown)
            }
        }
    }
}

// hasMore uses the page the server served, which may differ from the page asked for.
private fun TaxonSearchPageDtoOut.toPage() = SpeciesPage(
    items = items.map { it.toCandidate() },
    page = page,
    totalElements = totalElements,
    hasMore = page + 1 < totalPages,
)

private fun TaxonSearchDtoOut.toCandidate() = SpeciesCandidate(
    taxonId = id,
    scientificNameFull = scientificNameFull.takeIf { it.isNotBlank() } ?: scientificName,
    vernacularName = vernacularName,
    media = media.take(SPECIES_MAX_PHOTOS).map { it.toUi() },
)

private fun MediaDtoOut.toUi() = MediaUi(url = url, attributionText = attributionText, licenseType = licenseType)
