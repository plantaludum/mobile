package org.plantaludum.mobileapp.features.`quiz-play`

import org.plantaludum.mobileapp.features.`quiz-play`.domain.GameIntent
import org.plantaludum.mobileapp.features.`quiz-play`.domain.GameLevel
import org.plantaludum.mobileapp.features.`quiz-play`.domain.GameRules
import org.plantaludum.mobileapp.features.`quiz-play`.domain.GameSettings
import org.plantaludum.mobileapp.features.`quiz-play`.domain.GameState
import org.plantaludum.mobileapp.features.`quiz-play`.domain.GameStatus
import org.plantaludum.mobileapp.features.`quiz-play`.domain.Mistake
import org.plantaludum.mobileapp.features.`quiz-play`.domain.NameDisplay
import org.plantaludum.mobileapp.features.`quiz-play`.domain.Outcome
import org.plantaludum.mobileapp.features.`quiz-play`.domain.PlantPhoto
import org.plantaludum.mobileapp.features.`quiz-play`.domain.generateQuestions
import org.plantaludum.mobileapp.features.`quiz-play`.domain.reduce
import org.plantaludum.mobileapp.features.`quiz-play`.domain.status
import org.plantaludum.mobileapp.features.`quiz-play`.domain.toResult
import org.plantaludum.mobileapp.features.`quiz-play`.presentation.game.components.photoCredit
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds

class GameResultTest {

    private val custom = GameSettings.Custom(GameRules(plantCount = 4, photosPerQuestion = 2, names = NameDisplay.COMMON, timeLimited = true))
    private val intermediate = GameSettings.Level(GameLevel.INTERMEDIATE)

    private fun newGame(settings: GameSettings, vararg photoCounts: Int = intArrayOf(3, 3, 3, 3, 3)) =
        GameState(generateQuestions(playableQuiz(*photoCounts), settings.rules, Random(5))!!)

    private fun GameState.answerRight() = reduce(GameIntent.TapAnswer(question!!.plant.taxonId)).reduce(GameIntent.TapAnswer(question!!.plant.taxonId))
    private fun GameState.answerWrong(): GameState {
        val wrong = question!!.answers.first { it.taxonId != question!!.plant.taxonId }.taxonId
        return reduce(GameIntent.TapAnswer(wrong)).reduce(GameIntent.TapAnswer(wrong))
    }

    /** Plays the whole game; [answer] decides each question from its index and its plant. */
    private fun GameState.playAll(answer: GameState.(index: Int, taxonId: String) -> GameState): GameState {
        var state = this
        while (!state.isFinished) state = state.answer(state.index, state.question!!.plant.taxonId).reduce(GameIntent.Continue)
        return state
    }

    @Test
    fun theResultGivesTheRightAnswersTheTotalTheTimeAndTheSettings() {
        val finished = newGame(custom).playAll { index, _ -> if (index < 3) answerWrong() else answerRight() }

        val result = finished.toResult(custom, 252.seconds)

        assertEquals(8, result.questionCount)
        assertEquals(5, result.rightCount)
        assertEquals(252.seconds, result.elapsed)
        assertEquals(custom, result.settings)
        assertEquals(4, result.plantsPlayed)
        assertFalse(result.isFlawless)
    }

    @Test
    fun aLevelLargerThanTheQuizRecallsThePlantsReallyPlayed() {
        val result = newGame(intermediate, 2, 2, 2, 2, 2, 2).playAll { _, _ -> answerRight() }.toResult(intermediate, 10.seconds)
        assertEquals(6, result.plantsPlayed)
        assertEquals(12, result.questionCount)
    }

    @Test
    fun eachPlantAppearsOnceWithAPhotoSeenInTheGameAndTheOutcomeOfEachQuestion() {
        val game = newGame(custom)
        val firstPlant = game.question!!.plant.taxonId
        val finished = game.playAll { index, _ -> if (index == 0) answerWrong() else answerRight() }

        val result = finished.toResult(custom, 10.seconds)

        assertEquals(result.plants.size, result.plants.map { it.label.taxonId }.toSet().size)
        assertEquals(finished.questions.map { it.plant.taxonId }.distinct(), result.plants.map { it.label.taxonId })
        result.plants.forEach { plant ->
            val shown = finished.questions.filter { it.plant.taxonId == plant.label.taxonId }.flatMap { it.photos }
            assertTrue(plant.photo in shown)
            assertEquals(2, plant.outcomes.size)
        }
        val missedOnce = result.plants.single { it.label.taxonId == firstPlant }
        assertEquals(1, missedOnce.outcomes.count { it == Outcome.Right })
        assertEquals(1, missedOnce.outcomes.count { it is Outcome.Wrong })
    }

    @Test
    fun aPlantWithASinglePhotoHasASingleOutcome() {
        val result = newGame(custom, 3, 1, 3, 3).playAll { _, _ -> answerRight() }.toResult(custom, 10.seconds)
        assertEquals(7, result.questionCount)
        assertEquals(listOf(1), result.plants.filter { it.label.taxonId == "2" }.map { it.outcomes.size })
    }

    @Test
    fun theMistakesAreListedInTheOrderOfTheGameWithTheirKind() {
        val game = newGame(custom)
        val finished = game.playAll { index, _ ->
            when (index) {
                1 -> answerWrong()
                3 -> reduce(GameIntent.Skip)
                6 -> reduce(GameIntent.TimeUp)
                else -> answerRight()
            }
        }

        val mistakes = finished.toResult(custom, 10.seconds).mistakes

        assertEquals(listOf(1, 3, 6).map { finished.questions[it].label }, mistakes.map { it.plant })
        assertTrue(mistakes[0].outcome is Outcome.Wrong)
        val given = (mistakes[0].outcome as Outcome.Wrong).given
        assertTrue(finished.questions[1].answers.any { it.label == given && it.taxonId != finished.questions[1].plant.taxonId })
        assertEquals(Outcome.Skipped, mistakes[1].outcome)
        assertEquals(Outcome.TimeUp, mistakes[2].outcome)
    }

    @Test
    fun aPlantMissedTwiceGivesTwoMistakes() {
        val game = newGame(custom)
        val missed = game.question!!.plant.taxonId
        val finished = game.playAll { _, taxonId -> if (taxonId == missed) answerWrong() else answerRight() }

        val result = finished.toResult(custom, 10.seconds)

        assertEquals(2, result.mistakes.size)
        assertTrue(result.mistakes.all { it.plant.taxonId == missed })
        assertEquals(2, result.plants.single { it.label.taxonId == missed }.outcomes.count { it is Outcome.Wrong })
        assertEquals(result.questionCount - 2, result.rightCount)
    }

    @Test
    fun theNamesOfTheResultFollowTheSettingsOfTheGame() {
        val result = newGame(custom).playAll { index, _ -> if (index == 0) answerWrong() else answerRight() }.toResult(custom, 10.seconds)
        assertTrue(result.plants.all { it.label.common != null && it.label.scientific == null })
        assertTrue(result.mistakes.all { (it.outcome as Outcome.Wrong).given.scientific == null })
    }

    @Test
    fun aFlawlessGameAtIntermediateOffersExpert() {
        val result = newGame(intermediate).playAll { _, _ -> answerRight() }.toResult(intermediate, 188.seconds)
        assertTrue(result.isFlawless)
        assertEquals(emptyList<Mistake>(), result.mistakes)
        assertTrue(result.offersExpert)
    }

    @Test
    fun aFlawlessGameAtExpertOffersNoOtherLevel() {
        val expert = GameSettings.Level(GameLevel.EXPERT)
        val result = newGame(expert).playAll { _, _ -> answerRight() }.toResult(expert, 60.seconds)
        assertTrue(result.isFlawless)
        assertFalse(result.offersExpert)
    }

    @Test
    fun aFlawlessGameWithCustomSettingsOffersExpertEvenWithTheSameValues() {
        val likeExpert = GameSettings.Custom(GameLevel.EXPERT.rules.copy(plantCount = 5))
        for (settings in listOf(custom, likeExpert)) {
            val result = newGame(settings).playAll { _, _ -> answerRight() }.toResult(settings, 60.seconds)
            assertTrue(result.offersExpert)
        }
    }

    @Test
    fun aGameWithAMistakeNeverOffersExpert() {
        val result = newGame(intermediate).playAll { index, _ -> if (index == 0) reduce(GameIntent.Skip) else answerRight() }.toResult(intermediate, 60.seconds)
        assertFalse(result.offersExpert)
    }

    @Test
    fun everyPhotoOfTheResultHasACredit() {
        val result = newGame(custom).playAll { _, _ -> answerRight() }.toResult(custom, 10.seconds)
        result.plants.forEach { assertTrue(photoCredit(it.photo).isNotBlank()) }
    }

    @Test
    fun theCreditGivesTheAuthorAndAReadableLicence() {
        assertEquals("Alex — CC BY-NC", photoCredit(PlantPhoto(1, "u", "Alex — CC_BY_NC", "CC_BY_NC")))
        assertEquals("CC BY", photoCredit(PlantPhoto(1, "u", "", "CC_BY")))
        assertEquals("UNKNOWN", photoCredit(PlantPhoto(1, "u", "UNKNOWN", "UNKNOWN")))
    }

    private val sixteenQuestions = GameSettings.Custom(GameRules(plantCount = 8, photosPerQuestion = 2, names = NameDisplay.COMMON, timeLimited = false))

    private fun gameOfSixteen() = newGame(sixteenQuestions, 4, 4, 4, 4, 4, 4, 4, 4).also { assertEquals(16, it.questions.size) }

    @Test
    fun aQuestionPassedWithoutAPhotoLeavesTheTotalAndTheMistakes() {
        val finished = gameOfSixteen().playAll { index, _ ->
            when (index) {
                2 -> reduce(GameIntent.PassWithoutPhoto)
                5 -> answerWrong()
                9 -> reduce(GameIntent.Skip)
                else -> answerRight()
            }
        }

        val result = finished.toResult(sixteenQuestions, 60.seconds)

        assertEquals(13, result.rightCount)
        assertEquals(15, result.questionCount)
        assertEquals(1, result.notShownCount)
        assertEquals(listOf(5, 9), result.mistakes.map { it.questionIndex })
        assertTrue(result.mistakes.none { it.outcome == Outcome.NotShown })
        assertTrue(result.hasQuestionThatCounts)
        assertFalse(result.isFlawless)
        assertEquals(GameStatus.COMPLETED, finished.status)
    }

    @Test
    fun aPlantAppearsOnlyWithItsQuestionsThatCount() {
        val game = gameOfSixteen()
        val neverShown = game.questions[0].plant.taxonId
        val shownOnce = game.questions.first { it.plant.taxonId != neverShown }.plant.taxonId
        val firstOfShownOnce = game.questions.indexOfFirst { it.plant.taxonId == shownOnce }
        val finished = game.playAll { index, taxonId ->
            if (taxonId == neverShown || index == firstOfShownOnce) reduce(GameIntent.PassWithoutPhoto) else answerRight()
        }

        val result = finished.toResult(sixteenQuestions, 60.seconds)

        assertEquals(3, result.notShownCount)
        assertEquals(13, result.questionCount)
        assertEquals(7, result.plantsPlayed)
        assertTrue(result.plants.none { it.label.taxonId == neverShown })
        val plant = result.plants.single { it.label.taxonId == shownOnce }
        assertEquals(listOf<Outcome>(Outcome.Right), plant.outcomes)
        val questionThatCounts = finished.questions.last { it.plant.taxonId == shownOnce }
        assertTrue(plant.photo in questionThatCounts.photos)
        assertTrue(result.plants.all { played -> played.outcomes.none { it == Outcome.NotShown } })
    }

    @Test
    fun aGameWithoutMistakeIsFlawlessEvenWithAQuestionThatDoesNotCount() {
        val result = gameOfSixteen()
            .playAll { index, _ -> if (index == 0) reduce(GameIntent.PassWithoutPhoto) else answerRight() }
            .toResult(sixteenQuestions, 60.seconds)

        assertEquals(15, result.rightCount)
        assertEquals(emptyList<Mistake>(), result.mistakes)
        assertTrue(result.isFlawless)
        assertTrue(result.offersExpert)
    }

    @Test
    fun aGameWithoutAnyQuestionThatCountsIsNeitherFlawlessNorCompleted() {
        val finished = gameOfSixteen().playAll { _, _ -> reduce(GameIntent.PassWithoutPhoto) }

        val result = finished.toResult(sixteenQuestions, 0.seconds)

        assertTrue(finished.isFinished)
        assertEquals(0, result.questionCount)
        assertEquals(0, result.rightCount)
        assertEquals(16, result.notShownCount)
        assertEquals(0, result.plantsPlayed)
        assertEquals(emptyList<Mistake>(), result.mistakes)
        assertFalse(result.hasQuestionThatCounts)
        assertFalse(result.isFlawless)
        assertFalse(result.offersExpert)
        assertEquals(GameStatus.ABANDONED, finished.status)
    }

    @Test
    fun aGameThatIsStillPlayedIsInProgress() {
        assertEquals(GameStatus.IN_PROGRESS, gameOfSixteen().reduce(GameIntent.PassWithoutPhoto).status)
    }
}
