package org.plantaludum.mobileapp.features.`quiz-play`

import org.plantaludum.mobileapp.features.`quiz-play`.domain.GameIntent
import org.plantaludum.mobileapp.features.`quiz-play`.domain.GameRules
import org.plantaludum.mobileapp.features.`quiz-play`.domain.GameState
import org.plantaludum.mobileapp.features.`quiz-play`.domain.NameDisplay
import org.plantaludum.mobileapp.features.`quiz-play`.domain.generateQuestions
import org.plantaludum.mobileapp.features.`quiz-play`.domain.reduce
import org.plantaludum.mobileapp.features.`quiz-play`.presentation.game.AnswerMark
import org.plantaludum.mobileapp.features.`quiz-play`.presentation.game.FeedbackTone
import org.plantaludum.mobileapp.features.`quiz-play`.presentation.game.PhotoDescription
import org.plantaludum.mobileapp.features.`quiz-play`.presentation.game.announcesTimeLeft
import org.plantaludum.mobileapp.features.`quiz-play`.presentation.game.answersUi
import org.plantaludum.mobileapp.features.`quiz-play`.presentation.game.feedbackUi
import org.plantaludum.mobileapp.features.`quiz-play`.presentation.game.formatClock
import org.plantaludum.mobileapp.features.`quiz-play`.presentation.game.photoDescription
import plantaludum.shared.generated.resources.Res
import plantaludum.shared.generated.resources.play_cd_answer_choose
import plantaludum.shared.generated.resources.play_cd_answer_right
import plantaludum.shared.generated.resources.play_cd_answer_validate
import plantaludum.shared.generated.resources.play_cd_answer_wrong
import plantaludum.shared.generated.resources.play_cd_answers_waiting
import plantaludum.shared.generated.resources.play_cd_feedback_skipped
import plantaludum.shared.generated.resources.play_cd_feedback_time_up
import plantaludum.shared.generated.resources.play_feedback_right
import plantaludum.shared.generated.resources.play_feedback_skipped
import plantaludum.shared.generated.resources.play_feedback_time_up
import plantaludum.shared.generated.resources.play_feedback_wrong
import plantaludum.shared.generated.resources.play_hint_choose
import plantaludum.shared.generated.resources.play_hint_validate
import plantaludum.shared.generated.resources.play_skip_not_counted
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class QuestionUiTest {

    private val start = GameState(
        generateQuestions(playableQuiz(2, 2, 2, 2, 2), GameRules(5, 2, NameDisplay.BOTH, timeLimited = true), Random(1))!!,
    )
    private val right = start.question!!.plant.taxonId
    private val wrong = start.question!!.answers.first { it.taxonId != right }.taxonId
    private val rightName = start.question!!.label.text

    private fun GameState.tap(taxonId: String) = reduce(GameIntent.TapAnswer(taxonId))
    private fun GameState.marks() = answersUi().associate { it.taxonId to it.mark }

    @Test
    fun beforeAnyTapEveryAnswerOffersToBeChosen() {
        val answers = start.answersUi()
        assertEquals(start.question!!.answers.map { it.taxonId }, answers.map { it.taxonId })
        assertTrue(answers.all { it.mark == AnswerMark.NONE && it.isEnabled && !it.isSelected })
        assertTrue(answers.all { it.actionLabel == Res.string.play_cd_answer_choose && it.outcomeLabel == null })
        assertEquals(Res.string.play_hint_choose, start.feedbackUi()!!.text)
    }

    @Test
    fun untilAPhotoIsVisibleNoAnswerReactsAndTheLineSaysWhatSkipDoes() {
        val answers = start.answersUi(canAnswer = false)
        assertTrue(answers.none { it.isEnabled })
        assertTrue(answers.all { it.mark == AnswerMark.NONE && it.actionLabel == null && it.outcomeLabel == null })

        val feedback = start.feedbackUi(isPhotoVisible = false)!!
        assertEquals(Res.string.play_skip_not_counted, feedback.text)
        assertEquals(Res.string.play_cd_answers_waiting, feedback.spoken)
        assertEquals(FeedbackTone.HINT, feedback.tone)
        assertNull(feedback.rightPlant)
    }

    @Test
    fun onceTheAnswerIsShownTheLineNoLongerDependsOnThePhoto() {
        val skipped = start.reduce(GameIntent.Skip)
        assertEquals(skipped.feedbackUi(), skipped.feedbackUi(isPhotoVisible = false))
    }

    @Test
    fun theSelectedAnswerIsAnnouncedAsSelectedWithValidateAsItsAction() {
        val state = start.tap(wrong)
        val selected = state.answersUi().single { it.taxonId == wrong }
        assertTrue(selected.isSelected)
        assertEquals(AnswerMark.SELECTED, selected.mark)
        assertEquals(Res.string.play_cd_answer_validate, selected.actionLabel)
        assertTrue(state.answersUi().filter { it.taxonId != wrong }.all { it.actionLabel == Res.string.play_cd_answer_choose })
        assertEquals(Res.string.play_hint_validate, state.feedbackUi()!!.text)
        assertEquals(FeedbackTone.HINT, state.feedbackUi()!!.tone)
    }

    @Test
    fun theSelectionDoesNotRevealTheRightAnswer() {
        val state = start.tap(wrong)
        assertTrue(state.answersUi().none { it.mark == AnswerMark.RIGHT || it.outcomeLabel != null })
        assertNull(state.feedbackUi()!!.rightPlant)
    }

    @Test
    fun aRightAnswerIsMarkedAndTheAnswersNoLongerReact() {
        val state = start.tap(right).tap(right)
        assertEquals(AnswerMark.RIGHT, state.marks().getValue(right))
        assertEquals(1, state.marks().values.count { it != AnswerMark.NONE })
        assertTrue(state.answersUi().none { it.isEnabled })
        assertEquals(Res.string.play_cd_answer_right, state.answersUi().single { it.taxonId == right }.outcomeLabel)
        assertEquals(Res.string.play_feedback_right, state.feedbackUi()!!.text)
        assertEquals(FeedbackTone.RIGHT, state.feedbackUi()!!.tone)
    }

    @Test
    fun aWrongAnswerIsMarkedWithTheRightOneAndTheTextNamesTheRightPlant() {
        val state = start.tap(wrong).tap(wrong)
        assertEquals(AnswerMark.WRONG, state.marks().getValue(wrong))
        assertEquals(AnswerMark.RIGHT, state.marks().getValue(right))
        assertEquals(Res.string.play_cd_answer_wrong, state.answersUi().single { it.taxonId == wrong }.outcomeLabel)
        val feedback = state.feedbackUi()!!
        assertEquals(Res.string.play_feedback_wrong, feedback.text)
        assertEquals(rightName, feedback.rightPlant)
        assertEquals(FeedbackTone.MISSED, feedback.tone)
    }

    @Test
    fun afterAWrongAnswerTheTextIsKeptForTheScreenReaderOnly() {
        assertFalse(start.tap(wrong).tap(wrong).feedbackUi()!!.isShown)
        assertTrue(start.tap(right).tap(right).feedbackUi()!!.isShown)
        assertTrue(start.reduce(GameIntent.Skip).feedbackUi()!!.isShown)
        assertTrue(start.reduce(GameIntent.TimeUp).feedbackUi()!!.isShown)
    }

    @Test
    fun aSkipShowsTheRightAnswerWithoutJudgingTheSelection() {
        val state = start.tap(wrong).reduce(GameIntent.Skip)
        assertEquals(AnswerMark.RIGHT, state.marks().getValue(right))
        assertEquals(AnswerMark.NONE, state.marks().getValue(wrong))
        assertEquals(Res.string.play_feedback_skipped, state.feedbackUi()!!.text)
        assertEquals(Res.string.play_cd_feedback_skipped, state.feedbackUi()!!.spoken)
        assertEquals(rightName, state.feedbackUi()!!.rightPlant)
    }

    @Test
    fun theEndOfTheTimeShowsTheRightAnswerAndSaysThatTheTimeIsUp() {
        val state = start.tap(wrong).reduce(GameIntent.TimeUp)
        assertEquals(AnswerMark.RIGHT, state.marks().getValue(right))
        assertEquals(AnswerMark.NONE, state.marks().getValue(wrong))
        assertEquals(Res.string.play_feedback_time_up, state.feedbackUi()!!.text)
        assertEquals(Res.string.play_cd_feedback_time_up, state.feedbackUi()!!.spoken)
        assertEquals(rightName, state.feedbackUi()!!.rightPlant)
    }

    @Test
    fun aPhotoIsDescribedWithoutThePlantUntilTheRightAnswerIsShown() {
        val photos = start.question!!.photos.size
        assertEquals(PhotoDescription(number = 1, count = photos, plant = null), start.photoDescription(0))
        assertEquals(PhotoDescription(number = 1, count = photos, plant = null), start.tap(right).photoDescription(0))
        assertEquals(PhotoDescription(number = 1, count = photos, plant = rightName), start.reduce(GameIntent.Skip).photoDescription(0))
    }

    @Test
    fun onlyTheLastFiveSecondsOfAQuestionAreAnnounced() {
        assertFalse(announcesTimeLeft(20, isAnswering = true))
        assertFalse(announcesTimeLeft(15, isAnswering = true))
        assertFalse(announcesTimeLeft(6, isAnswering = true))
        (1..5).forEach { assertTrue(announcesTimeLeft(it, isAnswering = true), "$it s") }
        assertFalse(announcesTimeLeft(0, isAnswering = true))
    }

    @Test
    fun theTimeIsNotAnnouncedWithoutALimitNorOnceTheAnswerIsShown() {
        assertFalse(announcesTimeLeft(null, isAnswering = true))
        assertFalse(announcesTimeLeft(3, isAnswering = false))
    }

    @Test
    fun theClockShowsMinutesAndSeconds() {
        assertEquals("00:00", formatClock(0))
        assertEquals("01:24", formatClock(84))
        assertEquals("04:12", formatClock(252))
        assertEquals("61:05", formatClock(3665))
    }
}
