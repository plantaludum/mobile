package org.plantaludum.mobileapp.features.`quiz-play`

import org.plantaludum.mobileapp.features.`quiz-play`.domain.Answer
import org.plantaludum.mobileapp.features.`quiz-play`.domain.GameIntent
import org.plantaludum.mobileapp.features.`quiz-play`.domain.GameState
import org.plantaludum.mobileapp.features.`quiz-play`.domain.NameDisplay
import org.plantaludum.mobileapp.features.`quiz-play`.domain.Outcome
import org.plantaludum.mobileapp.features.`quiz-play`.domain.PlantLabel
import org.plantaludum.mobileapp.features.`quiz-play`.domain.Question
import org.plantaludum.mobileapp.features.`quiz-play`.domain.QuizPlant
import org.plantaludum.mobileapp.features.`quiz-play`.domain.comparison
import org.plantaludum.mobileapp.features.`quiz-play`.domain.label
import org.plantaludum.mobileapp.features.`quiz-play`.domain.reduce
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class ComparisonTest {

    private val plants = listOf(plant(1), plant(2), plant(3), plant(4), plant(5, photos = 0))

    /** A question on [plant] that shows its photos at [photos], with every plant as an answer under [names]. */
    private fun question(plant: Int, vararg photos: Int, names: NameDisplay = NameDisplay.BOTH): Question {
        val right = plants[plant - 1]
        return Question(
            plant = right,
            label = right.label(names),
            photos = photos.map { right.photos[it] },
            answers = plants.map { Answer(it.taxonId, it.label(names)) },
        )
    }

    private fun GameState.answer(plant: Int): GameState =
        GameIntent.TapAnswer("$plant").let { reduce(it).reduce(it) }

    private fun GameState.next(): GameState = reduce(GameIntent.Continue)

    @Test
    fun theRightPlantShowsTheFirstPhotoOfTheQuestion() {
        val game = GameState(listOf(question(1, 1, 2), question(2, 0))).answer(2)

        val comparison = assertNotNull(game.comparison(0, plants))

        assertEquals(plants[0].photos[1], comparison.right.photo)
        assertEquals(PlantLabel("1", "Plant 1", "Taxon 1"), comparison.right.label)
        assertEquals(0, comparison.questionIndex)
    }

    @Test
    fun thePlantChosenShowsAPhotoAlreadySeen() {
        val game = GameState(listOf(question(2, 1), question(1, 0), question(2, 0))).answer(2).next().answer(2)

        val comparison = assertNotNull(game.comparison(1, plants))

        assertEquals(plants[1].photos[1], comparison.chosen?.photo)
    }

    @Test
    fun thePlantChosenShowsAPhotoThatNoQuestionUsesRatherThanAComingOne() {
        val game = GameState(listOf(question(1, 0), question(2, 0), question(2, 2))).answer(2)

        val comparison = assertNotNull(game.comparison(0, plants))

        assertEquals(plants[1].photos[1], comparison.chosen?.photo)
    }

    @Test
    fun thePlantChosenShowsAComingPhotoWhenItHasNoOther() {
        val game = GameState(listOf(question(1, 0), question(2, 1, 0), question(2, 2))).answer(2)

        val comparison = assertNotNull(game.comparison(0, plants))

        assertEquals(plants[1].photos[1], comparison.chosen?.photo)
    }

    @Test
    fun aPlantChosenWithoutAnyPhotoHasNone() {
        val game = GameState(listOf(question(1, 0))).answer(5)

        val chosen = assertNotNull(game.comparison(0, plants)?.chosen)

        assertNull(chosen.photo)
        assertEquals(PlantLabel("5", "Plant 5", "Taxon 5"), chosen.label)
    }

    @Test
    fun theResultShowsTheSamePhotosAsTheGame() {
        val questions = listOf(question(1, 0), question(2, 0), question(2, 2), question(3, 0))
        val during = GameState(questions).answer(2)
        val after = during.next().answer(3).next().answer(2).next().answer(3).next()

        assertEquals(true, after.isFinished)
        assertEquals(during.comparison(0, plants), after.comparison(0, plants))
    }

    @Test
    fun bothNamesAreShownWhateverTheNamesOfTheGame() {
        val game = GameState(listOf(question(1, 0, names = NameDisplay.COMMON))).answer(2)
        assertEquals(Outcome.Wrong(PlantLabel("2", "Plant 2", null)), game.outcome)

        val comparison = assertNotNull(game.comparison(0, plants))

        assertEquals(PlantLabel("1", "Plant 1", "Taxon 1"), comparison.right.label)
        assertEquals(PlantLabel("2", "Plant 2", "Taxon 2"), comparison.chosen?.label)
    }

    @Test
    fun aMissingNameIsLeftOut() {
        val withoutCommon: List<QuizPlant> = listOf(plant(1, common = null), plant(2, scientific = null))
        val question = Question(
            plant = withoutCommon[0],
            label = withoutCommon[0].label(NameDisplay.BOTH),
            photos = withoutCommon[0].photos.take(1),
            answers = withoutCommon.map { Answer(it.taxonId, it.label(NameDisplay.BOTH)) },
        )
        val game = GameState(listOf(question)).answer(2)

        val comparison = assertNotNull(game.comparison(0, withoutCommon))

        assertEquals(PlantLabel("1", null, "Taxon 1"), comparison.right.label)
        assertEquals(PlantLabel("2", "Plant 2", null), comparison.chosen?.label)
    }

    @Test
    fun aQuestionSkippedOrOutOfTimeHasNoPlantChosen() {
        val questions = listOf(question(1, 0), question(2, 0))
        val game = GameState(questions).reduce(GameIntent.Skip).next().reduce(GameIntent.TimeUp)

        val skipped = assertNotNull(game.comparison(0, plants))
        val timeUp = assertNotNull(game.comparison(1, plants))

        assertEquals(Outcome.Skipped, skipped.outcome)
        assertNull(skipped.chosen)
        assertEquals(plants[0].photos[0], skipped.right.photo)
        assertEquals(Outcome.TimeUp, timeUp.outcome)
        assertNull(timeUp.chosen)
    }

    @Test
    fun aQuestionFoundOrNotAnsweredYetHasNoComparison() {
        val game = GameState(listOf(question(1, 0), question(2, 0))).answer(1)

        assertNull(game.comparison(0, plants))
        assertNull(game.comparison(1, plants))
        assertNull(game.comparison(7, plants))
    }

    @Test
    fun aPlantChosenThatLeftTheQuizKeepsTheNamesOfItsAnswer() {
        val game = GameState(listOf(question(1, 0))).answer(2)

        val chosen = assertNotNull(game.comparison(0, plants.filter { it.taxonId != "2" })?.chosen)

        assertEquals(PlantLabel("2", "Plant 2", "Taxon 2"), chosen.label)
        assertNull(chosen.photo)
    }

    @Test
    fun aQuestionPassedWithoutAPhotoHasNoComparison() {
        val game = GameState(listOf(question(1, 0), question(2, 0))).reduce(GameIntent.PassWithoutPhoto)

        assertEquals(listOf<Outcome>(Outcome.NotShown), game.outcomes)
        assertNull(game.comparison(0, plants))
    }
}
