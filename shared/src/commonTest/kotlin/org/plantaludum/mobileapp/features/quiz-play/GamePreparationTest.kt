package org.plantaludum.mobileapp.features.`quiz-play`

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.plantaludum.mobileapp.core.domain.DataError
import org.plantaludum.mobileapp.features.`quiz-detail`.FakeQuizDetailRepository
import org.plantaludum.mobileapp.features.`quiz-detail`.domain.QuizDetailResult
import org.plantaludum.mobileapp.features.`quiz-play`.domain.GameLevel
import org.plantaludum.mobileapp.features.`quiz-play`.domain.GamePhotoError
import org.plantaludum.mobileapp.features.`quiz-play`.domain.GameRules
import org.plantaludum.mobileapp.features.`quiz-play`.domain.GameSettings
import org.plantaludum.mobileapp.features.`quiz-play`.domain.GameStatus
import org.plantaludum.mobileapp.features.`quiz-play`.domain.NameDisplay
import org.plantaludum.mobileapp.features.`quiz-play`.domain.PlantLabel
import org.plantaludum.mobileapp.features.`quiz-play`.presentation.game.GameAction
import org.plantaludum.mobileapp.features.`quiz-play`.presentation.game.GameEvent
import org.plantaludum.mobileapp.features.`quiz-play`.presentation.game.GameUiState
import org.plantaludum.mobileapp.features.`quiz-play`.presentation.game.GameViewModel
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

/** How `GameViewModel` prepares a game: the plants removed, a game that is not possible, the failures and the way out. */
@OptIn(ExperimentalCoroutinesApi::class)
class GamePreparationTest {

    private val dispatcher = StandardTestDispatcher()

    @BeforeTest
    fun setUp() = Dispatchers.setMain(dispatcher)

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private val intermediate = GameSettings.Level(GameLevel.INTERMEDIATE)
    private val games = FakeQuizGameRepository()
    private val photos = FakeGamePhotoRepository()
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

    private fun quiz(vararg photoCounts: Int) = FakeQuizDetailRepository(QuizDetailResult.Loaded(quizDetailWithPhotos(*photoCounts)))

    private fun TestScope.start(
        quizzes: FakeQuizDetailRepository,
        announcedPlants: Int = 0,
        settings: GameSettings = intermediate,
    ): GameViewModel {
        val viewModel = newGameViewModel(
            quizzes = quizzes,
            games = games,
            settings = settings,
            announcedPlants = announcedPlants,
            photos = photos,
            photoLoader = loader,
            newGameId = { "game-${nextGameId++}" },
        ).also { created += it }
        viewModel.onAction(GameAction.OnResume)
        runCurrent()
        return viewModel
    }

    private val GameViewModel.playing get() = state.value as GameUiState.Playing

    private fun TestScope.act(viewModel: GameViewModel, vararg actions: GameAction) {
        actions.forEach(viewModel::perform)
        runCurrent()
    }

    private fun TestScope.playToTheResult(viewModel: GameViewModel) {
        while (viewModel.state.value is GameUiState.Playing) act(viewModel, GameAction.OnSkip, GameAction.OnContinue)
    }

    @Test
    fun thePreparationRecallsTheSettingsAndThePlantsAnnounced() = gameTest {
        loader.isHeld = true
        val viewModel = newGameViewModel(quiz(3, 3, 3, 3, 3, 3, 3, 3), games, intermediate, announcedPlants = 8, photoLoader = loader).also { created += it }

        assertEquals(GameUiState.Preparing(intermediate, quizName = null, plantCount = 8), viewModel.state.value)
        runCurrent()

        assertEquals(GameUiState.Preparing(intermediate, quizName = "Quiz q1", plantCount = 8), viewModel.state.value)
    }

    @Test
    fun aPlantLostSinceTheSettingsIsNamedAndTheGameStartsAfterPlay() = gameTest {
        val viewModel = start(quiz(3, 3, 3, 3, 3, 3, 3, 0), announcedPlants = 8)

        assertEquals(
            GameUiState.PlantsRemoved(
                quizName = "Quiz q1",
                settings = intermediate,
                plantsWithoutPhoto = listOf(PlantLabel("8", "Plant 8", "Taxon 8")),
                plantsPlayed = 7,
                plantsAnnounced = 8,
            ),
            viewModel.state.value,
        )
        assertTrue(games.writes.isEmpty())

        act(viewModel, GameAction.OnPlay)

        assertEquals(0, viewModel.playing.game.index)
        assertEquals(7, viewModel.playing.game.plantsPlayed)
        assertEquals(listOf("start:game-1"), games.writes)
    }

    @Test
    fun thePlantsRemovedAreNamedAsTheSettingsAsk() = gameTest {
        val scientific = GameSettings.Custom(GameRules(plantCount = 6, photosPerQuestion = 1, names = NameDisplay.SCIENTIFIC, timeLimited = false))

        val viewModel = start(quiz(3, 3, 3, 3, 0, 0), announcedPlants = 6, settings = scientific)

        val removed = assertIs<GameUiState.PlantsRemoved>(viewModel.state.value)
        assertEquals(listOf(PlantLabel("5", null, "Taxon 5"), PlantLabel("6", null, "Taxon 6")), removed.plantsWithoutPhoto)
        assertEquals(4, removed.plantsPlayed)
    }

    @Test
    fun aPlantAlreadyLeftOutByTheSettingsShowsNothing() = gameTest {
        val viewModel = start(quiz(3, 3, 3, 3, 3, 3, 3, 0), announcedPlants = 7)

        assertEquals(7, viewModel.playing.game.plantsPlayed)
    }

    @Test
    fun aGameThatPlaysAsManyPlantsAsAnnouncedShowsNothingEvenWhenThePlantsChanged() = gameTest {
        // Discovery announced 5 plants out of 10; one lost its photo, and 5 can still be played.
        val viewModel = start(quiz(3, 3, 3, 3, 3, 3, 3, 3, 3, 0), announcedPlants = 5, settings = GameSettings.Level(GameLevel.DISCOVERY))

        assertEquals(5, viewModel.playing.game.plantsPlayed)
    }

    @Test
    fun aRouteWithoutTheNumberAnnouncedShowsNothing() = gameTest {
        val viewModel = start(quiz(3, 3, 3, 3, 3, 3, 3, 0), announcedPlants = 0)

        assertIs<GameUiState.Playing>(viewModel.state.value)
    }

    @Test
    fun playWaitsForThePhotosOfTheFirstQuestion() = gameTest {
        loader.isHeld = true
        val viewModel = start(quiz(3, 3, 3, 3, 3, 3, 3, 0), announcedPlants = 8)
        assertIs<GameUiState.PlantsRemoved>(viewModel.state.value)
        assertEquals(3, loader.started.size)

        act(viewModel, GameAction.OnPlay)
        assertEquals(GameUiState.Preparing(intermediate, "Quiz q1", plantCount = 7), viewModel.state.value)

        loader.isHeld = false
        loader.finishAll()
        runCurrent()

        assertIs<GameUiState.Playing>(viewModel.state.value)
    }

    @Test
    fun tooFewPlantsFoundDuringThePreparationStartNoGame() = gameTest {
        games.start(savedGame("old", "q9"))

        val viewModel = start(quiz(3, 3, 3, 0), announcedPlants = 4)

        assertEquals(GameUiState.TooFewPlants("Quiz q1"), viewModel.state.value)
        assertEquals(listOf("old"), games.inProgress.map { it.id })

        act(viewModel, GameAction.OnLeaveClick)
        assertEquals(GameEvent.Leave, viewModel.events.first())
    }

    @Test
    fun aReplayIsComparedWithThePlantsOfTheGameBefore() = gameTest {
        val viewModel = start(quiz(2, 2, 2, 2, 2), announcedPlants = 5)
        playToTheResult(viewModel)
        photos.stock = photos.stock - "5"

        act(viewModel, GameAction.OnReplay)

        val removed = assertIs<GameUiState.PlantsRemoved>(viewModel.state.value)
        assertEquals(listOf("5"), removed.plantsWithoutPhoto.map { it.taxonId })
        assertEquals(4 to 5, removed.plantsPlayed to removed.plantsAnnounced)
        assertEquals(GameStatus.COMPLETED, games["game-1"].status)

        act(viewModel, GameAction.OnPlay)
        playToTheResult(viewModel)
        act(viewModel, GameAction.OnReplay)

        // The second game played 4 plants, so the third one has nothing to announce.
        assertEquals(4, viewModel.playing.game.plantsPlayed)
    }

    @Test
    fun aReplayAtExpertAfterFewerPlantsShowsNothing() = gameTest {
        val discovery = GameSettings.Level(GameLevel.DISCOVERY)
        val viewModel = start(quiz(2, 2, 2, 2, 2, 2, 2), announcedPlants = 5, settings = discovery)
        playToTheResult(viewModel)

        act(viewModel, GameAction.OnReplayAtExpert)

        assertEquals(7, viewModel.playing.game.plantsPlayed)
    }

    @Test
    fun photosThatCannotBeDrawnKeepTheGameInProgressAndRetryPreparesAgain() = gameTest {
        games.start(savedGame("old", "q9"))
        photos.failure = GamePhotoError.Failed(DataError.Remote.SERVER)
        val quizzes = quiz(3, 3, 3, 3, 3)

        val viewModel = start(quizzes)

        assertEquals(GameUiState.Error(DataError.Remote.SERVER), viewModel.state.value)
        assertEquals(listOf("old"), games.inProgress.map { it.id })
        assertEquals(listOf("start:old"), games.writes)
        assertTrue(loader.started.isEmpty())

        photos.failure = null
        act(viewModel, GameAction.OnRetry)

        assertIs<GameUiState.Playing>(viewModel.state.value)
        assertEquals(listOf("game-1"), games.inProgress.map { it.id })
    }

    @Test
    fun photosOfAQuizThatIsNoLongerReadableAreNotRetried() = gameTest {
        photos.failure = GamePhotoError.QuizNotFound
        val viewModel = start(quiz(3, 3, 3, 3, 3))
        assertEquals(GameUiState.NotFound, viewModel.state.value)

        act(viewModel, GameAction.OnRetry)

        assertEquals(1, photos.requests.size)
    }

    @Test
    fun theCrossLeavesThePreparationWithoutAConfirmationAndNothingIsSaved() = gameTest {
        games.start(savedGame("old", "q9"))
        loader.isHeld = true
        val viewModel = start(quiz(3, 3, 3, 3, 3))
        assertIs<GameUiState.Preparing>(viewModel.state.value)

        act(viewModel, GameAction.OnLeaveClick)
        loader.finishAll()
        runCurrent()

        assertEquals(GameEvent.Leave, viewModel.events.first())
        assertIs<GameUiState.Preparing>(viewModel.state.value)
        assertEquals(listOf("start:old"), games.writes)
        assertEquals(listOf("old"), games.inProgress.map { it.id })
        assertEquals(3, loader.started.size)
    }

    @Test
    fun theSystemBackAlsoLeavesThePlantsRemoved() = gameTest {
        val viewModel = start(quiz(3, 3, 3, 3, 3, 3, 3, 0), announcedPlants = 8)

        act(viewModel, GameAction.OnBack)

        assertEquals(GameEvent.Leave, viewModel.events.first())
        assertTrue(games.writes.isEmpty())
    }

    @Test
    fun aReplayWithoutNetworkShowsTheErrorAndKeepsTheGameThatEnded() = gameTest {
        val quizzes = quiz(2, 2, 2, 2, 2)
        val viewModel = start(quizzes)
        playToTheResult(viewModel)
        photos.failure = GamePhotoError.Failed(DataError.Remote.NO_INTERNET)

        act(viewModel, GameAction.OnReplay)

        assertEquals(GameUiState.Error(DataError.Remote.NO_INTERNET), viewModel.state.value)
        assertEquals(GameStatus.COMPLETED, games["game-1"].status)
        assertTrue(games.inProgress.isEmpty())

        photos.failure = null
        act(viewModel, GameAction.OnRetry)

        assertEquals(0, viewModel.playing.game.index)
        assertEquals(listOf("game-2"), games.inProgress.map { it.id })
        assertEquals(1, quizzes.loads)
    }

    @Test
    fun aReplayShowsOtherPhotosThanTheGameBefore() = gameTest {
        val seen = FakeSeenPhotoRepository()
        val stocked = FakeGamePhotoRepository(playableQuiz(8, 8, 8, 8))
        val viewModel = newGameViewModel(quiz(3, 3, 3, 3), games, intermediate, photos = stocked, seenPhotos = seen).also { created += it }
        viewModel.onAction(GameAction.OnResume)
        runCurrent()
        val firstGame = mutableSetOf<Long>()
        while (viewModel.state.value is GameUiState.Playing) {
            // The player swipes through every photo of each question.
            viewModel.playing.game.question!!.photos.forEach {
                firstGame += it.id
                viewModel.onAction(GameAction.OnPhotoVisible(it))
            }
            act(viewModel, GameAction.OnSkip, GameAction.OnContinue)
        }

        act(viewModel, GameAction.OnReplay)

        val secondGame = viewModel.playing.game.questions.flatMap { it.photos }.map { it.id }
        assertEquals(16, firstGame.size)
        assertTrue(secondGame.none { it in firstGame })
    }
}
