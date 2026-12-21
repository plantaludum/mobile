package org.plantaludum.mobileapp.features.`quiz-play`

import org.plantaludum.mobileapp.features.`quiz-play`.domain.GameIntent
import org.plantaludum.mobileapp.features.`quiz-play`.domain.GameRules
import org.plantaludum.mobileapp.features.`quiz-play`.domain.GameState
import org.plantaludum.mobileapp.features.`quiz-play`.domain.NameDisplay
import org.plantaludum.mobileapp.features.`quiz-play`.domain.Outcome
import org.plantaludum.mobileapp.features.`quiz-play`.domain.generateQuestions
import org.plantaludum.mobileapp.features.`quiz-play`.domain.reduce
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

class GameReducerTest {

    private val start = GameState(
        generateQuestions(playableQuiz(2, 2, 2, 2, 2), GameRules(4, 2, NameDisplay.BOTH, timeLimited = false), Random(1))!!,
    )

    private val GameState.right get() = question!!.plant.taxonId
    private val GameState.wrong get() = question!!.answers.first { it.taxonId != right }
    private val GameState.otherWrong get() = question!!.answers.last { it.taxonId != right }

    private fun GameState.tap(taxonId: String) = reduce(GameIntent.TapAnswer(taxonId))

    @Test
    fun aFirstTapSelectsWithoutValidating() {
        val state = start.tap(start.right)
        assertEquals(start.right, state.selectedTaxonId)
        assertTrue(state.isAnswering)
        assertNull(state.outcome)
    }

    @Test
    fun aTapOnAnotherAnswerChangesTheSelection() {
        val state = start.tap(start.wrong.taxonId).tap(start.right)
        assertEquals(start.right, state.selectedTaxonId)
        assertTrue(state.isAnswering)
    }

    @Test
    fun aSecondTapOnTheRightAnswerValidatesIt() {
        val state = start.tap(start.right).tap(start.right)
        assertEquals(Outcome.Right, state.outcome)
        assertFalse(state.isAnswering)
        assertNull(state.selectedTaxonId)
    }

    @Test
    fun aSecondTapOnAWrongAnswerKeepsTheAnswerGiven() {
        val wrong = start.wrong
        val state = start.tap(wrong.taxonId).tap(wrong.taxonId)
        assertEquals(Outcome.Wrong(wrong.label), state.outcome)
    }

    @Test
    fun aTapOnAnAnswerThatIsNotProposedChangesNothing() {
        assertSame(start, start.tap("unknown"))
    }

    @Test
    fun skipCountsTheQuestionAsSkippedAndDoesNotJudgeTheSelection() {
        val state = start.tap(start.wrong.taxonId).reduce(GameIntent.Skip)
        assertEquals(Outcome.Skipped, state.outcome)
        assertNull(state.selectedTaxonId)
    }

    @Test
    fun theEndOfTheTimeCountsTheQuestionAsOutOfTimeEvenWithASelection() {
        val state = start.tap(start.right).reduce(GameIntent.TimeUp)
        assertEquals(Outcome.TimeUp, state.outcome)
    }

    @Test
    fun nothingChangesAfterTheValidationUntilContinue() {
        val validated = start.tap(start.wrong.taxonId).tap(start.wrong.taxonId)
        assertSame(validated, validated.tap(start.right))
        assertSame(validated, validated.tap(start.otherWrong.taxonId))
        assertSame(validated, validated.reduce(GameIntent.Skip))
        assertSame(validated, validated.reduce(GameIntent.TimeUp))
    }

    @Test
    fun continueDoesNothingWhileTheQuestionIsNotAnswered() {
        assertSame(start, start.reduce(GameIntent.Continue))
        val selected = start.tap(start.right)
        assertSame(selected, selected.reduce(GameIntent.Continue))
    }

    @Test
    fun continueShowsTheNextQuestionWithNoAnswerSelected() {
        val next = start.reduce(GameIntent.Skip).reduce(GameIntent.Continue)
        assertEquals(1, next.index)
        assertTrue(next.isAnswering)
        assertNull(next.selectedTaxonId)
        assertEquals(listOf<Outcome>(Outcome.Skipped), next.outcomes)
    }

    @Test
    fun continueOnTheLastQuestionEndsTheGame() {
        var state = start
        repeat(start.questions.size - 1) { state = state.tap(state.right).tap(state.right).reduce(GameIntent.Continue) }
        assertFalse(state.isFinished)

        state = state.reduce(GameIntent.TimeUp)
        assertFalse(state.isFinished)
        state = state.reduce(GameIntent.Continue)

        assertTrue(state.isFinished)
        assertEquals(start.questions.size, state.outcomes.size)
        assertEquals(Outcome.TimeUp, state.outcomes.last())
    }

    @Test
    fun aFinishedGameIgnoresEveryIntent() {
        var state = start
        repeat(start.questions.size) { state = state.reduce(GameIntent.Skip).reduce(GameIntent.Continue) }
        listOf(GameIntent.TapAnswer("1"), GameIntent.Skip, GameIntent.TimeUp, GameIntent.Continue, GameIntent.PassWithoutPhoto).forEach {
            assertSame(state, state.reduce(it))
        }
    }

    @Test
    fun passingAQuestionWithoutAPhotoShowsTheNextOneInOneStep() {
        val next = start.tap(start.wrong.taxonId).reduce(GameIntent.PassWithoutPhoto)

        assertEquals(1, next.index)
        assertEquals(listOf<Outcome>(Outcome.NotShown), next.outcomes)
        assertNull(next.selectedTaxonId)
        assertTrue(next.isAnswering)
        assertEquals(0, next.countedQuestions.size)
    }

    @Test
    fun aQuestionWhoseRightAnswerIsShownCannotBePassedWithoutAPhoto() {
        val skipped = start.reduce(GameIntent.Skip)

        assertSame(skipped, skipped.reduce(GameIntent.PassWithoutPhoto))
    }

    @Test
    fun passingTheLastQuestionWithoutAPhotoEndsTheGame() {
        var state = start
        repeat(start.questions.size - 1) { state = state.tap(state.right).tap(state.right).reduce(GameIntent.Continue) }

        state = state.reduce(GameIntent.PassWithoutPhoto)

        assertTrue(state.isFinished)
        assertEquals(Outcome.NotShown, state.outcomes.last())
        assertEquals(start.questions.size - 1, state.countedQuestions.size)
    }
}
