package org.plantaludum.mobileapp.features.onboarding.data.network

import com.plcoding.bookpedia.core.data.safeCall
import org.plantaludum.api.sdk.model.MediaDtoOut
import org.plantaludum.mobileapp.core.data.ApiClient
import org.plantaludum.mobileapp.core.domain.DataError
import org.plantaludum.mobileapp.core.domain.Result

interface WelcomePhotoDataSource {
    suspend fun getRandomPhotos(count: Int): Result<List<MediaDtoOut>, DataError.Remote>
}

/** The public random draw of the API. A stored token, if any, is sent and accepted. */
class RemoteWelcomePhotoDataSource(
    private val apiClient: ApiClient,
) : WelcomePhotoDataSource {
    override suspend fun getRandomPhotos(count: Int): Result<List<MediaDtoOut>, DataError.Remote> =
        safeCall<List<MediaDtoOut>> { apiClient.observations.getRandomImages(limit = count).response }
}
