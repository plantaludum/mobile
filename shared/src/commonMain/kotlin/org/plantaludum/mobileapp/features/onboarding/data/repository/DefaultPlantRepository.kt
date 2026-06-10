package org.plantaludum.mobileapp.features.onboarding.data.repository

import org.plantaludum.mobileapp.core.domain.DataError
import org.plantaludum.mobileapp.core.domain.Result
import org.plantaludum.mobileapp.core.domain.map
import org.plantaludum.mobileapp.features.onboarding.data.mappers.toPlant
import org.plantaludum.mobileapp.features.onboarding.data.network.RemotePlantDataSource
import org.plantaludum.mobileapp.features.onboarding.domain.Plant
import org.plantaludum.mobileapp.features.onboarding.domain.PlantRepository

class DefaultPlantRepository(
    private val remotePlantDataSource: RemotePlantDataSource
): PlantRepository {

    override suspend fun getRandomPlants(count: Int): Result<List<Plant>, DataError.Remote> {
        return remotePlantDataSource
            .getRandomPlants(count)
            .map { occurrences ->
                occurrences.map { occurrence ->
                    occurrence.toPlant()
                }
            }
    }

}