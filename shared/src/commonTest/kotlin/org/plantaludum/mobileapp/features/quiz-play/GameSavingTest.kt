package org.plantaludum.mobileapp.features.`quiz-play`

import androidx.lifecycle.SavedStateHandle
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
import kotlinx.coroutines.withTimeoutOrNull
import org.plantaludum.mobileapp.core.domain.DataError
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
import org.plantaludum.mobileapp.features.`quiz-play`.presentation.game.SAVED_GAME_ID
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/** How `GameViewModel` saves a game on the device, resumes it, and asks before abandoning another one. */
@OptIn(ExperimentalCoroutinesApi::class)
class GameSavingTest {

    private val dispatcher = StandardTestDispatcher()

    @BeforeTest
    fun setUp() = Dispatchers.setMain(dispatcher)

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private val intermediate = GameSettings.Level(GameLevel.INTERMEDIATE)
    private val expert = GameSettings.Level(GameLevel.EXPERT)
    private val quizzes = FakeQuizDetailRepository(QuizDetailResult.Loaded(quizDetailWithPhotos(3, 3, 3, 3, 3)))
    private val games = FakeQuizGameRepository()
    private val gameSync = RecordingGameSync(games)
    private val created = mutableListOf<GameViewModel>()
    private var nextGameId = 1

    /** Every game is put in the background at the end, for the reason given in `GameViewModelTest.gameTest`. */
    private fun gameTest(body: suspend TestScope.() -> Unit) = runTest(dispatcher) {
        try {
            body()
        } finally {
            created.forEach { it.onAction(GameAction.OnPause) }
        }
    }

    private fun TestScope.viewModel(
        settings: GameSettings = intermediate,
        resumedGameId: String? = null,
        savedState: SavedStateHandle = SavedStateHandle(),
        repository: FakeQuizDetailRepository = quizzes,
        showsPhotos: Boolean = true,
    ): GameViewModel {
        val viewModel = newGameViewModel(
            quizzes = repository,
            games = games,
            settings = settings,
            resumedGameId = resumedGameId,
            savedState = savedState,
            gameSync = gameSync,
            newGameId = { "game-${nextGameId++}" },
        ).also { created += it }
        viewModel.onAction(GameAction.OnResume)
        runCurrent()
        if (showsPhotos) viewModel.showPhoto()
        return viewModel
    }

    private val GameViewModel.playing get() = state.value as GameUiState.Playing
    private val GameViewModel.rightAnswer get() = playing.game.question!!.plant.taxonId
    private val GameViewModel.wrongAnswer get() = playing.game.question!!.answers.first { it.taxonId != rightAnswer }.taxonId
    private fun GameViewModel.validate(taxonId: String) {
        perform(GameAction.OnAnswerTap(taxonId))
        perform(GameAction.OnAnswerTap(taxonId))
    }

    private fun TestScope.wait(seconds: Int) {
        advanceTimeBy(seconds * 1_000L)
        runCurrent()
    }

    private fun TestScope.act(viewModel: GameViewModel, vararg actions: GameAction) {
        actions.forEach(viewModel::perform)
        runCurrent()
        viewModel.showPhoto()
    }

    private fun TestScope.playToTheResult(viewModel: GameViewModel) {
        while (viewModel.state.value is GameUiState.Playing) act(viewModel, GameAction.OnSkip, GameAction.OnContinue)
    }

    // Saving

    @Test
    fun aNewGameIsSavedWhenItStarts() = gameTest {
        val state = SavedStateHandle()
        val viewModel = viewModel(savedState = state)

        val saved = games["game-1"]
        assertEquals(listOf("start:game-1"), games.writes)
        assertEquals(GameStatus.IN_PROGRESS, saved.status)
        assertEquals(viewModel.playing.game, saved.state)
        assertEquals("q1", saved.quiz.id)
        assertEquals(5, saved.quiz.plants.size)
        assertEquals(intermediate, saved.settings)
        assertEquals("game-1", state[SAVED_GAME_ID])
    }

    @Test
    fun theGameIsSavedAfterEachAnswerAndEachContinue() = gameTest {
        val viewModel = viewModel()
        wait(5)

        viewModel.validate(viewModel.wrongAnswer)
        runCurrent()
        assertEquals(listOf("start:game-1", "save:game-1"), games.writes)
        assertEquals(0, games["game-1"].state.index)
        assertIs<Outcome.Wrong>(games["game-1"].state.outcomes.single())
        assertEquals(5.seconds, games["game-1"].questionElapsed)

        act(viewModel, GameAction.OnContinue)
        assertEquals(1, games["game-1"].state.index)
        assertEquals(5.seconds, games["game-1"].previousQuestionsElapsed)
        assertEquals(Duration.ZERO, games["game-1"].questionElapsed)

        act(viewModel, GameAction.OnSkip)
        assertEquals(listOf(Outcome.Skipped), games["game-1"].state.outcomes.drop(1))
        assertEquals(4, games.writes.size)
    }

    @Test
    fun theEndOfTheTimeIsSaved() = gameTest {
        viewModel(settings = expert)

        wait(21)

        assertEquals(listOf(Outcome.TimeUp), games["game-1"].state.outcomes)
        assertEquals(20.seconds, games["game-1"].questionElapsed)
    }

    @Test
    fun aSelectedAnswerIsNotSaved() = gameTest {
        val viewModel = viewModel()

        act(viewModel, GameAction.OnAnswerTap(viewModel.wrongAnswer))
        assertEquals(listOf("start:game-1"), games.writes)

        // The pause saves the times, and still leaves the selection out.
        act(viewModel, GameAction.OnPause)
        assertEquals(viewModel.wrongAnswer, viewModel.playing.game.selectedTaxonId)
        assertNull(games["game-1"].state.selectedTaxonId)
        assertTrue(games["game-1"].state.outcomes.isEmpty())
    }

    @Test
    fun goingToTheBackgroundSavesTheTimes() = gameTest {
        val viewModel = viewModel()
        act(viewModel, GameAction.OnSkip, GameAction.OnContinue)
        wait(8)

        act(viewModel, GameAction.OnPause)

        assertEquals("save:game-1", games.writes.last())
        assertEquals(8.seconds, games["game-1"].questionElapsed)
        assertEquals(1, games["game-1"].state.index)
    }

    @Test
    fun leavingSavesTheGameBeforeTheScreenCloses() = gameTest {
        val viewModel = viewModel()
        wait(12)
        act(viewModel, GameAction.OnLeaveClick)
        val writesBefore = games.writes.size

        act(viewModel, GameAction.OnConfirmLeave)

        assertEquals(GameEvent.Leave, viewModel.events.first())
        assertEquals(writesBefore + 1, games.writes.size)
        assertEquals(12.seconds, games["game-1"].questionElapsed)
        assertEquals(GameStatus.IN_PROGRESS, games["game-1"].status)
    }

    @Test
    fun theGameIsCompletedWhenTheResultAppears() = gameTest {
        val viewModel = viewModel()
        repeat(9) {
            wait(2)
            act(viewModel, GameAction.OnSkip, GameAction.OnContinue)
        }
        wait(2)
        viewModel.validate(viewModel.rightAnswer)
        runCurrent()
        assertEquals(GameStatus.IN_PROGRESS, games["game-1"].status)

        act(viewModel, GameAction.OnContinue)

        assertIs<GameUiState.Finished>(viewModel.state.value)
        val saved = games["game-1"]
        assertEquals("complete:game-1", games.writes.last())
        assertEquals(GameStatus.COMPLETED, saved.status)
        assertTrue(saved.state.isFinished)
        assertEquals(10, saved.state.outcomes.size)
        assertEquals(20.seconds, saved.previousQuestionsElapsed + saved.questionElapsed)
    }

    @Test
    fun leavingTheResultWritesNothingMore() = gameTest {
        val viewModel = viewModel()
        playToTheResult(viewModel)
        val writes = games.writes.toList()

        act(viewModel, GameAction.OnPause, GameAction.OnFinish)

        assertEquals(GameEvent.Leave, viewModel.events.first())
        assertEquals(writes, games.writes)
    }

    @Test
    fun aWriteThatFailsDoesNotStopTheGame() = gameTest {
        games.failWrites = true
        val viewModel = viewModel()
        assertIs<GameUiState.Playing>(viewModel.state.value)

        viewModel.validate(viewModel.rightAnswer)
        act(viewModel, GameAction.OnContinue)
        assertEquals(1, viewModel.playing.game.index)
        playToTheResult(viewModel)

        val finished = assertIs<GameUiState.Finished>(viewModel.state.value)
        assertEquals(1, finished.result.rightCount)
        assertTrue(games.stored.value.isEmpty())

        act(viewModel, GameAction.OnFinish)
        assertEquals(GameEvent.Leave, viewModel.events.first())
    }

    // Sending

    @Test
    fun theGamesAreSentOnceTheCompletedGameIsWritten() = gameTest {
        val viewModel = viewModel()
        act(viewModel, GameAction.OnSkip, GameAction.OnContinue)
        assertTrue(gameSync.writesBeforeEachRequest.isEmpty())

        playToTheResult(viewModel)

        assertEquals(GameStatus.COMPLETED, games["game-1"].status)
        assertEquals("complete:game-1", gameSync.writesBeforeEachRequest.single().last())

        // Leaving the result or reading it again sends nothing more.
        act(viewModel, GameAction.OnPause, GameAction.OnFinish)
        assertEquals(1, gameSync.writesBeforeEachRequest.size)
    }

    @Test
    fun anAbandonedGameIsNotSent() = gameTest {
        val viewModel = viewModel()
        act(viewModel, GameAction.OnSkip, GameAction.OnContinue)

        act(viewModel, GameAction.OnLeaveClick, GameAction.OnConfirmLeave)
        games.abandon("game-1")
        runCurrent()

        assertEquals(GameStatus.ABANDONED, games["game-1"].status)
        assertTrue(gameSync.writesBeforeEachRequest.isEmpty())
    }

    @Test
    fun aGameWithoutAnyQuestionThatCountsIsNotSent() = gameTest {
        val viewModel = viewModel(showsPhotos = false)
        // No photo is ever reported as visible, so "Skip" passes each question without counting it.
        while (viewModel.state.value is GameUiState.Playing) {
            viewModel.onAction(GameAction.OnSkip)
            runCurrent()
        }

        assertFalse(assertIs<GameUiState.Finished>(viewModel.state.value).result.hasQuestionThatCounts)
        assertEquals("complete:game-1", games.writes.last())
        assertEquals(GameStatus.ABANDONED, games["game-1"].status)
        assertTrue(gameSync.writesBeforeEachRequest.isEmpty())
    }

    @Test
    fun aCompletedGameThatCouldNotBeWrittenIsNotSent() = gameTest {
        val viewModel = viewModel()
        games.failWrites = true

        playToTheResult(viewModel)

        assertIs<GameUiState.Finished>(viewModel.state.value)
        assertTrue(gameSync.writesBeforeEachRequest.isEmpty())
    }

    @Test
    fun aFinishedGameShownAgainIsNotSentAgain() = gameTest {
        games.stored.value += ("g1" to finishedGame("g1", right = 6))

        viewModel(savedState = SavedStateHandle(mapOf(SAVED_GAME_ID to "g1")))

        assertTrue(gameSync.writesBeforeEachRequest.isEmpty())
    }

    // One game in progress

    @Test
    fun aNewGameAbandonsTheGameInProgressOnceItIsReady() = gameTest {
        games.start(savedGame("old", "q9"))

        viewModel()

        assertEquals(GameStatus.ABANDONED, games["old"].status)
        assertEquals(listOf("game-1"), games.inProgress.map { it.id })
    }

    @Test
    fun aNewGameThatCannotBePreparedKeepsTheGameInProgress() = gameTest {
        games.start(savedGame("old", "q9"))
        val offline = FakeQuizDetailRepository(QuizDetailResult.Error(DataError.Remote.NO_INTERNET), QuizDetailResult.NotFound)

        val viewModel = viewModel(repository = offline)
        assertEquals(GameUiState.Error(DataError.Remote.NO_INTERNET), viewModel.state.value)
        act(viewModel, GameAction.OnRetry)
        assertEquals(GameUiState.NotFound, viewModel.state.value)

        assertEquals(listOf("old"), games.inProgress.map { it.id })
        assertEquals(listOf("start:old"), games.writes)
    }

    @Test
    fun aQuizWithTooFewPlantsKeepsTheGameInProgress() = gameTest {
        games.start(savedGame("old", "q9"))

        val viewModel = viewModel(repository = FakeQuizDetailRepository(QuizDetailResult.Loaded(quizDetailWithPhotos(3, 3, 0, 0))))

        assertEquals(GameUiState.TooFewPlants("Quiz q1"), viewModel.state.value)
        assertEquals(listOf("old"), games.inProgress.map { it.id })
    }

    @Test
    fun replayStartsAtOnceWhenNoOtherGameIsInProgress() = gameTest {
        val viewModel = viewModel()
        playToTheResult(viewModel)

        act(viewModel, GameAction.OnReplay)

        assertEquals(0, viewModel.playing.game.index)
        assertEquals(GameStatus.COMPLETED, games["game-1"].status)
        assertEquals(listOf("game-2"), games.inProgress.map { it.id })
    }

    @Test
    fun replayAsksBeforeAbandoningAnotherGameAndRefusingChangesNothing() = gameTest {
        val viewModel = viewModel()
        playToTheResult(viewModel)
        // Another game is in progress, as when a guest game and an account game coexist.
        games.stored.value += ("other" to savedGame("other", "q9"))
        val writes = games.writes.toList()

        act(viewModel, GameAction.OnReplay)
        val asking = assertIs<GameUiState.Finished>(viewModel.state.value)
        assertTrue(asking.isAbandonConfirmationOpen)

        act(viewModel, GameAction.OnKeepGameInProgress)

        val finished = assertIs<GameUiState.Finished>(viewModel.state.value)
        assertFalse(finished.isAbandonConfirmationOpen)
        assertEquals(writes, games.writes)
        assertEquals(listOf("other"), games.inProgress.map { it.id })
    }

    @Test
    fun replayAbandonsTheOtherGameOnceThePlayerConfirms() = gameTest {
        val viewModel = viewModel()
        playToTheResult(viewModel)
        games.stored.value += ("other" to savedGame("other", "q9"))

        act(viewModel, GameAction.OnReplayAtExpert)
        act(viewModel, GameAction.OnConfirmAbandon)

        assertEquals(20, viewModel.playing.remainingSeconds)
        assertEquals(GameStatus.ABANDONED, games["other"].status)
        assertEquals(listOf("game-2"), games.inProgress.map { it.id })
        assertEquals(expert, games["game-2"].settings)
    }

    // Resuming

    @Test
    fun aGameResumesOnTheQuestionReachedWithNoAnswerSelectedAndItsTime() = gameTest {
        val saved = savedGame("g1", played = listOf(Played.RIGHT, Played.WRONG))
        games.stored.value += ("g1" to saved)

        val viewModel = viewModel(resumedGameId = "g1")

        val playing = viewModel.playing
        assertEquals(saved.state, playing.game)
        assertEquals(2, playing.game.index)
        assertNull(playing.game.selectedTaxonId)
        assertTrue(playing.game.isAnswering)
        assertEquals("Quiz q1", playing.quizName)
        assertEquals(84, playing.elapsedSeconds)
        assertEquals(0, quizzes.loads)
        assertTrue(games.writes.isEmpty())

        wait(6)
        assertEquals(90, viewModel.playing.elapsedSeconds)
    }

    @Test
    fun aGameLeftOnTheRightAnswerShowsItAgainAndContinueLeadsToTheNextQuestion() = gameTest {
        val saved = savedGame("g1", played = listOf(Played.RIGHT, Played.RIGHT, Played.WRONG), continued = false)
        games.stored.value += ("g1" to saved)

        val viewModel = viewModel(resumedGameId = "g1")

        assertEquals(2, viewModel.playing.game.index)
        assertIs<Outcome.Wrong>(viewModel.playing.game.outcome)
        wait(30)
        assertEquals(84, viewModel.playing.elapsedSeconds)

        act(viewModel, GameAction.OnContinue)

        assertEquals(3, viewModel.playing.game.index)
        assertTrue(viewModel.playing.game.isAnswering)
        assertEquals(3, games["g1"].state.index)
    }

    @Test
    fun aGameLeftOnTheAnswerOfTheLastQuestionEndsOnItsResult() = gameTest {
        val saved = savedGame("g1", played = List(8) { if (it < 3) Played.RIGHT else Played.SKIPPED }, continued = false)
        games.stored.value += ("g1" to saved)

        val viewModel = viewModel(resumedGameId = "g1")
        assertEquals(7, viewModel.playing.game.index)

        act(viewModel, GameAction.OnContinue)

        val finished = assertIs<GameUiState.Finished>(viewModel.state.value)
        assertEquals(3, finished.result.rightCount)
        assertEquals(8, finished.result.questionCount)
        assertEquals(84, finished.result.elapsed.inWholeSeconds)
        assertEquals(GameStatus.COMPLETED, games["g1"].status)
    }

    @Test
    fun theTimeLeftForTheQuestionResumesWhereItWas() = gameTest {
        games.stored.value += ("g1" to savedGame("g1", settings = expert, played = listOf(Played.RIGHT), question = 8.seconds))

        val viewModel = viewModel(resumedGameId = "g1")

        assertEquals(12, viewModel.playing.remainingSeconds)
        wait(11)
        assertEquals(1, viewModel.playing.remainingSeconds)
        wait(2)
        assertEquals(Outcome.TimeUp, viewModel.playing.game.outcome)
    }

    @Test
    fun theSettingsOfTheSavedGameReplaceThoseOfTheRoute() = gameTest {
        games.stored.value += ("g1" to savedGame("g1", settings = expert, question = Duration.ZERO))

        val viewModel = viewModel(settings = intermediate, resumedGameId = "g1")

        assertEquals(20, viewModel.playing.remainingSeconds)
    }

    @Test
    fun theSystemRestoresTheSameGameAndNotANewOne() = gameTest {
        val state = SavedStateHandle()
        val first = viewModel(savedState = state)
        act(first, GameAction.OnSkip, GameAction.OnContinue, GameAction.OnSkip)
        act(first, GameAction.OnPause)

        // The process died: a new view model gets the saved state of the same destination.
        val restored = viewModel(savedState = SavedStateHandle(mapOf(SAVED_GAME_ID to state.get<String>(SAVED_GAME_ID))))

        assertEquals(first.playing.game, restored.playing.game)
        assertEquals(1, restored.playing.game.index)
        assertEquals(Outcome.Skipped, restored.playing.game.outcome)
        assertEquals(1, quizzes.loads)
        assertEquals(listOf("game-1"), games.stored.value.keys.toList())
    }

    @Test
    fun aFinishedGameRestoredByTheSystemShowsItsResult() = gameTest {
        games.stored.value += ("g1" to finishedGame("g1", right = 6))

        val viewModel = viewModel(savedState = SavedStateHandle(mapOf(SAVED_GAME_ID to "g1")))

        val finished = assertIs<GameUiState.Finished>(viewModel.state.value)
        assertEquals(6, finished.result.rightCount)
        assertEquals(2, finished.result.mistakes.size)
        assertEquals(84, finished.result.elapsed.inWholeSeconds)
        assertEquals(0, quizzes.loads)
        assertTrue(games.writes.isEmpty())
    }

    @Test
    fun theSavedStateWinsOverTheGameOfTheRouteAfterAReplay() = gameTest {
        games.stored.value += ("g1" to savedGame("g1", played = List(8) { Played.SKIPPED }, continued = false))
        val state = SavedStateHandle()
        val viewModel = viewModel(resumedGameId = "g1", savedState = state)
        act(viewModel, GameAction.OnContinue)
        act(viewModel, GameAction.OnReplay)
        assertEquals("game-1", state[SAVED_GAME_ID])

        val restored = viewModel(resumedGameId = "g1", savedState = SavedStateHandle(mapOf(SAVED_GAME_ID to "game-1")))

        assertEquals(viewModel.playing.game, restored.playing.game)
    }

    @Test
    fun replayAfterAResumedGameNeedsNoRequest() = gameTest {
        games.stored.value += ("g1" to savedGame("g1", played = List(8) { Played.SKIPPED }, continued = false))
        val viewModel = viewModel(resumedGameId = "g1")
        act(viewModel, GameAction.OnContinue)
        assertIs<GameUiState.Finished>(viewModel.state.value)

        act(viewModel, GameAction.OnReplay)

        val playing = viewModel.playing
        assertEquals(0, playing.game.index)
        assertEquals(0, playing.elapsedSeconds)
        assertEquals(8, playing.game.questions.size)
        // The saved game holds every plant of the quiz, also the one without a photo.
        assertEquals(5, games["game-1"].quiz.plants.size)
        assertEquals(0, quizzes.loads)
    }

    @Test
    fun aSavedGameThatIsAbandonedOrMissingGivesANewGame() = gameTest {
        games.stored.value += ("gone" to savedGame("gone", status = GameStatus.ABANDONED))

        val abandoned = viewModel(resumedGameId = "gone")
        val missing = viewModel(resumedGameId = "unknown")

        assertEquals(0, abandoned.playing.game.index)
        assertEquals(10, abandoned.playing.game.questions.size)
        assertEquals(10, missing.playing.game.questions.size)
        assertEquals(2, quizzes.loads)
    }

    private suspend fun GameViewModel.noEvent() = withTimeoutOrNull(1) { events.first() } == null
}
