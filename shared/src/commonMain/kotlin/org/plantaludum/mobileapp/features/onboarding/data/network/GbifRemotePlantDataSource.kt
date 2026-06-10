package org.plantaludum.mobileapp.features.onboarding.data.network

import co.touchlab.kermit.Logger
import com.plcoding.bookpedia.core.data.safeCall
import kotlin.random.Random
import org.plantaludum.gbif.sdk.GbifClient
import org.plantaludum.gbif.sdk.occurrence.model.MediaObject
import org.plantaludum.gbif.sdk.occurrence.model.MediaType
import org.plantaludum.gbif.sdk.occurrence.model.Occurrence
import org.plantaludum.mobileapp.core.domain.DataError
import org.plantaludum.mobileapp.core.domain.Result

class GbifRemotePlantDataSource(
    private val gbifClient: GbifClient
): RemotePlantDataSource {
    override suspend fun getRandomPlants(count: Int): Result<Collection<Occurrence>, DataError.Remote> {
        return safeCall {
            val occurrences = gbifClient.occurrence.search.searchOccurrence(
                kingdomKey = listOf(6),
                hasCoordinate = true,
                shuffle = Random.nextInt().toString(),
                limit = count,
                mediaType = listOf(
                    "StillImage"
                )
            )

            Logger.i { occurrences.response.toString() }

            return Result.Success(occurrences.body().results.orEmpty())
        }
    }
}