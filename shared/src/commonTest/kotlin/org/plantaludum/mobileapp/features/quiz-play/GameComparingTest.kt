package org.plantaludum.mobileapp.features.`quiz-play`

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.plantaludum.mobileapp.features.`quiz-detail`.FakeQuizDetailRepository
import org.plantaludum.mobileapp.features.`quiz-detail`.domain.QuizDetailResult
import org.plantaludum.mobileapp.features.`quiz-play`.domain.GameLevel
import org.plantaludum.mobileapp.features.`quiz-play`.domain.GameSettings
import org.plantaludum.mobileapp.features.`quiz-play`.domain.GameStatus
import org.plantaludum.mobileapp.features.`quiz-play`.domain.Outcome
import org.plantaludum.mobileapp.features.`quiz-play`.presentation.game.GameAction
import org.plantaludum.mobileapp.features.`quiz-play`.presentation.game.GameEvent
import org.plantaludum.mobileapp.features.`quiz-play`.presentation.game.GameUiState
import org.plantaludum.mobileapp.features.`quiz-play`.presentation.game.GameViewModel
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull

/** How `GameViewModel` opens and leaves the comparison of a mistake, during a game and from the result. */
@OptIn(ExperimentalCoroutinesApi::class)
class GameComparingTest {

    private val dispatcher = StandardTestDispatcher()

    @BeforeTest
    fun setUp() = Dispatchers.setMain(dispatcher)

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private val quizzes = FakeQuizDetailRepository(QuizDetailResult.Loaded(quizDetailWithPhotos(3, 3, 3, 3, 3)))
    private val games = FakeQuizGameRepository()
    private val created = mutableListOf<GameViewModel>()

    /** Every game is put in the background at the end, for the reason given in `GameViewModelTest.gameTest`. */
    private fun gameTest(body: suspend TestScope.() -> Unit) = runTest(dispatcher) {
        try {
            body()
        } finally {
            created.forEach { it.onAction(GameAction.OnPause) }
        }
    }

    private fun TestScope.viewModel(
        settings: GameSettings = GameSettings.Level(GameLevel.INTERMEDIATE),
        resumedGameId: String? = null,
    ): GameViewModel {
        val viewModel = newGameViewModel(quizzes, games, settings, resumedGameId).also { created += it }
        viewModel.onAction(GameAction.OnResume)
        runCurrent()
        viewModel.showPhoto()
        return viewModel
    }

    private val GameViewModel.playing get() = state.value as GameUiState.Playing
    private val GameViewModel.finished get() = state.value as GameUiState.Finished
    private val GameViewModel.rightAnswer get() = playing.game.question!!.plant.taxonId
    private val GameViewModel.wrongAnswer get() = playing.game.question!!.answers.first { it.taxonId != rightAnswer }.taxonId

    private fun TestScope.act(viewModel: GameViewModel, vararg actions: GameAction) {
        actions.forEach(viewModel::perform)
        runCurrent()
        viewModel.showPhoto()
    }

    private fun TestScope.answerWrong(viewModel: GameViewModel): String {
        val wrong = viewModel.wrongAnswer
        act(viewModel, GameAction.OnAnswerTap(wrong), GameAction.OnAnswerTap(wrong))
        return wrong
    }

    private fun TestScope.wait(seconds: Int) {
        advanceTimeBy(seconds * 1_000L)
        runCurrent()
    }

    /** A finished game whose first three questions are a wrong answer, a skip and the end of the time. */
    private fun TestScope.resultWithThreeMistakes(): GameViewModel {
        val played = listOf(Played.WRONG, Played.SKIPPED, Played.TIME_UP) + List(5) { Played.RIGHT }
        games.stored.value += ("done" to savedGame("done", played = played, status = GameStatus.COMPLETED))
        return viewModel(resumedGameId = "done")
    }

    // During a game

    @Test
    fun compareShowsTheRightPlantAndThePlantChosen() = gameTest {
        val viewModel = viewModel()
        val right = viewModel.rightAnswer
        val wrong = answerWrong(viewModel)

        act(viewModel, GameAction.OnCompare)

        val comparison = assertNotNull(viewModel.playing.comparison)
        assertEquals(0, comparison.questionIndex)
        assertEquals(right, comparison.right.label.taxonId)
        assertEquals(viewModel.playing.game.question!!.photos.first(), comparison.right.photo)
        assertEquals(wrong, comparison.chosen?.label?.taxonId)
        assertIs<Outcome.Wrong>(comparison.outcome)
    }

    @Test
    fun bothNamesAreComparedAtTheExpertLevel() = gameTest {
        val viewModel = viewModel(GameSettings.Level(GameLevel.EXPERT))
        answerWrong(viewModel)

        act(viewModel, GameAction.OnCompare)

        val comparison = assertNotNull(viewModel.playing.comparison)
        assertNotNull(comparison.right.label.common)
        assertNotNull(comparison.right.label.scientific)
        assertNotNull(comparison.chosen?.label?.common)
        assertNotNull(comparison.chosen?.label?.scientific)
    }

    @Test
    fun theTimeDoesNotRunOnTheComparison() = gameTest {
        val viewModel = viewModel()
        wait(5)
        answerWrong(viewModel)
        act(viewModel, GameAction.OnCompare)

        wait(30)
        act(viewModel, GameAction.OnBack)

        assertEquals(5, viewModel.playing.elapsedSeconds)
        assertEquals(5, games["game"].let { it.previousQuestionsElapsed + it.questionElapsed }.inWholeSeconds)
    }

    @Test
    fun theGameIsAsItWasAfterTheSpeciesDetailCoveredItsComparison() = gameTest {
        val viewModel = viewModel()
        wait(40)
        answerWrong(viewModel)
        act(viewModel, GameAction.OnCompare)
        val before = viewModel.playing

        // The screen reports a pause when the species detail covers the game, and a resume on the way back.
        act(viewModel, GameAction.OnPause)
        wait(60)
        act(viewModel, GameAction.OnResume)
        wait(5)

        assertEquals(before, viewModel.playing)
        assertEquals(40, viewModel.playing.elapsedSeconds)

        act(viewModel, GameAction.OnContinue)

        assertEquals(1, viewModel.playing.game.index)
        assertEquals(40, viewModel.playing.elapsedSeconds)
        assertEquals(40, games["game"].let { it.previousQuestionsElapsed + it.questionElapsed }.inWholeSeconds)
    }

    @Test
    fun theTimeOfAQuestionWithATimeLimitDoesNotRunUnderTheSpeciesDetail() = gameTest {
        val viewModel = viewModel(GameSettings.Level(GameLevel.EXPERT))
        wait(3)
        answerWrong(viewModel)
        act(viewModel, GameAction.OnCompare)
        val before = viewModel.playing

        act(viewModel, GameAction.OnPause)
        wait(120)
        act(viewModel, GameAction.OnResume)
        wait(5)

        assertEquals(before, viewModel.playing)
        assertEquals(3, viewModel.playing.elapsedSeconds)
        assertIs<Outcome.Wrong>(viewModel.playing.game.outcome)
    }

    @Test
    fun theResultIsAsItWasAfterTheSpeciesDetailCoveredTheComparisonOfAMistake() = gameTest {
        val viewModel = resultWithThreeMistakes()
        act(viewModel, GameAction.OnMistakeClick(0))
        val before = viewModel.finished

        act(viewModel, GameAction.OnPause)
        wait(60)
        act(viewModel, GameAction.OnResume)

        assertEquals(before, viewModel.finished)
        act(viewModel, GameAction.OnBack)
        assertEquals(before.copy(comparison = null), viewModel.finished)
    }

    @Test
    fun continueOnTheComparisonLeadsToTheNextQuestion() = gameTest {
        val viewModel = viewModel()
        answerWrong(viewModel)
        act(viewModel, GameAction.OnCompare)

        act(viewModel, GameAction.OnContinue)

        assertEquals(1, viewModel.playing.game.index)
        assertNull(viewModel.playing.comparison)
        assertNull(viewModel.playing.game.outcome)
    }

    @Test
    fun continueOnTheComparisonOfTheLastQuestionLeadsToTheResult() = gameTest {
        val viewModel = viewModel()
        val last = viewModel.playing.game.questions.lastIndex
        repeat(last) { act(viewModel, GameAction.OnSkip, GameAction.OnContinue) }
        answerWrong(viewModel)
        act(viewModel, GameAction.OnCompare)
        assertEquals(last, viewModel.playing.comparison?.questionIndex)

        act(viewModel, GameAction.OnContinue)

        val finished = assertIs<GameUiState.Finished>(viewModel.state.value)
        assertNull(finished.comparison)
        assertEquals(GameStatus.COMPLETED, games["game"].status)
    }

    @Test
    fun theSystemBackReturnsToTheQuestionWithItsAnswerShown() = gameTest {
        val viewModel = viewModel()
        answerWrong(viewModel)
        act(viewModel, GameAction.OnCompare)

        act(viewModel, GameAction.OnBack)

        assertNull(viewModel.playing.comparison)
        assertEquals(0, viewModel.playing.game.index)
        assertIs<Outcome.Wrong>(viewModel.playing.game.outcome)
        assertFalse(viewModel.playing.isLeaveConfirmationOpen)

        // "Compare" is still offered, and opens the same comparison.
        act(viewModel, GameAction.OnCompare)
        assertNotNull(viewModel.playing.comparison)
    }

    @Test
    fun noComparisonAfterASkipARightAnswerOrBeforeAnAnswer() = gameTest {
        val viewModel = viewModel()
        act(viewModel, GameAction.OnCompare)
        assertNull(viewModel.playing.comparison)

        act(viewModel, GameAction.OnSkip, GameAction.OnCompare)
        assertNull(viewModel.playing.comparison)

        act(viewModel, GameAction.OnContinue)
        val right = viewModel.rightAnswer
        act(viewModel, GameAction.OnAnswerTap(right), GameAction.OnAnswerTap(right), GameAction.OnCompare)
        assertNull(viewModel.playing.comparison)
    }

    @Test
    fun noComparisonAfterTheEndOfTheTime() = gameTest {
        val viewModel = viewModel(GameSettings.Level(GameLevel.EXPERT))
        wait(60)
        assertEquals(Outcome.TimeUp, viewModel.playing.game.outcome)

        act(viewModel, GameAction.OnCompare)

        assertNull(viewModel.playing.comparison)
    }

    // From the result

    @Test
    fun aWrongAnswerOfTheResultOpensBothPlants() = gameTest {
        val viewModel = resultWithThreeMistakes()
        assertEquals(listOf(0, 1, 2), viewModel.finished.result.mistakes.map { it.questionIndex })

        act(viewModel, GameAction.OnMistakeClick(0))

        val comparison = assertNotNull(viewModel.finished.comparison)
        assertIs<Outcome.Wrong>(comparison.outcome)
        assertNotNull(comparison.chosen)
        assertEquals(viewModel.finished.result.mistakes[0].plant.taxonId, comparison.right.label.taxonId)
    }

    @Test
    fun aSkippedQuestionOfTheResultOpensTheRightPlantOnly() = gameTest {
        val viewModel = resultWithThreeMistakes()

        act(viewModel, GameAction.OnMistakeClick(1))

        val comparison = assertNotNull(viewModel.finished.comparison)
        assertEquals(Outcome.Skipped, comparison.outcome)
        assertNull(comparison.chosen)
        assertNotNull(comparison.right.photo)
    }

    @Test
    fun aQuestionOutOfTimeOfTheResultOpensTheRightPlantOnly() = gameTest {
        val viewModel = resultWithThreeMistakes()

        act(viewModel, GameAction.OnMistakeClick(2))

        val comparison = assertNotNull(viewModel.finished.comparison)
        assertEquals(Outcome.TimeUp, comparison.outcome)
        assertNull(comparison.chosen)
    }

    @Test
    fun aQuestionFoundOpensNothing() = gameTest {
        val viewModel = resultWithThreeMistakes()

        act(viewModel, GameAction.OnMistakeClick(3))

        assertNull(viewModel.finished.comparison)
    }

    @Test
    fun backAndTheSystemBackReturnToTheResult() = gameTest {
        val viewModel = resultWithThreeMistakes()
        val result = viewModel.finished

        act(viewModel, GameAction.OnMistakeClick(0), GameAction.OnCloseComparison)
        assertEquals(result, viewModel.finished)

        act(viewModel, GameAction.OnMistakeClick(1), GameAction.OnBack)
        assertEquals(result, viewModel.finished)

        // Without a comparison, the system back leaves the result.
        act(viewModel, GameAction.OnBack)
        assertEquals(GameEvent.Leave, viewModel.events.first())
    }

    @Test
    fun theResultComparesTheSamePhotosAsTheGame() = gameTest {
        val viewModel = viewModel()
        answerWrong(viewModel)
        act(viewModel, GameAction.OnCompare)
        val during = viewModel.playing.comparison
        act(viewModel, GameAction.OnContinue)
        while (viewModel.state.value is GameUiState.Playing) act(viewModel, GameAction.OnSkip, GameAction.OnContinue)

        act(viewModel, GameAction.OnMistakeClick(0))

        assertNotNull(during)
        assertEquals(during, viewModel.finished.comparison)
    }
}
