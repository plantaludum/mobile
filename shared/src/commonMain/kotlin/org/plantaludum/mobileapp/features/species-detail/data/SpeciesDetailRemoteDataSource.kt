package org.plantaludum.mobileapp.features.`species-detail`.data

import com.plcoding.bookpedia.core.data.answeredCall
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpStatusCode
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.plantaludum.api.sdk.model.TaxonDescriptionDtoOut
import org.plantaludum.api.sdk.model.TaxonDtoOut
import org.plantaludum.api.sdk.model.TaxonPhotoPageDtoOut
import org.plantaludum.api.sdk.model.TaxonVernacularNamesDtoOut
import org.plantaludum.mobileapp.core.data.ApiClient
import org.plantaludum.mobileapp.core.domain.DataError
import org.plantaludum.mobileapp.core.domain.Result
import org.plantaludum.mobileapp.features.`species-detail`.domain.SpeciesDetailError

/**
 * The four reads of a species detail. None needs an account. The language of the reader is sent
 * with each of them by the `Accept-Language` plugin of [ApiClient].
 */
interface SpeciesDetailRemoteDataSource {
    suspend fun taxon(taxonId: String): Result<TaxonDtoOut, SpeciesDetailError>

    suspend fun vernacularNames(taxonId: String): Result<TaxonVernacularNamesDtoOut, SpeciesDetailError>

    /** A taxon without a description answers one with empty `sections`, not an error. */
    suspend fun description(taxonId: String): Result<TaxonDescriptionDtoOut, SpeciesDetailError>

    /** An id that no taxon has answers an empty page, never [SpeciesDetailError.NotFound]. */
    suspend fun photos(taxonId: String, page: Int, size: Int): Result<TaxonPhotoPageDtoOut, SpeciesDetailError>
}

class PlantaludumSpeciesDetailRemoteDataSource(
    private val apiClient: ApiClient,
) : SpeciesDetailRemoteDataSource {

    override suspend fun taxon(taxonId: String): Result<TaxonDtoOut, SpeciesDetailError> =
        read { apiClient.taxa.getTaxon(taxonId).response }

    override suspend fun vernacularNames(taxonId: String): Result<TaxonVernacularNamesDtoOut, SpeciesDetailError> =
        read { apiClient.taxa.getTaxonVernacularNames(taxonId).response }

    override suspend fun description(taxonId: String): Result<TaxonDescriptionDtoOut, SpeciesDetailError> =
        read { apiClient.speciesDescriptions.getTaxonDescription(taxonId).response }

    override suspend fun photos(taxonId: String, page: Int, size: Int): Result<TaxonPhotoPageDtoOut, SpeciesDetailError> =
        read { apiClient.observations.getTaxonPhotos(taxonId, page = page, size = size).response }

    // answeredCall, because the screen tells a missing connection from an answer of the server.
    // It folds every 404 into UNKNOWN, so the status and the error code are read before it does.
    private suspend inline fun <reified T> read(execute: () -> HttpResponse): Result<T, SpeciesDetailError> {
        var isTaxonNotFound = false
        val answer = answeredCall<T> { execute().also { isTaxonNotFound = it.saysTaxonNotFound() } }
        return when (answer) {
            is Result.Success -> answer
            is Result.Error -> Result.Error(
                when {
                    isTaxonNotFound -> SpeciesDetailError.NotFound
                    answer.error == DataError.Remote.NO_INTERNET -> SpeciesDetailError.NoConnection
                    answer.error == DataError.Remote.REQUEST_TIMEOUT -> SpeciesDetailError.Timeout
                    else -> SpeciesDetailError.Other
                },
            )
        }
    }
}

private const val TAXON_NOT_FOUND_CODE = "TAXON_NOT_FOUND"

/**
 * A 404 alone does not say that the species does not exist: a server that does not have the route
 * answers 404 too, and the screen must then offer to retry. Only the error code of the API does.
 */
private suspend fun HttpResponse.saysTaxonNotFound(): Boolean {
    if (status != HttpStatusCode.NotFound) return false
    return runCatching {
        Json.parseToJsonElement(bodyAsText()).jsonObject["code"]?.jsonPrimitive?.contentOrNull == TAXON_NOT_FOUND_CODE
    }.getOrDefault(false)
}
