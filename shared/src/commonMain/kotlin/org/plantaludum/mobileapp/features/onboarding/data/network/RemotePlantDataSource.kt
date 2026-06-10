package org.plantaludum.mobileapp.features.onboarding.data.network

import org.plantaludum.mobileapp.core.domain.DataError
import org.plantaludum.mobileapp.core.domain.Result
import org.plantaludum.gbif.sdk.occurrence.model.Occurrence

interface RemotePlantDataSource {
    suspend fun getRandomPlants(
        count: Int
    ): Result<Collection<Occurrence>, DataError.Remote>
}
