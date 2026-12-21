package org.plantaludum.mobileapp.features.`quiz-play`.data.repository

import co.touchlab.kermit.Logger
import io.ktor.client.network.sockets.SocketTimeoutException
import io.ktor.client.plugins.HttpRequestTimeoutException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import org.plantaludum.api.sdk.model.QuizGamePhotosDtoIn
import org.plantaludum.api.sdk.model.QuizGamePhotosDtoOut
import org.plantaludum.api.sdk.model.SeenPhotosDtoIn
import org.plantaludum.mobileapp.core.data.ApiClient
import org.plantaludum.mobileapp.core.domain.DataError
import org.plantaludum.mobileapp.core.domain.Result
import org.plantaludum.mobileapp.features.`quiz-play`.domain.GamePhotoError
import org.plantaludum.mobileapp.features.`quiz-play`.domain.GamePhotoRepository
import org.plantaludum.mobileapp.features.`quiz-play`.domain.PlantPhoto

class DefaultGamePhotoRepository(
    private val apiClient: ApiClient,
) : GamePhotoRepository {

    // safeCall folds 404 into UNKNOWN, but the game must tell "this quiz is gone" from a failure,
    // so the status is read here.
    override suspend fun draw(
        quizId: String,
        photosPerPlant: Int,
        seen: Map<String, List<Long>>,
    ): Result<Map<String, List<PlantPhoto>>, GamePhotoError> {
        val request = QuizGamePhotosDtoIn(
            photosPerSpecies = photosPerPlant,
            seen = seen.filterValues { it.isNotEmpty() }.map { (taxonId, photoIds) -> SeenPhotosDtoIn(taxonId, photoIds) },
        )
        val response = try {
            apiClient.quizzes.getQuizGamePhotos(quizId, request)
        } catch (e: SocketTimeoutException) {
            return failed(DataError.Remote.REQUEST_TIMEOUT)
        } catch (e: HttpRequestTimeoutException) {
            return failed(DataError.Remote.REQUEST_TIMEOUT)
        } catch (e: Exception) {
            currentCoroutineContext().ensureActive()
            Logger.w(e) { "Game photos request failed" }
            return failed(DataError.Remote.NO_INTERNET)
        }
        return when (val status = response.status) {
            in 200..299 -> try {
                Result.Success(response.body().toPhotosByPlant())
            } catch (e: Exception) {
                currentCoroutineContext().ensureActive()
                Logger.e(e) { "Game photos could not be read" }
                failed(DataError.Remote.SERIALIZATION)
            }
            404 -> Result.Error(GamePhotoError.QuizNotFound)
            408 -> failed(DataError.Remote.REQUEST_TIMEOUT)
            429 -> failed(DataError.Remote.TOO_MANY_REQUESTS)
            in 500..599 -> failed(DataError.Remote.SERVER)
            else -> {
                Logger.w { "Unexpected HTTP status $status for the game photos" }
                failed(DataError.Remote.UNKNOWN)
            }
        }
    }

    private fun failed(error: DataError.Remote) = Result.Error(GamePhotoError.Failed(error))
}

private fun QuizGamePhotosDtoOut.toPhotosByPlant(): Map<String, List<PlantPhoto>> = species.associate { species ->
    species.taxonId to species.photos.map {
        PlantPhoto(id = it.id, url = it.image.url, attributionText = it.image.attributionText, licenseType = it.image.licenseType)
    }
}
