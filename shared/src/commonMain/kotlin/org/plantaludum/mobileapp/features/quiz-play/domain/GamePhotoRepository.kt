package org.plantaludum.mobileapp.features.`quiz-play`.domain

import org.plantaludum.mobileapp.core.domain.DataError
import org.plantaludum.mobileapp.core.domain.Error
import org.plantaludum.mobileapp.core.domain.Result

/** The server accepts this many photos per plant at most. */
const val MAX_PHOTOS_PER_PLANT = 6

sealed interface GamePhotoError : Error {
    /** Unknown quiz, or a quiz the caller may not read: the API does not tell them apart. */
    data object QuizNotFound : GamePhotoError

    data class Failed(val error: DataError.Remote) : GamePhotoError
}

/** The photos of a new game, drawn by the server so that they change from one game to the next. */
interface GamePhotoRepository {
    /**
     * Up to [photosPerPlant] photos for each plant of the quiz, by taxon id. [seen] gives the photos
     * already seen of each plant, from the oldest seen to the latest: the server serves the others
     * first. A plant without a photo has an empty list or no entry.
     */
    suspend fun draw(
        quizId: String,
        photosPerPlant: Int,
        seen: Map<String, List<Long>>,
    ): Result<Map<String, List<PlantPhoto>>, GamePhotoError>
}
