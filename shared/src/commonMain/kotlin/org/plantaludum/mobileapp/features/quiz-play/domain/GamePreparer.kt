package org.plantaludum.mobileapp.features.`quiz-play`.domain

import org.plantaludum.mobileapp.core.domain.DataError
import org.plantaludum.mobileapp.core.domain.Result
import org.plantaludum.mobileapp.features.`quiz-detail`.domain.QuizDetail
import org.plantaludum.mobileapp.features.`quiz-detail`.domain.QuizDetailRepository
import org.plantaludum.mobileapp.features.`quiz-detail`.domain.QuizDetailResult
import kotlin.random.Random

sealed interface GamePreparation {
    /** [quiz] holds every plant with the photos drawn for this game, also the plants not played. */
    data class Ready(val quiz: PlayableQuiz, val questions: List<Question>) : GamePreparation

    /** Fewer than [MIN_PLANTS] plants of [quiz] have a photo. */
    data class TooFewPlants(val quiz: PlayableQuiz) : GamePreparation

    /** The quiz is unknown or can no longer be read. */
    data object QuizNotFound : GamePreparation

    data class Failed(val error: DataError.Remote) : GamePreparation
}

/**
 * Gives the questions of a new game, for a first game and for a replay alike: the names come from
 * the quiz detail, and the photos from a draw that leaves out those already seen on this device.
 *
 * It writes nothing, so a preparation that fails or is left has no effect on the games of the
 * device.
 */
class GamePreparer(
    private val quizzes: QuizDetailRepository,
    private val photos: GamePhotoRepository,
    private val seenPhotos: SeenPhotoRepository,
    private val random: Random = Random.Default,
) {
    /** [known] is the quiz of the game before, which a replay reuses for the names instead of a request. */
    suspend fun prepare(quizId: String, rules: GameRules, known: PlayableQuiz? = null): GamePreparation {
        val named = known ?: when (val result = quizzes.load(quizId)) {
            is QuizDetailResult.Loaded -> result.detail.withoutPhotos()
            // The snapshot of a favorite is only read without network, and the photos need it.
            is QuizDetailResult.OfflineSnapshot -> return GamePreparation.Failed(DataError.Remote.NO_INTERNET)
            QuizDetailResult.NotFound -> return GamePreparation.QuizNotFound
            is QuizDetailResult.Error -> return GamePreparation.Failed(result.error)
        }
        val seen = seenPhotos.seenPhotoIds(named.plants.map { it.taxonId })
        val drawn = when (val result = photos.draw(quizId, photosPerPlant(rules), seen)) {
            is Result.Success -> result.data
            is Result.Error -> return when (val error = result.error) {
                GamePhotoError.QuizNotFound -> GamePreparation.QuizNotFound
                is GamePhotoError.Failed -> GamePreparation.Failed(error.error)
            }
        }
        // The photos of the detail or of the game before are never kept: they would be shown again.
        val quiz = named.copy(plants = named.plants.map { it.copy(photos = drawn[it.taxonId].orEmpty().distinctBy(PlantPhoto::id)) })
        val questions = generateQuestions(quiz, rules, random) ?: return GamePreparation.TooFewPlants(quiz)
        return GamePreparation.Ready(quiz, questions)
    }
}

/** A plant has two questions at most, so twice the photos of a question never repeats one. */
internal fun photosPerPlant(rules: GameRules): Int =
    (2 * rules.photosPerQuestion).coerceIn(1, MAX_PHOTOS_PER_PLANT)

private fun QuizDetail.withoutPhotos(): PlayableQuiz = PlayableQuiz(
    id = id,
    name = name,
    plants = species.map { QuizPlant(it.taxonId, it.scientificName, it.vernacularName, photos = emptyList()) },
)
