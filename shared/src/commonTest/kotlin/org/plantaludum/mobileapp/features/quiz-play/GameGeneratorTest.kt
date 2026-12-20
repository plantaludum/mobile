package org.plantaludum.mobileapp.features.`quiz-play`

import org.plantaludum.mobileapp.features.`quiz-play`.domain.GameLevel
import org.plantaludum.mobileapp.features.`quiz-play`.domain.GameRules
import org.plantaludum.mobileapp.features.`quiz-play`.domain.NameDisplay
import org.plantaludum.mobileapp.features.`quiz-play`.domain.PlayableQuiz
import org.plantaludum.mobileapp.features.`quiz-play`.domain.Question
import org.plantaludum.mobileapp.features.`quiz-play`.domain.generateQuestions
import org.plantaludum.mobileapp.features.`quiz-play`.domain.orderWithoutNeighbours
import org.plantaludum.mobileapp.features.`quiz-play`.domain.sharedInQuestions
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class GameGeneratorTest {

    private val seeds = 0 until 200

    private fun rules(plants: Int, photos: Int, names: NameDisplay = NameDisplay.BOTH) =
        GameRules(plantCount = plants, photosPerQuestion = photos, names = names, timeLimited = false)

    private fun game(quiz: PlayableQuiz, rules: GameRules, seed: Int): List<Question> =
        generateQuestions(quiz, rules, Random(seed))!!

    private fun photoShares(photos: Int, asked: Int, seed: Int) =
        plant(1, photos).photos.sharedInQuestions(asked, Random(seed)).map { it.size }.sortedDescending()

    @Test
    fun onePhotoGivesOneQuestion() {
        for (asked in 1..3) assertEquals(listOf(1), photoShares(photos = 1, asked = asked, seed = 1))
    }

    @Test
    fun twoPhotosGiveOnePhotoToEachQuestion() {
        for (asked in 1..3) assertEquals(listOf(1, 1), photoShares(photos = 2, asked = asked, seed = 1))
    }

    @Test
    fun threePhotosGiveTwoAndOneUnlessOnePhotoIsAsked() {
        assertEquals(listOf(1, 1), photoShares(photos = 3, asked = 1, seed = 1))
        assertEquals(listOf(2, 1), photoShares(photos = 3, asked = 2, seed = 1))
        assertEquals(listOf(2, 1), photoShares(photos = 3, asked = 3, seed = 1))
    }

    @Test
    fun sixPhotosGiveAsManyAsAskedToEachQuestion() {
        assertEquals(listOf(1, 1), photoShares(photos = 6, asked = 1, seed = 1))
        assertEquals(listOf(2, 2), photoShares(photos = 6, asked = 2, seed = 1))
        assertEquals(listOf(3, 3), photoShares(photos = 6, asked = 3, seed = 1))
    }

    @Test
    fun theLargerShareIsNotAlwaysTheFirstQuestion() {
        val firstSizes = seeds.map { plant(1, 3).photos.sharedInQuestions(2, Random(it)).first().size }.toSet()
        assertEquals(setOf(1, 2), firstSizes)
    }

    @Test
    fun noPhotoAppearsTwiceInAGame() {
        val quiz = playableQuiz(1, 2, 3, 6, 3, 2)
        for (seed in seeds) for (asked in 1..3) {
            val photos = game(quiz, rules(plants = 6, photos = asked), seed).flatMap { it.photos }
            assertEquals(photos.size, photos.map { it.id }.toSet().size, "seed $seed, $asked photos")
        }
    }

    @Test
    fun aQuestionShowsOnlyPhotosOfItsPlantAndAtMostAsManyAsAsked() {
        val quiz = playableQuiz(1, 2, 3, 6, 3, 2)
        for (seed in seeds) for (asked in 1..3) {
            game(quiz, rules(plants = 6, photos = asked), seed).forEach { question ->
                assertTrue(question.photos.size in 1..asked)
                assertTrue(question.plant.photos.containsAll(question.photos))
            }
        }
    }

    @Test
    fun gamesOfFourToTenPlantsNeverAskTheSamePlantTwiceInARow() {
        for (plants in 4..10) {
            val quiz = playableQuiz(*IntArray(plants) { 3 })
            for (seed in seeds) {
                val questions = game(quiz, rules(plants, photos = 2), seed)
                assertEquals(plants * 2, questions.size)
                questions.zipWithNext().forEach { (a, b) -> assertNotEquals(a.plant.taxonId, b.plant.taxonId, "$plants plants, seed $seed") }
                assertTrue(questions.groupingBy { it.plant.taxonId }.eachCount().values.all { it == 2 })
            }
        }
    }

    @Test
    fun aGameOfSixPlantsHasTwelveMixedQuestions() {
        val quiz = playableQuiz(3, 3, 3, 3, 3, 3)
        val orders = seeds.map { seed -> game(quiz, rules(6, 2), seed).map { it.plant.taxonId } }
        assertTrue(orders.all { it.size == 12 })
        assertTrue(orders.toSet().size > 1)
    }

    @Test
    fun aPlantWithASinglePhotoGivesOneQuestion() {
        val quiz = playableQuiz(3, 1, 2, 3)
        for (seed in seeds) {
            val questions = game(quiz, rules(4, 2), seed)
            assertEquals(7, questions.size)
            assertEquals(1, questions.count { it.plant.taxonId == "2" })
            questions.zipWithNext().forEach { (a, b) -> assertNotEquals(a.plant.taxonId, b.plant.taxonId) }
        }
    }

    @Test
    fun theOrderNeverReachesADeadEndWhateverTheNumberOfQuestionsPerPlant() {
        for (seed in seeds) {
            val random = Random(seed)
            val counts = (1..random.nextInt(4, 11)).associateWith { random.nextInt(1, 3) }
            val order = orderWithoutNeighbours(counts, random)
            assertEquals(counts, order.groupingBy { it }.eachCount())
            order.zipWithNext().forEach { (a, b) -> assertNotEquals(a, b, "seed $seed") }
        }
    }

    @Test
    fun aGamePlaysTheNumberOfPlantsAskedDrawnAtRandom() {
        val quiz = playableQuiz(*IntArray(10) { 2 })
        val drawn = seeds.map { seed -> game(quiz, rules(5, 2), seed).map { it.plant.taxonId }.toSet() }
        assertTrue(drawn.all { it.size == 5 })
        assertTrue(drawn.toSet().size > 1)
    }

    @Test
    fun aLevelLargerThanTheQuizPlaysEveryPlayablePlant() {
        val quiz = playableQuiz(2, 2, 0, 2, 2, 2, 2)
        val questions = game(quiz, GameLevel.INTERMEDIATE.rules, seed = 3)
        assertEquals(setOf("1", "2", "4", "5", "6", "7"), questions.map { it.plant.taxonId }.toSet())
    }

    @Test
    fun plantsWithoutAPhotoAreNeverAsked() {
        val quiz = playableQuiz(2, 0, 2, 2, 0, 2)
        for (seed in seeds) assertTrue(game(quiz, rules(6, 2), seed).none { it.plant.taxonId in setOf("2", "5") })
    }

    @Test
    fun fewerThanFourPlayablePlantsGiveNoGame() {
        assertNull(generateQuestions(playableQuiz(2, 2, 2, 0, 0), rules(4, 2), Random(1)))
    }

    @Test
    fun theSameSeedGivesTheSameGame() {
        val quiz = playableQuiz(3, 3, 3, 3, 3, 3, 3)
        assertEquals(game(quiz, rules(5, 2), seed = 42), game(quiz, rules(5, 2), seed = 42))
    }
}
