package org.plantaludum.mobileapp.features.`species-select`.data

import co.touchlab.kermit.Logger
import kotlinx.coroutines.CancellationException
import org.plantaludum.api.sdk.infrastructure.HttpResponse
import org.plantaludum.api.sdk.model.MediaDtoOut
import org.plantaludum.api.sdk.model.TaxonPreviewDtoOut
import org.plantaludum.api.sdk.model.TaxonSearchDtoOut
import org.plantaludum.api.sdk.model.TaxonSearchPageDtoOut
import org.plantaludum.mobileapp.core.data.ApiClient
import org.plantaludum.mobileapp.core.domain.Result
import org.plantaludum.mobileapp.features.`species-select`.domain.MediaUi
import org.plantaludum.mobileapp.features.`species-select`.domain.PreviewStatus
import org.plantaludum.mobileapp.features.`species-select`.domain.SPECIES_PAGE_SIZE
import org.plantaludum.mobileapp.features.`species-select`.domain.SpeciesCandidate
import org.plantaludum.mobileapp.features.`species-select`.domain.SpeciesPage
import org.plantaludum.mobileapp.features.`species-select`.domain.SpeciesPreview
import org.plantaludum.mobileapp.features.`species-select`.domain.SpeciesSearchError
import org.plantaludum.mobileapp.features.`species-select`.domain.SpeciesSearchRepository

/**
 * Searches taxa through the SDK. Names and photos come from the server only: nothing is read from or
 * written to the local cache. A photo still being fetched is asked for again with [previews].
 */
class DefaultSpeciesSearchRepository(
    private val apiClient: ApiClient,
) : SpeciesSearchRepository {

    override suspend fun search(
        term: String,
        excludeTaxonIds: List<String>,
        page: Int,
        includePreview: Boolean,
    ): Result<SpeciesPage, SpeciesSearchError> = request(
        label = "species search",
        call = {
            apiClient.taxa.searchTaxons(
                q = term.trim(),
                page = page,
                size = SPECIES_PAGE_SIZE,
                excludeTaxonIds = excludeTaxonIds.takeIf { it.isNotEmpty() },
                // Always sent, so that the default of the app and the default of the API stay independent.
                includePreview = includePreview,
            )
        },
        map = { it.body().toPage() },
    )

    override suspend fun previews(taxonIds: List<String>): Result<List<SpeciesPreview>, SpeciesSearchError> = request(
        label = "species previews",
        call = { apiClient.observations.getTaxaPreviews(taxonIds) },
        map = { response -> response.body().map { it.toPreview() } },
    )

    // safeCall folds the 4xx statuses into UNKNOWN, but an expired session must not look like an
    // empty result, so the status is read here.
    private suspend fun <Body : Any, T> request(
        label: String,
        call: suspend () -> HttpResponse<Body>,
        map: suspend (HttpResponse<Body>) -> T,
    ): Result<T, SpeciesSearchError> {
        val response = try {
            call()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Logger.w(e) { "The $label request failed" }
            return Result.Error(SpeciesSearchError.Network)
        }
        return when (val status = response.status) {
            in 200..299 -> try {
                Result.Success(map(response))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Logger.e(e) { "The $label answer could not be read" }
                Result.Error(SpeciesSearchError.Unknown)
            }
            400 -> Result.Error(SpeciesSearchError.Validation)
            401, 403 -> Result.Error(SpeciesSearchError.Auth)
            in 500..599 -> Result.Error(SpeciesSearchError.Server)
            else -> {
                Logger.w { "Unexpected HTTP status $status for the $label" }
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
    photo = previewMedia?.toUi(),
    previewStatus = previewStatus.toDomain(),
)

private fun TaxonPreviewDtoOut.toPreview() = SpeciesPreview(
    taxonId = taxonId,
    status = previewStatus.toDomain(),
    photo = previewMedia?.toUi(),
)

// The SDK generates one enum per model. A value this build does not know means no photo.
private fun TaxonSearchDtoOut.PreviewStatus.toDomain() = when (this) {
    TaxonSearchDtoOut.PreviewStatus.READY -> PreviewStatus.READY
    TaxonSearchDtoOut.PreviewStatus.PENDING -> PreviewStatus.PENDING
    TaxonSearchDtoOut.PreviewStatus.UNAVAILABLE,
    TaxonSearchDtoOut.PreviewStatus.UNKNOWN_DEFAULT_OPEN_API,
    -> PreviewStatus.UNAVAILABLE
}

private fun TaxonPreviewDtoOut.PreviewStatus.toDomain() = when (this) {
    TaxonPreviewDtoOut.PreviewStatus.READY -> PreviewStatus.READY
    TaxonPreviewDtoOut.PreviewStatus.PENDING -> PreviewStatus.PENDING
    TaxonPreviewDtoOut.PreviewStatus.UNAVAILABLE,
    TaxonPreviewDtoOut.PreviewStatus.UNKNOWN_DEFAULT_OPEN_API,
    -> PreviewStatus.UNAVAILABLE
}

private fun MediaDtoOut.toUi() = MediaUi(url = url, attributionText = attributionText, licenseType = licenseType)
