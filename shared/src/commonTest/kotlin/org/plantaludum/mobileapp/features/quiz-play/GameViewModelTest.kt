package org.plantaludum.mobileapp.features.`quiz-play`

import org.plantaludum.mobileapp.features.`quiz-play`.data.GameSyncTriggers
import org.plantaludum.mobileapp.features.favorites.FakeProfileSource
import org.plantaludum.mobileapp.core.network.FakeConnectionRestored
import org.plantaludum.mobileapp.core.analytics.AnalyticsCall
import org.plantaludum.mobileapp.core.analytics.AnalyticsEvent
import org.plantaludum.mobileapp.core.analytics.RecordingAnalytics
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
import org.plantaludum.mobileapp.features.favorites.quiz
import org.plantaludum.mobileapp.features.`quiz-detail`.FakeQuizDetailRepository
import org.plantaludum.mobileapp.features.`quiz-detail`.domain.QuizDetailResult
import org.plantaludum.mobileapp.features.`quiz-play`.domain.GameLevel
import org.plantaludum.mobileapp.features.`quiz-play`.domain.GameRules
import org.plantaludum.mobileapp.features.`quiz-play`.domain.GameSettings
import org.plantaludum.mobileapp.features.`quiz-play`.domain.NameDisplay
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
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class GameViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    @BeforeTest
    fun setUp() = Dispatchers.setMain(dispatcher)

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private val intermediate = GameSettings.Level(GameLevel.INTERMEDIATE)
    private val expert = GameSettings.Level(GameLevel.EXPERT)
    private val loaded = QuizDetailResult.Loaded(quizDetailWithPhotos(3, 3, 3, 3, 3))

    private val created = mutableListOf<GameViewModel>()
    private val games = FakeQuizGameRepository()
    private var nextGameId = 1
    private val analytics = RecordingAnalytics().apply { setEnabled(true) }

    /**
     * runTest runs the pending tasks of the scheduler before it returns, so a game whose time still
     * runs would keep it busy forever. Every game is put in the background once the test is over.
     */
    private fun gameTest(body: suspend TestScope.() -> Unit) = runTest(dispatcher) {
        try {
            body()
        } finally {
            created.forEach { it.onAction(GameAction.OnPause) }
        }
    }

    /** The virtual time of the test also drives the clock of the game. */
    private fun TestScope.viewModel(
        repository: FakeQuizDetailRepository = FakeQuizDetailRepository(loaded),
        settings: GameSettings = intermediate,
        inForeground: Boolean = true,
        resumedGameId: String? = null,
        savedState: SavedStateHandle = SavedStateHandle(),
    ): GameViewModel {
        val viewModel = newViewModel(repository, settings, resumedGameId, savedState)
        if (inForeground) viewModel.onAction(GameAction.OnResume)
        runCurrent()
        viewModel.showPhoto()
        return viewModel
    }

    /** The games get the ids `game-1`, `game-2`, ... in the order they start, and are written in the scope of the test. */
    private fun TestScope.newViewModel(
        repository: FakeQuizDetailRepository = FakeQuizDetailRepository(loaded),
        settings: GameSettings = intermediate,
        resumedGameId: String? = null,
        savedState: SavedStateHandle = SavedStateHandle(),
    ) = newGameViewModel(
        quizzes = repository,
        games = games,
        settings = settings,
        resumedGameId = resumedGameId,
        savedState = savedState,
        newGameId = { "game-${nextGameId++}" },
        analytics = analytics,
    ).also { created += it }

    private val GameViewModel.playing get() = state.value as GameUiState.Playing
    private val GameViewModel.rightAnswer get() = playing.game.question!!.plant.taxonId
    private val GameViewModel.wrongAnswer get() = playing.game.question!!.answers.first { it.taxonId != rightAnswer }.taxonId

    private fun GameViewModel.tap(taxonId: String) = perform(GameAction.OnAnswerTap(taxonId))
    private fun GameViewModel.validate(taxonId: String) {
        tap(taxonId)
        tap(taxonId)
    }

    private fun TestScope.wait(seconds: Int) {
        advanceTimeBy(seconds * 1_000L)
        runCurrent()
    }

    private suspend fun GameViewModel.noEvent() = withTimeoutOrNull(1) { events.first() } == null

    @Test
    fun theGameWaitsWhileTheQuizIsLoadedThenShowsTheFirstQuestion() = gameTest {
        val viewModel = newViewModel()
        assertEquals(GameUiState.Preparing(intermediate), viewModel.state.value)

        runCurrent()

        val playing = viewModel.playing
        assertEquals("Quiz q1", playing.quizName)
        assertEquals(0, playing.game.index)
        assertEquals(10, playing.game.questions.size)
        assertNull(playing.game.selectedTaxonId)
        assertEquals(0, playing.elapsedSeconds)
        assertNull(playing.remainingSeconds)
    }

    @Test
    fun aFailureShowsAnErrorAndRetryLoadsAgain() = gameTest {
        val repository = FakeQuizDetailRepository(QuizDetailResult.Error(DataError.Remote.NO_INTERNET), loaded)
        val viewModel = viewModel(repository)
        assertEquals(GameUiState.Error(DataError.Remote.NO_INTERNET), viewModel.state.value)

        viewModel.perform(GameAction.OnRetry)
        runCurrent()

        assertIs<GameUiState.Playing>(viewModel.state.value)
        assertEquals(2, repository.loads)
    }

    @Test
    fun aQuizThatIsNoLongerReadableIsNotFoundAndIsNotRetried() = gameTest {
        val repository = FakeQuizDetailRepository(QuizDetailResult.NotFound)
        val viewModel = viewModel(repository)
        assertEquals(GameUiState.NotFound, viewModel.state.value)

        viewModel.perform(GameAction.OnRetry)
        runCurrent()

        assertEquals(1, repository.loads)
    }

    @Test
    fun theOfflineSnapshotOfAFavoriteIsAConnectionError() = gameTest {
        val viewModel = viewModel(FakeQuizDetailRepository(QuizDetailResult.OfflineSnapshot(quiz("q1"))))
        assertEquals(GameUiState.Error(DataError.Remote.NO_INTERNET), viewModel.state.value)
    }

    @Test
    fun aQuizWithFewerThanFourPlayablePlantsCannotBePlayed() = gameTest {
        val viewModel = viewModel(FakeQuizDetailRepository(QuizDetailResult.Loaded(quizDetailWithPhotos(3, 3, 3, 0, 0))))
        assertEquals(GameUiState.TooFewPlants("Quiz q1"), viewModel.state.value)
    }

    @Test
    fun aSpeciesWhoseImagesAreStillFetchedCountsAsHavingNoPhoto() = gameTest {
        val detail = quizDetailWithPhotos(3, 3, 3, 3, 3, pending = setOf(4, 5))
        val viewModel = viewModel(FakeQuizDetailRepository(QuizDetailResult.Loaded(detail)))
        assertEquals(GameUiState.TooFewPlants("Quiz q1"), viewModel.state.value)
    }

    @Test
    fun theGamePlaysNoMorePlantsThanTheQuizHasWhenItChangedSinceTheSettings() = gameTest {
        val custom = GameSettings.Custom(GameRules(plantCount = 9, photosPerQuestion = 2, names = NameDisplay.BOTH, timeLimited = false))
        val viewModel = viewModel(settings = custom)
        assertEquals(5, viewModel.playing.game.questions.map { it.plant.taxonId }.toSet().size)
    }

    @Test
    fun theCrossLeavesAtOnceWhenThereIsNoGame() = gameTest {
        val viewModel = viewModel(FakeQuizDetailRepository(QuizDetailResult.Error(DataError.Remote.SERVER)))

        viewModel.perform(GameAction.OnLeaveClick)
        runCurrent()

        assertEquals(GameEvent.Leave, viewModel.events.first())
    }

    @Test
    fun aTapSelectsAndASecondTapValidates() = gameTest {
        val viewModel = viewModel()
        val right = viewModel.rightAnswer

        viewModel.tap(right)
        assertEquals(right, viewModel.playing.game.selectedTaxonId)
        assertTrue(viewModel.playing.game.isAnswering)

        viewModel.tap(right)
        assertEquals(Outcome.Right, viewModel.playing.game.outcome)
    }

    @Test
    fun continueShowsTheNextQuestionAndTheResultAfterTheLastOne() = gameTest {
        val viewModel = viewModel()
        repeat(9) {
            viewModel.perform(GameAction.OnSkip)
            viewModel.perform(GameAction.OnContinue)
        }
        assertEquals(9, viewModel.playing.game.index)

        viewModel.validate(viewModel.rightAnswer)
        assertIs<GameUiState.Playing>(viewModel.state.value)
        viewModel.perform(GameAction.OnContinue)

        val finished = assertIs<GameUiState.Finished>(viewModel.state.value)
        assertEquals("Quiz q1", finished.quizName)
        assertEquals(1, finished.result.rightCount)
        assertEquals(10, finished.result.questionCount)
        assertEquals(intermediate, finished.result.settings)
    }

    @Test
    fun theElapsedTimeRunsWhileAQuestionWaitsForAnAnswer() = gameTest {
        val viewModel = viewModel()
        wait(84)
        assertEquals(84, viewModel.playing.elapsedSeconds)
    }

    @Test
    fun theTimeDoesNotRunBeforeTheScreenIsInTheForeground() = gameTest {
        val viewModel = viewModel(inForeground = false)
        wait(30)
        assertEquals(0, viewModel.playing.elapsedSeconds)

        viewModel.perform(GameAction.OnResume)
        wait(5)

        assertEquals(5, viewModel.playing.elapsedSeconds)
    }

    @Test
    fun theTimeStopsWhileTheRightAnswerIsShown() = gameTest {
        val viewModel = viewModel()
        wait(10)
        viewModel.validate(viewModel.wrongAnswer)

        wait(30)
        assertEquals(10, viewModel.playing.elapsedSeconds)

        viewModel.perform(GameAction.OnContinue)
        wait(4)
        assertEquals(14, viewModel.playing.elapsedSeconds)
    }

    @Test
    fun theTimeStopsInTheBackgroundAndContinuesFromTheSameValue() = gameTest {
        val viewModel = viewModel(settings = expert)
        wait(8)
        assertEquals(12, viewModel.playing.remainingSeconds)

        viewModel.perform(GameAction.OnPause)
        wait(60)
        assertEquals(12, viewModel.playing.remainingSeconds)
        assertTrue(viewModel.playing.game.isAnswering)

        viewModel.perform(GameAction.OnResume)
        runCurrent()
        assertEquals(12, viewModel.playing.remainingSeconds)
        wait(2)
        assertEquals(10, viewModel.playing.remainingSeconds)
    }

    @Test
    fun theTimeStopsBehindTheConfirmationToLeave() = gameTest {
        val viewModel = viewModel(settings = expert)
        wait(5)

        viewModel.perform(GameAction.OnLeaveClick)
        assertTrue(viewModel.playing.isLeaveConfirmationOpen)
        wait(60)

        assertEquals(15, viewModel.playing.remainingSeconds)
        assertTrue(viewModel.playing.game.isAnswering)
        assertTrue(viewModel.noEvent())
    }

    @Test
    fun keepPlayingReturnsToTheSameQuestionWithTheSameAnswerSelected() = gameTest {
        val viewModel = viewModel()
        val selected = viewModel.wrongAnswer
        viewModel.tap(selected)
        wait(3)
        viewModel.perform(GameAction.OnLeaveClick)
        wait(20)

        viewModel.perform(GameAction.OnKeepPlaying)
        runCurrent()

        assertFalse(viewModel.playing.isLeaveConfirmationOpen)
        assertEquals(0, viewModel.playing.game.index)
        assertEquals(selected, viewModel.playing.game.selectedTaxonId)
        assertEquals(3, viewModel.playing.elapsedSeconds)
        wait(2)
        assertEquals(5, viewModel.playing.elapsedSeconds)
    }

    @Test
    fun theAnswersDoNotReactBehindTheConfirmation() = gameTest {
        val viewModel = viewModel()
        viewModel.perform(GameAction.OnLeaveClick)

        viewModel.tap(viewModel.rightAnswer)
        viewModel.perform(GameAction.OnSkip)

        assertNull(viewModel.playing.game.selectedTaxonId)
        assertTrue(viewModel.playing.game.isAnswering)
    }

    @Test
    fun leaveSendsBackToTheDetailAndStopsTheTime() = gameTest {
        val viewModel = viewModel(settings = expert)
        viewModel.perform(GameAction.OnLeaveClick)

        viewModel.perform(GameAction.OnConfirmLeave)
        runCurrent()

        assertEquals(GameEvent.Leave, viewModel.events.first())
        wait(60)
        assertTrue(viewModel.playing.game.isAnswering)
    }

    @Test
    fun theCrossAlsoAsksForAConfirmationWhileTheRightAnswerIsShown() = gameTest {
        val viewModel = viewModel()
        viewModel.perform(GameAction.OnSkip)

        viewModel.perform(GameAction.OnLeaveClick)

        assertTrue(viewModel.playing.isLeaveConfirmationOpen)
        assertTrue(viewModel.noEvent())
    }

    @Test
    fun withALimitTheTimeLeftStartsAtTwentySecondsForEachQuestion() = gameTest {
        val viewModel = viewModel(settings = expert)
        assertEquals(20, viewModel.playing.remainingSeconds)
        wait(7)
        assertEquals(13, viewModel.playing.remainingSeconds)

        viewModel.perform(GameAction.OnSkip)
        viewModel.perform(GameAction.OnContinue)
        runCurrent()

        assertEquals(20, viewModel.playing.remainingSeconds)
        assertEquals(1, viewModel.playing.game.index)
        wait(1)
        assertEquals(19, viewModel.playing.remainingSeconds)
    }

    @Test
    fun atZeroTheQuestionCountsAsOutOfTimeEvenWithAnAnswerSelected() = gameTest {
        val viewModel = viewModel(settings = expert)
        viewModel.tap(viewModel.rightAnswer)
        wait(19)
        assertTrue(viewModel.playing.game.isAnswering)
        assertEquals(1, viewModel.playing.remainingSeconds)

        wait(2)

        assertEquals(Outcome.TimeUp, viewModel.playing.game.outcome)
        assertEquals(0, viewModel.playing.remainingSeconds)
        assertEquals(0, viewModel.playing.game.index)

        wait(60)
        assertEquals(0, viewModel.playing.game.index)
    }

    @Test
    fun aQuestionOutOfTimeCountsTwentySecondsInTheResult() = gameTest {
        val detail = QuizDetailResult.Loaded(quizDetailWithPhotos(1, 1, 1, 1))
        val viewModel = viewModel(FakeQuizDetailRepository(detail), settings = expert)
        repeat(4) {
            wait(25)
            viewModel.perform(GameAction.OnContinue)
            runCurrent()
        }

        val finished = assertIs<GameUiState.Finished>(viewModel.state.value)
        assertEquals(80, finished.result.elapsed.inWholeSeconds)
        assertEquals(0, finished.result.rightCount)
        assertTrue(finished.result.mistakes.all { it.outcome == Outcome.TimeUp })
    }

    @Test
    fun theTimeOfTheResultLeavesOutTheReadingOfTheAnswers() = gameTest {
        val detail = QuizDetailResult.Loaded(quizDetailWithPhotos(1, 1, 1, 1))
        val viewModel = viewModel(FakeQuizDetailRepository(detail))
        repeat(4) {
            wait(10)
            viewModel.validate(viewModel.rightAnswer)
            wait(30)
            viewModel.perform(GameAction.OnContinue)
            runCurrent()
        }

        val finished = assertIs<GameUiState.Finished>(viewModel.state.value)
        assertEquals(40, finished.result.elapsed.inWholeSeconds)
        assertTrue(finished.result.isFlawless)
    }

    private fun TestScope.finishedGame(
        settings: GameSettings = intermediate,
        repository: FakeQuizDetailRepository = FakeQuizDetailRepository(QuizDetailResult.Loaded(quizDetailWithPhotos(2, 2, 2, 2, 2))),
        flawless: Boolean = false,
    ): GameViewModel {
        val viewModel = viewModel(repository, settings)
        while (viewModel.state.value is GameUiState.Playing) {
            wait(3)
            if (flawless) viewModel.validate(viewModel.rightAnswer) else viewModel.perform(GameAction.OnSkip)
            viewModel.perform(GameAction.OnContinue)
            runCurrent()
        }
        return viewModel
    }

    @Test
    fun replayStartsANewGameWithTheSameSettingsAndWithoutARequest() = gameTest {
        val repository = FakeQuizDetailRepository(QuizDetailResult.Loaded(quizDetailWithPhotos(2, 2, 2, 2, 2)))
        val viewModel = finishedGame(repository = repository)
        val firstOrders = mutableListOf<List<String>>()

        repeat(3) {
            viewModel.perform(GameAction.OnReplay)
            runCurrent()
            val playing = viewModel.playing
            assertEquals(0, playing.game.index)
            assertEquals(0, playing.elapsedSeconds)
            assertTrue(playing.game.outcomes.isEmpty())
            assertEquals(10, playing.game.questions.size)
            firstOrders += playing.game.questions.map { it.plant.taxonId }
            while (viewModel.state.value is GameUiState.Playing) {
                viewModel.perform(GameAction.OnSkip)
                viewModel.perform(GameAction.OnContinue)
            }
        }

        assertEquals(1, repository.loads)
        assertNotEquals(1, firstOrders.toSet().size)
        assertEquals(intermediate, (viewModel.state.value as GameUiState.Finished).result.settings)
    }

    @Test
    fun replayDoesNothingDuringAGame() = gameTest {
        val viewModel = viewModel()
        viewModel.perform(GameAction.OnSkip)

        viewModel.perform(GameAction.OnReplay)
        viewModel.perform(GameAction.OnReplayAtExpert)

        assertEquals(Outcome.Skipped, viewModel.playing.game.outcome)
    }

    @Test
    fun aFlawlessGameAtIntermediateReplaysAtExpertOnTheSameQuiz() = gameTest {
        val repository = FakeQuizDetailRepository(QuizDetailResult.Loaded(quizDetailWithPhotos(2, 2, 2, 2, 2)))
        val viewModel = finishedGame(repository = repository, flawless = true)
        assertTrue((viewModel.state.value as GameUiState.Finished).result.offersExpert)

        viewModel.perform(GameAction.OnReplayAtExpert)
        runCurrent()

        val playing = viewModel.playing
        assertEquals(20, playing.remainingSeconds)
        assertTrue(playing.game.questions.all { it.photos.size == 1 })
        assertTrue(playing.game.questions.all { question -> question.answers.all { it.label.common == null } })
        assertEquals(5, playing.game.questions.map { it.plant.taxonId }.toSet().size)
        assertEquals(1, repository.loads)
    }

    @Test
    fun aFlawlessGameAtExpertOffersOnlyToReplayWithTheSameSettings() = gameTest {
        val viewModel = finishedGame(settings = expert, flawless = true)
        val result = (viewModel.state.value as GameUiState.Finished).result
        assertTrue(result.isFlawless)
        assertFalse(result.offersExpert)

        viewModel.perform(GameAction.OnReplay)
        runCurrent()

        assertEquals(20, viewModel.playing.remainingSeconds)
    }

    @Test
    fun aFlawlessGameWithCustomSettingsOffersExpert() = gameTest {
        val custom = GameSettings.Custom(GameRules(plantCount = 4, photosPerQuestion = 1, names = NameDisplay.COMMON, timeLimited = false))
        val viewModel = finishedGame(settings = custom, flawless = true)

        val result = (viewModel.state.value as GameUiState.Finished).result

        assertEquals(custom, result.settings)
        assertTrue(result.offersExpert)
    }

    @Test
    fun theSettingsOfAnExpertReplayAreKeptForTheNextReplay() = gameTest {
        val viewModel = finishedGame(flawless = true)
        viewModel.perform(GameAction.OnReplayAtExpert)
        runCurrent()
        while (viewModel.state.value is GameUiState.Playing) {
            viewModel.perform(GameAction.OnSkip)
            viewModel.perform(GameAction.OnContinue)
        }
        assertEquals(expert, (viewModel.state.value as GameUiState.Finished).result.settings)

        viewModel.perform(GameAction.OnReplay)
        runCurrent()

        assertEquals(20, viewModel.playing.remainingSeconds)
    }

    @Test
    fun finishAndTheCrossLeaveTheResultWithoutAConfirmation() = gameTest {
        for (action in listOf(GameAction.OnFinish, GameAction.OnLeaveClick)) {
            val viewModel = finishedGame()

            viewModel.perform(action)
            runCurrent()

            assertEquals(GameEvent.Leave, viewModel.events.first())
            assertIs<GameUiState.Finished>(viewModel.state.value)
        }
    }

    @Test
    fun theTimeOfTheResultDoesNotChangeOnceTheGameIsOver() = gameTest {
        val viewModel = finishedGame()
        val elapsed = (viewModel.state.value as GameUiState.Finished).result.elapsed

        wait(120)

        assertEquals(30, elapsed.inWholeSeconds)
        assertEquals(elapsed, (viewModel.state.value as GameUiState.Finished).result.elapsed)
    }

    @Test
    fun aGamePlayedToItsEndReportsItsStartThenItsResult() = gameTest {
        val viewModel = viewModel()
        assertEquals(listOf<AnalyticsEvent>(AnalyticsEvent.GameStarted("q1", questionCount = 10)), analytics.events)

        repeat(7) {
            viewModel.validate(viewModel.rightAnswer)
            viewModel.perform(GameAction.OnContinue)
        }
        repeat(3) {
            viewModel.perform(GameAction.OnSkip)
            viewModel.perform(GameAction.OnContinue)
        }

        assertIs<GameUiState.Finished>(viewModel.state.value)
        assertEquals(
            listOf(
                AnalyticsEvent.GameStarted("q1", questionCount = 10),
                AnalyticsEvent.GameFinished("q1", questionCount = 10, correctCount = 7),
            ),
            analytics.events,
        )
    }

    @Test
    fun aGameLeftBeforeItsEndReportsItsStartOnly() = gameTest {
        val viewModel = viewModel()
        repeat(2) {
            viewModel.perform(GameAction.OnSkip)
            viewModel.perform(GameAction.OnContinue)
        }

        viewModel.perform(GameAction.OnLeaveClick)
        viewModel.perform(GameAction.OnConfirmLeave)
        runCurrent()

        assertEquals(listOf<AnalyticsEvent>(AnalyticsEvent.GameStarted("q1", questionCount = 10)), analytics.events)
    }

    @Test
    fun aGameThatCannotBePreparedReportsNothing() = gameTest {
        viewModel(FakeQuizDetailRepository(QuizDetailResult.Loaded(quizDetailWithPhotos(3, 3, 3))))

        assertTrue(analytics.events.isEmpty())
    }

    @Test
    fun aReplayReportsANewStart() = gameTest {
        val viewModel = finishedGame()
        val before = analytics.events.size

        viewModel.perform(GameAction.OnReplay)
        runCurrent()
        viewModel.showPhoto()

        assertIs<GameUiState.Playing>(viewModel.state.value)
        assertIs<AnalyticsEvent.GameStarted>(analytics.events[before])
        assertEquals(before + 1, analytics.events.size)
    }

    @Test
    fun aRestoredConnectionAsksForASyncAndLeavesTheGameInProgressAsItIs() = gameTest {
        val connection = FakeConnectionRestored()
        val gameSync = RecordingGameSync()
        GameSyncTriggers(FakeProfileSource(), connection, gameSync, backgroundScope)
        val viewModel = viewModel()
        viewModel.tap(viewModel.rightAnswer)
        runCurrent()
        val before = viewModel.state.value
        val requests = gameSync.writesBeforeEachRequest.size

        connection.restore()
        runCurrent()

        assertEquals(requests + 1, gameSync.writesBeforeEachRequest.size)
        assertEquals(before, viewModel.state.value)
    }
}
