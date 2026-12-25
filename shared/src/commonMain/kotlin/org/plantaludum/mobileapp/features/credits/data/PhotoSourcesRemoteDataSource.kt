package org.plantaludum.mobileapp.features.credits.data

import org.plantaludum.api.sdk.model.PhotoSourcePageDtoOut
import org.plantaludum.mobileapp.core.data.ApiClient
import com.plcoding.bookpedia.core.data.answeredCall
import org.plantaludum.mobileapp.core.domain.DataError
import org.plantaludum.mobileapp.core.domain.Result

interface PhotoSourcesRemoteDataSource {
    suspend fun photoSources(page: Int, size: Int): Result<PhotoSourcePageDtoOut, DataError.Remote>
}

class PlantaludumPhotoSourcesRemoteDataSource(
    private val apiClient: ApiClient,
) : PhotoSourcesRemoteDataSource {

    // answeredCall, because the page words a missing connection apart from an answer of the server.
    override suspend fun photoSources(page: Int, size: Int): Result<PhotoSourcePageDtoOut, DataError.Remote> =
        answeredCall { apiClient.observations.getPhotoSources(page = page, size = size).response }
}
