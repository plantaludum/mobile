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
import org.plantaludum.mobileapp.features.`quiz-play`.domain.PlantPhoto
import org.plantaludum.mobileapp.features.`quiz-play`.presentation.game.GameAction
import org.plantaludum.mobileapp.features.`quiz-play`.presentation.game.GameEvent
import org.plantaludum.mobileapp.features.`quiz-play`.presentation.game.GameUiState
import org.plantaludum.mobileapp.features.`quiz-play`.presentation.game.GameViewModel
import org.plantaludum.mobileapp.features.`quiz-play`.presentation.game.PhotoStatus
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds

/**
 * How `GameViewModel` loads the photos of a game, waits for the screen to show one before a
 * question opens, and remembers the photos seen. Unlike the other tests of the view model, these
 * report a visible photo themselves.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class GamePhotosTest {

    private val dispatcher = StandardTestDispatcher()

    @BeforeTest
    fun setUp() = Dispatchers.setMain(dispatcher)

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private val intermediate = GameSettings.Level(GameLevel.INTERMEDIATE)
    private val expert = GameSettings.Level(GameLevel.EXPERT)

    /** Five plants with four photos each: at Intermediate, every question has two photos. */
    private val quizzes = FakeQuizDetailRepository(QuizDetailResult.Loaded(quizDetailWithPhotos(4, 4, 4, 4, 4)))
    private val games = FakeQuizGameRepository()
    private val photos = FakeGamePhotoRepository()
    private val seen = FakeSeenPhotoRepository()
    private val loader = FakePhotoLoader()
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

    private fun TestScope.start(settings: GameSettings = intermediate, resumedGameId: String? = null): GameViewModel {
        val viewModel = newGameViewModel(
            quizzes = quizzes,
            games = games,
            settings = settings,
            resumedGameId = resumedGameId,
            photos = photos,
            seenPhotos = seen,
            photoLoader = loader,
            newGameId = { "game-${nextGameId++}" },
        ).also { created += it }
        viewModel.onAction(GameAction.OnResume)
        runCurrent()
        return viewModel
    }

    private val GameViewModel.playing get() = state.value as GameUiState.Playing
    private val GameViewModel.questionPhotos: List<PlantPhoto> get() = playing.game.question!!.photos
    private val GameViewModel.rightAnswer get() = playing.game.question!!.plant.taxonId
    private val GameViewModel.wrongAnswer get() = playing.game.question!!.answers.first { it.taxonId != rightAnswer }.taxonId

    private fun TestScope.act(viewModel: GameViewModel, vararg actions: GameAction) {
        actions.forEach(viewModel::onAction)
        runCurrent()
    }

    private fun TestScope.see(viewModel: GameViewModel, photo: PlantPhoto = viewModel.questionPhotos.first()) =
        act(viewModel, GameAction.OnPhotoVisible(photo))

    private fun TestScope.validate(viewModel: GameViewModel, taxonId: String) =
        act(viewModel, GameAction.OnAnswerTap(taxonId), GameAction.OnAnswerTap(taxonId))

    private fun TestScope.wait(seconds: Int) {
        advanceTimeBy(seconds * 1_000L)
        runCurrent()
    }

    /** Ends the loads one by one, the oldest first, until the first question is shown; returns the photos loaded. */
    private fun TestScope.loadUntilTheGameShows(viewModel: GameViewModel, loaded: (Int) -> Boolean = { true }): List<Long> {
        val finished = mutableListOf<Long>()
        while (viewModel.state.value is GameUiState.Preparing) {
            val next = loader.started[finished.size]
            loader.finish(next, loaded(finished.size))
            finished += next
            runCurrent()
        }
        return finished
    }

    // Loading

    @Test
    fun theFirstQuestionAppearsOnceEachOfItsPhotosIsLoadedOrHasFailed() = gameTest {
        loader.isHeld = true
        val viewModel = start()
        assertEquals(GameUiState.Preparing(intermediate, "Quiz q1", plantCount = 5), viewModel.state.value)
        assertTrue(games.writes.isEmpty())

        val finished = loadUntilTheGameShows(viewModel) { it > 0 }

        val first = viewModel.questionPhotos.map { it.id }
        assertEquals(first, finished)
        assertEquals(mapOf(first[0] to PhotoStatus.FAILED, first[1] to PhotoStatus.READY), viewModel.playing.photos)
        assertEquals(listOf("start:game-1"), games.writes)
    }

    @Test
    fun thePhotosOfTheComingQuestionsLoadInTheOrderOfTheGameThreeAtATime() = gameTest {
        loader.isHeld = true
        val viewModel = start()
        assertEquals(3, loader.started.size)
        loadUntilTheGameShows(viewModel)

        while (loader.inFlight.isNotEmpty()) {
            assertTrue(loader.inFlight.size <= 3)
            loader.finish(loader.started.first { it in loader.inFlight })
            runCurrent()
        }

        val inGameOrder = viewModel.playing.game.questions.flatMap { it.photos }.map { it.id }
        assertEquals(20, inGameOrder.size)
        assertEquals(inGameOrder, loader.started)
    }

    @Test
    fun aQuestionReachedBeforeItsPhotosShowsThemLoadingThenReady() = gameTest {
        loader.isHeld = true
        val viewModel = start()
        loadUntilTheGameShows(viewModel)
        // Three loads are in flight: the two photos of the second question and the first one of the third.
        act(viewModel, GameAction.OnSkip)

        val second = viewModel.questionPhotos.map { it.id }
        assertEquals(second.associateWith { PhotoStatus.LOADING }, viewModel.playing.photos)

        loader.finish(second[0])
        runCurrent()

        assertEquals(mapOf(second[0] to PhotoStatus.READY, second[1] to PhotoStatus.LOADING), viewModel.playing.photos)
    }

    @Test
    fun retryLoadsThePhotoAtOnceBeforeThoseThatWait() = gameTest {
        loader.isHeld = true
        val viewModel = start()
        loadUntilTheGameShows(viewModel) { false }
        val failed = viewModel.questionPhotos.first()
        assertTrue(viewModel.playing.photos.values.all { it == PhotoStatus.FAILED })
        assertEquals(3, loader.inFlight.size)
        val startedBefore = loader.started.toList()

        act(viewModel, GameAction.OnPhotoRetry(failed))

        assertEquals(startedBefore + failed.id, loader.started)
        assertEquals(PhotoStatus.LOADING, viewModel.playing.photos[failed.id])

        loader.finish(failed.id)
        runCurrent()

        assertEquals(PhotoStatus.READY, viewModel.playing.photos[failed.id])
        assertFalse(viewModel.playing.isPhotoVisible)
        see(viewModel, failed)
        assertTrue(viewModel.playing.isPhotoVisible)
    }

    @Test
    fun retryDoesNothingOnAPhotoThatDidNotFail() = gameTest {
        val viewModel = start()
        val startedBefore = loader.started.toList()

        act(viewModel, GameAction.OnPhotoRetry(viewModel.questionPhotos.first()))

        assertEquals(startedBefore, loader.started)
    }

    @Test
    fun aLoadedPhotoThatTheScreenCannotDrawFailsAndCanBeRetried() = gameTest {
        val viewModel = start()
        val photo = viewModel.questionPhotos.first()

        act(viewModel, GameAction.OnPhotoFailed(photo))
        assertEquals(PhotoStatus.FAILED, viewModel.playing.photos[photo.id])

        act(viewModel, GameAction.OnPhotoRetry(photo))
        assertEquals(PhotoStatus.READY, viewModel.playing.photos[photo.id])
    }

    @Test
    fun leavingTheGameStopsTheLoading() = gameTest {
        loader.isHeld = true
        val viewModel = start()
        loadUntilTheGameShows(viewModel)
        val startedBefore = loader.started.toList()

        act(viewModel, GameAction.OnLeaveClick, GameAction.OnConfirmLeave)
        loader.finishAll()
        runCurrent()

        assertEquals(GameEvent.Leave, viewModel.events.first())
        assertEquals(startedBefore, loader.started)
    }

    @Test
    fun aResumedGameWaitsForThePhotosOfItsQuestionThenLoadsTheComingOnes() = gameTest {
        val saved = savedGame("g1", played = listOf(Played.RIGHT, Played.WRONG))
        games.stored.value += ("g1" to saved)
        loader.isHeld = true

        val viewModel = start(resumedGameId = "g1")
        assertEquals(GameUiState.Preparing(intermediate, "Quiz q1", plantCount = 4), viewModel.state.value)
        loadUntilTheGameShows(viewModel)
        assertEquals(2, viewModel.playing.game.index)
        loader.isHeld = false
        loader.finishAll()
        runCurrent()

        assertEquals(saved.state.questions.drop(2).flatMap { it.photos }.map { it.id }, loader.started)
        assertTrue(games.writes.isEmpty())
    }

    // A question waits for its photo

    @Test
    fun theTimeOfAQuestionStartsWhenAPhotoIsVisible() = gameTest {
        val viewModel = start()
        assertFalse(viewModel.playing.isPhotoVisible)

        wait(6)
        assertEquals(0, viewModel.playing.elapsedSeconds)

        see(viewModel)
        wait(4)
        assertEquals(4, viewModel.playing.elapsedSeconds)

        // The wait of the next question is not counted either.
        act(viewModel, GameAction.OnSkip, GameAction.OnContinue)
        wait(10)
        assertEquals(4, viewModel.playing.elapsedSeconds)
        see(viewModel)
        wait(3)
        assertEquals(7, viewModel.playing.elapsedSeconds)
    }

    @Test
    fun withALimitTheTimeLeftStaysAtTwentySecondsUntilAPhotoIsVisible() = gameTest {
        val viewModel = start(expert)

        wait(45)
        assertEquals(20, viewModel.playing.remainingSeconds)
        assertTrue(viewModel.playing.game.isAnswering)

        see(viewModel)
        wait(5)
        assertEquals(15, viewModel.playing.remainingSeconds)
        wait(16)
        assertEquals(Outcome.TimeUp, viewModel.playing.game.outcome)
    }

    @Test
    fun theAnswersDoNotReactUntilAPhotoIsVisible() = gameTest {
        val viewModel = start()

        validate(viewModel, viewModel.rightAnswer)
        assertNull(viewModel.playing.game.selectedTaxonId)
        assertTrue(viewModel.playing.game.isAnswering)

        see(viewModel)
        validate(viewModel, viewModel.rightAnswer)
        assertEquals(Outcome.Right, viewModel.playing.game.outcome)
    }

    @Test
    fun aPhotoOfAnotherQuestionDoesNotOpenTheQuestionOnScreen() = gameTest {
        val viewModel = start()
        val next = viewModel.playing.game.questions[1].photos.first()

        see(viewModel, next)

        assertFalse(viewModel.playing.isPhotoVisible)
    }

    @Test
    fun theBackgroundStopsTheTimeAndKeepsThePhotoVisible() = gameTest {
        val viewModel = start()
        see(viewModel)
        wait(3)

        act(viewModel, GameAction.OnPause)
        wait(60)
        act(viewModel, GameAction.OnResume)
        wait(2)

        assertTrue(viewModel.playing.isPhotoVisible)
        assertEquals(5, viewModel.playing.elapsedSeconds)
    }

    @Test
    fun aPhotoThatAppearsInTheBackgroundStartsTheTimeOnlyAtTheReturn() = gameTest {
        val viewModel = start(expert)
        act(viewModel, GameAction.OnPause)

        see(viewModel)
        wait(30)
        assertEquals(20, viewModel.playing.remainingSeconds)

        act(viewModel, GameAction.OnResume)
        wait(2)
        assertEquals(18, viewModel.playing.remainingSeconds)
    }

    @Test
    fun aResumedQuestionWaitsForItsPhotoAgainAndKeepsItsTime() = gameTest {
        games.stored.value += ("g1" to savedGame("g1", settings = expert, played = listOf(Played.RIGHT), question = 8.seconds))

        val viewModel = start(resumedGameId = "g1")
        assertFalse(viewModel.playing.isPhotoVisible)
        wait(30)
        assertEquals(12, viewModel.playing.remainingSeconds)
        assertEquals(58, viewModel.playing.elapsedSeconds)
        assertTrue(viewModel.playing.game.isAnswering)

        see(viewModel)
        wait(11)

        assertEquals(1, viewModel.playing.remainingSeconds)
    }

    // A question that does not count

    @Test
    fun skipWithoutAnyVisiblePhotoLeadsToTheNextQuestionWithoutShowingTheAnswer() = gameTest {
        loader.failing = photos.stock.values.flatten().map { it.id }.toSet()
        val viewModel = start()
        assertTrue(viewModel.playing.photos.values.all { it == PhotoStatus.FAILED })

        act(viewModel, GameAction.OnSkip)

        assertEquals(1, viewModel.playing.game.index)
        assertTrue(viewModel.playing.game.isAnswering)
        assertEquals(listOf<Outcome>(Outcome.NotShown), viewModel.playing.game.outcomes)
        assertEquals(listOf<Outcome>(Outcome.NotShown), games["game-1"].state.outcomes)
        assertEquals(1, games["game-1"].state.index)
    }

    @Test
    fun skipAfterAVisiblePhotoShowsTheAnswerAndCounts() = gameTest {
        val viewModel = start()
        // The first photo failed, and the player swiped to the second one.
        act(viewModel, GameAction.OnPhotoFailed(viewModel.questionPhotos[0]))
        see(viewModel, viewModel.questionPhotos[1])

        act(viewModel, GameAction.OnSkip)

        assertEquals(0, viewModel.playing.game.index)
        assertEquals(Outcome.Skipped, viewModel.playing.game.outcome)
        assertEquals(PhotoStatus.FAILED, viewModel.playing.photos[viewModel.questionPhotos[0].id])
    }

    @Test
    fun aQuestionPassedWithoutAPhotoLeavesTheResult() = gameTest {
        val viewModel = start()
        act(viewModel, GameAction.OnSkip)
        while (viewModel.state.value is GameUiState.Playing) {
            see(viewModel)
            validate(viewModel, viewModel.rightAnswer)
            act(viewModel, GameAction.OnContinue)
        }

        val result = assertIs<GameUiState.Finished>(viewModel.state.value).result
        assertEquals(9, result.rightCount)
        assertEquals(9, result.questionCount)
        assertEquals(1, result.notShownCount)
        assertTrue(result.mistakes.isEmpty())
        assertEquals(GameStatus.COMPLETED, games["game-1"].status)
    }

    @Test
    fun aGameWithoutAnyQuestionThatCountsIsAbandonedAndCanBeReplayed() = gameTest {
        loader.failing = photos.stock.values.flatten().map { it.id }.toSet()
        val viewModel = start()
        while (viewModel.state.value is GameUiState.Playing) act(viewModel, GameAction.OnSkip)

        val finished = assertIs<GameUiState.Finished>(viewModel.state.value)
        assertFalse(finished.result.hasQuestionThatCounts)
        assertEquals(10, finished.result.notShownCount)
        assertEquals("complete:game-1", games.writes.last())
        assertEquals(GameStatus.ABANDONED, games["game-1"].status)

        loader.failing = emptySet()
        act(viewModel, GameAction.OnReplay)

        assertEquals(0, viewModel.playing.game.index)
        assertEquals(listOf("game-2"), games.inProgress.map { it.id })
    }

    // Photos seen

    @Test
    fun onlyThePhotosThatWereVisibleCountAsSeen() = gameTest {
        val viewModel = start()
        val first = viewModel.questionPhotos

        see(viewModel, first[0])
        validate(viewModel, viewModel.rightAnswer)
        act(viewModel, GameAction.OnContinue)
        assertEquals(listOf(first[0].id), seen.marks)

        // On the second question the player swipes, and looks at the second photo after the answer.
        val second = viewModel.questionPhotos
        see(viewModel, second[0])
        see(viewModel, second[0])
        act(viewModel, GameAction.OnSkip)
        see(viewModel, second[1])

        assertEquals(listOf(first[0].id, second[0].id, second[1].id), seen.marks)
        assertEquals(20, loader.started.size)
    }

    @Test
    fun thePhotosOfTheComingQuestionsOfAnAbandonedGameStayNeverSeen() = gameTest {
        val viewModel = start()
        val shown = mutableListOf<Long>()
        repeat(3) { index ->
            shown += viewModel.questionPhotos.first().id
            see(viewModel)
            if (index < 2) act(viewModel, GameAction.OnSkip, GameAction.OnContinue)
        }
        act(viewModel, GameAction.OnLeaveClick, GameAction.OnConfirmLeave)
        games.abandon("game-1")

        assertEquals(shown, seen.marks)

        // The next game tells the server about these three photos only.
        start()
        assertEquals(shown.toSet(), photos.requests.last().seen.values.flatten().toSet())
    }

    @Test
    fun aResumedGameCountsAPhotoAsSeenOnlyOnceItIsVisibleAgain() = gameTest {
        games.stored.value += ("g1" to savedGame("g1", played = listOf(Played.RIGHT, Played.WRONG)))

        val viewModel = start(resumedGameId = "g1")
        assertTrue(seen.marks.isEmpty())

        see(viewModel)

        assertEquals(listOf(viewModel.questionPhotos.first().id), seen.marks)
        assertEquals<List<Long>?>(listOf(viewModel.questionPhotos.first().id), seen.seen[viewModel.rightAnswer])
    }

    @Test
    fun aPhotoShownInAComparisonCountsAsSeen() = gameTest {
        val viewModel = start()
        see(viewModel)
        val wrong = viewModel.wrongAnswer
        validate(viewModel, wrong)
        act(viewModel, GameAction.OnCompare)
        val chosen = viewModel.playing.comparison!!.chosen!!.photo!!

        see(viewModel, chosen)

        assertEquals<List<Long>?>(listOf(chosen.id), seen.seen[wrong])
    }

    @Test
    fun aPhotoThatIsNotOfTheQuizIsIgnored() = gameTest {
        val viewModel = start()

        see(viewModel, PlantPhoto(999_999, "https://example.org/other.jpg", "Alex", "CC_BY"))

        assertTrue(seen.marks.isEmpty())
        assertFalse(viewModel.playing.isPhotoVisible)
    }
}
