package org.plantaludum.mobileapp.features.`quiz-play`

import kotlinx.coroutines.test.runTest
import org.plantaludum.mobileapp.core.domain.DataError
import org.plantaludum.mobileapp.features.favorites.quiz
import org.plantaludum.mobileapp.features.`quiz-detail`.FakeQuizDetailRepository
import org.plantaludum.mobileapp.features.`quiz-detail`.domain.QuizDetailResult
import org.plantaludum.mobileapp.features.`quiz-play`.domain.GameLevel
import org.plantaludum.mobileapp.features.`quiz-play`.domain.GamePhotoError
import org.plantaludum.mobileapp.features.`quiz-play`.domain.GamePreparation
import org.plantaludum.mobileapp.features.`quiz-play`.domain.GameRules
import org.plantaludum.mobileapp.features.`quiz-play`.domain.NameDisplay
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

class GamePreparerTest {

    private val intermediate = GameLevel.INTERMEDIATE.rules
    private fun loaded(vararg photoCounts: Int) = FakeQuizDetailRepository(QuizDetailResult.Loaded(quizDetailWithPhotos(*photoCounts)))

    @Test
    fun twiceThePhotosOfAQuestionAreAskedForEachPlant() = runTest {
        val expected = mapOf(GameLevel.DISCOVERY to 6, GameLevel.INTERMEDIATE to 4, GameLevel.EXPERT to 2)
        for ((level, photosPerPlant) in expected) {
            val photos = FakeGamePhotoRepository(playableQuiz(6, 6, 6, 6, 6))

            gamePreparer(loaded(3, 3, 3, 3, 3), photos).prepare("q1", level.rules)

            assertEquals(photosPerPlant, photos.requests.single().photosPerPlant, "$level")
            assertEquals("q1", photos.requests.single().quizId)
        }
    }

    @Test
    fun theNumberAskedStaysWithinWhatTheServerAccepts() = runTest {
        val photos = FakeGamePhotoRepository(playableQuiz(6, 6, 6, 6))
        val stored = GameRules(plantCount = 4, photosPerQuestion = 9, names = NameDisplay.BOTH, timeLimited = false)

        gamePreparer(loaded(3, 3, 3, 3), photos).prepare("q1", stored)

        assertEquals(6, photos.requests.single().photosPerPlant)
    }

    @Test
    fun theSeenPhotosOfEveryPlantOfTheQuizAreSentAlsoForThePlantsNotPlayed() = runTest {
        val photos = FakeGamePhotoRepository(playableQuiz(6, 6, 6, 6, 6, 6))
        val seen = FakeSeenPhotoRepository(mapOf("1" to listOf(101L, 100L), "6" to listOf(600L), "99" to listOf(1L)))
        val fourPlants = intermediate.copy(plantCount = 4)

        gamePreparer(loaded(3, 3, 3, 3, 3, 3), photos, seen).prepare("q1", fourPlants)

        assertEquals(listOf(listOf("1", "2", "3", "4", "5", "6")), seen.asked)
        assertEquals(mapOf("1" to listOf(101L, 100L), "6" to listOf(600L)), photos.requests.single().seen)
    }

    @Test
    fun theQuestionsUseThePhotosDrawnAndNeverThoseOfTheDetail() = runTest {
        // The detail has the photos 100 to 102 of the plant 1, and the draw serves others.
        val drawn = playableQuiz(4, 4, 4, 4).let { quiz ->
            quiz.copy(plants = quiz.plants.map { plant -> plant.copy(photos = plant.photos.map { it.copy(id = it.id + 50) }) })
        }

        val ready = assertIs<GamePreparation.Ready>(gamePreparer(loaded(3, 3, 3, 3), FakeGamePhotoRepository(drawn)).prepare("q1", intermediate))

        val used = ready.questions.flatMap { it.photos }
        assertTrue(used.all { it.id % 100 >= 50 })
        assertEquals(drawn.plants, ready.quiz.plants)
        assertEquals("Quiz q1", ready.quiz.name)
    }

    @Test
    fun noPhotoIsRepeatedInAGameEvenWhenTheServerRepeatsOne() = runTest {
        val stock = playableQuiz(4, 4, 4, 4, 4).let { quiz ->
            quiz.copy(plants = quiz.plants.map { it.copy(photos = it.photos + it.photos.first()) })
        }

        val ready = assertIs<GamePreparation.Ready>(
            gamePreparer(loaded(3, 3, 3, 3, 3), FakeGamePhotoRepository(stock)).prepare("q1", GameLevel.DISCOVERY.rules),
        )

        val used = ready.questions.flatMap { it.photos }.map { it.id }
        assertEquals(used.toSet().size, used.size)
        assertEquals(10, ready.questions.size)
        assertTrue(ready.questions.all { it.photos.size == 2 })
    }

    @Test
    fun aPlantWithoutAPhotoIsNotPlayedAndStaysAPossibleWrongAnswer() = runTest {
        val ready = assertIs<GamePreparation.Ready>(
            gamePreparer(loaded(3, 3, 3, 3, 3), FakeGamePhotoRepository(playableQuiz(4, 4, 4, 4, 0))).prepare("q1", intermediate),
        )

        assertEquals(setOf("1", "2", "3", "4"), ready.questions.map { it.plant.taxonId }.toSet())
        assertEquals(5, ready.quiz.plants.size)
        assertTrue(ready.questions.all { question -> question.answers.any { it.taxonId == "5" } })
    }

    @Test
    fun thePlantsNotPlayedAlsoReceivePhotosForTheComparison() = runTest {
        val fourPlants = intermediate.copy(plantCount = 4)

        val ready = assertIs<GamePreparation.Ready>(
            gamePreparer(loaded(3, 3, 3, 3, 3, 3), FakeGamePhotoRepository(playableQuiz(4, 4, 4, 4, 4, 4))).prepare("q1", fourPlants),
        )

        assertEquals(4, ready.questions.map { it.plant.taxonId }.toSet().size)
        assertTrue(ready.quiz.plants.all { it.photos.size == 4 })
    }

    @Test
    fun fewerThanFourPlantsWithAPhotoGiveNoGame() = runTest {
        val result = gamePreparer(loaded(3, 3, 3, 3), FakeGamePhotoRepository(playableQuiz(4, 4, 4, 0))).prepare("q1", intermediate)

        assertEquals("Quiz q1", assertIs<GamePreparation.TooFewPlants>(result).quiz.name)
    }

    @Test
    fun aReplayReusesTheQuizInMemoryForTheNamesAndDrawsNewPhotos() = runTest {
        val quizzes = loaded(3, 3, 3, 3)
        val photos = FakeGamePhotoRepository(playableQuiz(8, 8, 8, 8))
        val seen = FakeSeenPhotoRepository()
        val preparer = gamePreparer(quizzes, photos, seen)
        val first = assertIs<GamePreparation.Ready>(preparer.prepare("q1", intermediate))
        first.questions.flatMap { question -> question.photos.map { question.plant.taxonId to it.id } }
            .forEach { (taxonId, photoId) -> seen.markSeen(taxonId, photoId) }

        val second = assertIs<GamePreparation.Ready>(preparer.prepare("q1", intermediate, known = first.quiz))

        assertEquals(1, quizzes.loads)
        assertEquals(2, photos.requests.size)
        val firstPhotos = first.questions.flatMap { it.photos }.toSet()
        assertTrue(second.questions.flatMap { it.photos }.none { it in firstPhotos })
        assertEquals(first.quiz.plants.map { it.vernacularName }, second.quiz.plants.map { it.vernacularName })
    }

    @Test
    fun whenEveryPhotoWasSeenThoseSeenTheLongestAgoComeBack() = runTest {
        val photos = FakeGamePhotoRepository(playableQuiz(4, 4, 4, 4))
        val seen = FakeSeenPhotoRepository(mapOf("1" to listOf(103L, 101L, 100L, 102L)))
        val expert = GameLevel.EXPERT.rules

        val ready = assertIs<GamePreparation.Ready>(gamePreparer(loaded(3, 3, 3, 3), photos, seen).prepare("q1", expert))

        assertEquals(setOf(103L, 101L), ready.questions.filter { it.plant.taxonId == "1" }.flatMap { it.photos }.map { it.id }.toSet())
    }

    @Test
    fun aDetailThatCannotBeLoadedAsksForNoPhoto() = runTest {
        val photos = FakeGamePhotoRepository()
        val failures = mapOf(
            QuizDetailResult.NotFound to GamePreparation.QuizNotFound,
            QuizDetailResult.Error(DataError.Remote.SERVER) to GamePreparation.Failed(DataError.Remote.SERVER),
            QuizDetailResult.OfflineSnapshot(quiz("q1")) to GamePreparation.Failed(DataError.Remote.NO_INTERNET),
        )
        for ((detail, expected) in failures) {
            assertEquals(expected, gamePreparer(FakeQuizDetailRepository(detail), photos).prepare("q1", intermediate))
        }
        assertTrue(photos.requests.isEmpty())
    }

    @Test
    fun aDrawThatFailsGivesNoGameAndThePhotosOfTheDetailAreNotUsedInstead() = runTest {
        val photos = FakeGamePhotoRepository()

        photos.failure = GamePhotoError.Failed(DataError.Remote.NO_INTERNET)
        assertEquals(GamePreparation.Failed(DataError.Remote.NO_INTERNET), gamePreparer(loaded(3, 3, 3, 3), photos).prepare("q1", intermediate))

        photos.failure = GamePhotoError.QuizNotFound
        assertEquals(GamePreparation.QuizNotFound, gamePreparer(loaded(3, 3, 3, 3), photos).prepare("q1", intermediate))
    }
}
