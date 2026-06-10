package org.plantaludum.mobileapp.features.onboarding.domain

import org.plantaludum.mobileapp.core.domain.DataError
import org.plantaludum.mobileapp.core.domain.Result

interface PlantRepository {
    suspend fun getRandomPlants(count: Int): Result<List<Plant>, DataError.Remote>
}
