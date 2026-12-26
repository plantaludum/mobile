package org.plantaludum.mobileapp.features.`quiz-play`

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeoutOrNull
import org.plantaludum.mobileapp.core.auth.service.AccessTokenSource
import org.plantaludum.mobileapp.core.domain.DataError
import org.plantaludum.mobileapp.core.domain.Result
import org.plantaludum.mobileapp.features.explore.domain.Quiz
import org.plantaludum.mobileapp.features.explore.domain.QuizPage
import org.plantaludum.mobileapp.features.explore.domain.QuizSpecies
import org.plantaludum.mobileapp.features.favorites.FakeProfileSource
import org.plantaludum.mobileapp.features.favorites.domain.FavoriteRepository
import org.plantaludum.mobileapp.features.`quiz-detail`.domain.QuizDetailRepository
import org.plantaludum.mobileapp.features.`quiz-detail`.domain.QuizDetailResult
import org.plantaludum.mobileapp.features.`quiz-play`.domain.GameLevel
import org.plantaludum.mobileapp.features.`quiz-play`.domain.GameRules
import org.plantaludum.mobileapp.features.`quiz-play`.domain.GameSettings
import org.plantaludum.mobileapp.features.`quiz-play`.domain.GameStatus
import org.plantaludum.mobileapp.features.`quiz-play`.domain.NameDisplay
import org.plantaludum.mobileapp.features.`quiz-play`.domain.PlantPhoto
import org.plantaludum.mobileapp.features.`quiz-play`.domain.RecentQuiz
import org.plantaludum.mobileapp.features.`quiz-play`.presentation.games.GamesAction
import org.plantaludum.mobileapp.features.`quiz-play`.presentation.games.GamesEvent
import org.plantaludum.mobileapp.features.`quiz-play`.presentation.games.GamesMessage
import org.plantaludum.mobileapp.features.`quiz-play`.presentation.games.GamesViewModel
import org.plantaludum.mobileapp.features.`quiz-play`.presentation.games.QuizPhotoCredit
import org.plantaludum.mobileapp.features.`quiz-play`.presentation.games.SettingsRequest
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** The favorites of the device in memory, already in the order of the store. */
private class FakeFavorites(vararg quizzes: Quiz) : FavoriteRepository {
    val quizzes = MutableStateFlow(quizzes.toList())
    override val favoriteIds: Flow<Set<String>> = this.quizzes.map { all -> all.map { it.id }.toSet() }
    override fun observeFavoriteQuizzes(): Flow<List<Quiz>> = quizzes
    override suspend fun toggle(quiz: Quiz) = Unit
    override suspend fun forget(quizId: String) = Unit
    override suspend fun sync() = Unit
    override suspend fun rememberSnapshots(quizzes: List<Quiz>) = Unit
    override suspend fun likedPage(page: Int, size: Int): Result<QuizPage, DataError.Remote> = Result.Error(DataError.Remote.UNKNOWN)
}

/** Answers [answer] after [latency] milliseconds of virtual time. */
private class SlowQuizzes(var answer: QuizDetailResult, var latency: Long = 0) : QuizDetailRepository {
    val loads = mutableListOf<String>()
    override suspend fun load(quizId: String): QuizDetailResult {
        loads += quizId
        delay(latency)
        return answer
    }
}

private class FakeTokens(var token: String? = "token") : AccessTokenSource {
    override suspend fun validAccessToken(): String? = token
}

@OptIn(ExperimentalCoroutinesApi::class)
class GamesViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    @BeforeTest
    fun setUp() = Dispatchers.setMain(dispatcher)

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private val games = FakeQuizGameRepository()
    private val favorites = FakeFavorites()
    private val quizzes = SlowQuizzes(QuizDetailResult.Loaded(quizDetailWithPhotos(3, 3, 0, 2, 3)))
    private val profile = FakeProfileSource()
    private val tokens = FakeTokens()

    private val expert = GameSettings.Level(GameLevel.EXPERT)
    private val custom = GameSettings.Custom(GameRules(plantCount = 9, photosPerQuestion = 3, names = NameDisplay.COMMON, timeLimited = true))

    private fun TestScope.viewModel(): GamesViewModel =
        GamesViewModel(games, favorites, quizzes, profile, tokens).also { runCurrent() }

    private fun TestScope.act(viewModel: GamesViewModel, action: GamesAction) {
        viewModel.onAction(action)
        runCurrent()
    }

    private suspend fun GamesViewModel.noEvent() = withTimeoutOrNull(1) { events.first() } == null

    private fun recent(quizId: String, settings: GameSettings = GameSettings.Level(GameLevel.DISCOVERY), photo: Boolean = true) = RecentQuiz(
        gameId = "game-$quizId",
        quizId = quizId,
        quizName = "Quiz $quizId",
        endedAt = 1_000,
        settings = settings,
        rightCount = 13,
        questionCount = 16,
        photo = if (photo) PlantPhoto(1, "https://example.org/$quizId.jpg", "Alex", "CC_BY") else null,
    )

    private fun favorite(id: String, vararg images: String?) = Quiz(
        id = id,
        name = "Favorite $id",
        species = images.mapIndexed { index, image ->
            QuizSpecies("$id-$index", "Taxon $index", imageUrl = image, attributionText = image?.let { "Camille" }, licenseType = image?.let { "CC_BY" })
        },
    )

    // Sections

    @Test
    fun aPlayerWhoNeverPlayedIsInvitedToAFirstQuiz() = runTest(dispatcher) {
        val state = viewModel().state.value

        assertTrue(state.areGamesLoaded)
        assertTrue(state.showsInvitation)
        assertNull(state.gameInProgress)
        assertTrue(state.recentQuizzes.isEmpty())
        assertTrue(state.favorites.isEmpty())
    }

    @Test
    fun nothingIsShownBeforeTheGamesAreRead() = runTest(dispatcher) {
        val viewModel = GamesViewModel(games, favorites, quizzes, profile, tokens)

        assertFalse(viewModel.state.value.areGamesLoaded)
        assertFalse(viewModel.state.value.showsInvitation)
    }

    @Test
    fun aFirstGameInProgressShowsItsCardWithoutInvitationOrRecentQuizzes() = runTest(dispatcher) {
        games.stored.value += ("g1" to savedGame("g1", played = listOf(Played.RIGHT, Played.WRONG)))

        val state = viewModel().state.value

        val card = assertNotNull(state.gameInProgress)
        assertEquals("Quiz q1", card.quizName)
        assertEquals(3, card.questionNumber)
        assertEquals(8, card.questionCount)
        assertFalse(state.showsInvitation)
        assertTrue(state.recentQuizzes.isEmpty())
    }

    @Test
    fun recentQuizzesAloneAreListedWithoutCardOrInvitation() = runTest(dispatcher) {
        games.recent.value = listOf(recent("a"), recent("b"))

        val state = viewModel().state.value

        assertEquals(listOf("a", "b"), state.recentQuizzes.map { it.quizId })
        assertNull(state.gameInProgress)
        assertFalse(state.showsInvitation)
    }

    @Test
    fun aGameInProgressAndRecentQuizzesAreShownTogether() = runTest(dispatcher) {
        games.stored.value += ("g1" to savedGame("g1"))
        games.recent.value = listOf(recent("a"))

        val state = viewModel().state.value

        assertNotNull(state.gameInProgress)
        assertEquals(1, state.recentQuizzes.size)
        assertFalse(state.showsInvitation)
    }

    @Test
    fun theFavoritesAreShownWithOrWithoutGames() = runTest(dispatcher) {
        favorites.quizzes.value = listOf(favorite("f1", "https://example.org/1.jpg", null), favorite("f2", null, "https://example.org/2.jpg"))
        val viewModel = viewModel()

        assertTrue(viewModel.state.value.showsInvitation)
        assertEquals(listOf("f1", "f2"), viewModel.state.value.favorites.map { it.quizId })

        games.recent.value = listOf(recent("a"))
        runCurrent()
        assertFalse(viewModel.state.value.showsInvitation)
        assertEquals(2, viewModel.state.value.favorites.size)
    }

    @Test
    fun aFavoriteShowsItsNameItsNumberOfPlantsAndItsFirstPhoto() = runTest(dispatcher) {
        favorites.quizzes.value = listOf(favorite("f1", null, "https://example.org/2.jpg", "https://example.org/3.jpg"), favorite("f2", null))

        val (pictured, bare) = viewModel().state.value.favorites

        assertEquals("Favorite f1", pictured.name)
        assertEquals(3, pictured.plantCount)
        assertEquals(PlantPhoto(0, "https://example.org/2.jpg", "Camille", "CC_BY"), pictured.photo)
        assertEquals(1, bare.plantCount)
        assertNull(bare.photo)
    }

    @Test
    fun onlyTheTenLatestFavoritesAreShownAndTheListFollowsTheStore() = runTest(dispatcher) {
        favorites.quizzes.value = List(12) { favorite("f$it", "https://example.org/$it.jpg") }
        val viewModel = viewModel()
        assertEquals(List(10) { "f$it" }, viewModel.state.value.favorites.map { it.quizId })

        favorites.quizzes.value = emptyList()
        runCurrent()

        assertTrue(viewModel.state.value.favorites.isEmpty())
    }

    @Test
    fun thePhotoCreditsListEachSmallPhotoWithTheNameOfItsQuiz() = runTest(dispatcher) {
        favorites.quizzes.value = listOf(favorite("f1", "https://example.org/1.jpg"), favorite("f2", null))
        games.recent.value = listOf(recent("a"), recent("b", photo = false))

        val credits = viewModel().state.value.photoCredits

        assertEquals(
            listOf(
                QuizPhotoCredit("Favorite f1", PlantPhoto(0, "https://example.org/1.jpg", "Camille", "CC_BY")),
                QuizPhotoCredit("Quiz a", PlantPhoto(1, "https://example.org/a.jpg", "Alex", "CC_BY")),
            ),
            credits,
        )
    }

    @Test
    fun aChangeOfAccountWhileTheScreenIsOpenReplacesTheGamesAndTheAvatar() = runTest(dispatcher) {
        games.stored.value += ("guest" to savedGame("guest"))
        games.recent.value = listOf(recent("a"))
        val viewModel = viewModel()
        assertNull(viewModel.state.value.profile)
        assertEquals("guest", viewModel.state.value.gameInProgress?.gameId)

        // The repository filters by account: it gives the games that the new account can see.
        profile.signIn("alex")
        games.stored.value = mapOf("mine" to savedGame("mine", quizId = "q2"))
        games.recent.value = listOf(recent("b"), recent("c"))
        runCurrent()

        val state = viewModel.state.value
        assertEquals("alex", state.profile?.subject)
        assertEquals("mine", state.gameInProgress?.gameId)
        assertEquals(listOf("b", "c"), state.recentQuizzes.map { it.quizId })

        profile.signIn(null)
        games.stored.value = emptyMap()
        games.recent.value = emptyList()
        runCurrent()

        assertNull(viewModel.state.value.profile)
        assertTrue(viewModel.state.value.showsInvitation)
    }

    // Resume card

    @Test
    fun anAccessibleQuizResumesItsGame() = runTest(dispatcher) {
        games.stored.value += ("g1" to savedGame("g1", settings = expert))
        val viewModel = viewModel()

        act(viewModel, GamesAction.OnResumeClick)

        assertEquals(GamesEvent.ResumeGame("q1", expert, "g1"), viewModel.events.first())
        assertEquals(GameStatus.IN_PROGRESS, games["g1"].status)
        assertEquals(listOf("q1"), quizzes.loads)
        assertFalse(viewModel.state.value.isResuming)
        assertNull(viewModel.state.value.message)
    }

    @Test
    fun aQuizThatIsGoneAbandonsTheGameOfAGuest() = runTest(dispatcher) {
        games.stored.value += ("g1" to savedGame("g1"))
        quizzes.answer = QuizDetailResult.NotFound
        tokens.token = null
        val viewModel = viewModel()

        act(viewModel, GamesAction.OnResumeClick)

        assertEquals(GameStatus.ABANDONED, games["g1"].status)
        assertNull(viewModel.state.value.gameInProgress)
        assertEquals(GamesMessage.QUIZ_GONE, viewModel.state.value.message)
        assertTrue(viewModel.noEvent())
    }

    @Test
    fun aQuizThatIsGoneAbandonsTheGameOfASignedInUserWithAValidToken() = runTest(dispatcher) {
        profile.signIn("alex")
        games.stored.value += ("g1" to savedGame("g1"))
        quizzes.answer = QuizDetailResult.NotFound
        val viewModel = viewModel()

        act(viewModel, GamesAction.OnResumeClick)

        assertEquals(GameStatus.ABANDONED, games["g1"].status)
        assertEquals(GamesMessage.QUIZ_GONE, viewModel.state.value.message)
        assertTrue(viewModel.noEvent())
    }

    @Test
    fun aNotFoundWithoutAValidTokenWhileSignedInResumesTheGame() = runTest(dispatcher) {
        profile.signIn("alex")
        tokens.token = null
        games.stored.value += ("g1" to savedGame("g1"))
        quizzes.answer = QuizDetailResult.NotFound
        val viewModel = viewModel()

        act(viewModel, GamesAction.OnResumeClick)

        assertEquals(GamesEvent.ResumeGame("q1", GameSettings.Level(GameLevel.INTERMEDIATE), "g1"), viewModel.events.first())
        assertEquals(GameStatus.IN_PROGRESS, games["g1"].status)
        assertNull(viewModel.state.value.message)
    }

    @Test
    fun withoutNetworkTheGameResumes() = runTest(dispatcher) {
        games.stored.value += ("g1" to savedGame("g1"))
        quizzes.answer = QuizDetailResult.Error(DataError.Remote.NO_INTERNET)
        val viewModel = viewModel()

        act(viewModel, GamesAction.OnResumeClick)

        assertEquals("g1", (viewModel.events.first() as GamesEvent.ResumeGame).gameId)
        assertEquals(GameStatus.IN_PROGRESS, games["g1"].status)
    }

    @Test
    fun anAnswerLaterThanThreeSecondsResumesTheGameWithoutWaitingForIt() = runTest(dispatcher) {
        games.stored.value += ("g1" to savedGame("g1"))
        quizzes.answer = QuizDetailResult.NotFound
        quizzes.latency = 10_000
        val viewModel = viewModel()

        act(viewModel, GamesAction.OnResumeClick)
        advanceTimeBy(2_999)
        runCurrent()
        assertTrue(viewModel.state.value.isResuming)
        assertTrue(viewModel.noEvent())

        advanceTimeBy(2)
        runCurrent()

        assertFalse(viewModel.state.value.isResuming)
        assertEquals("g1", (viewModel.events.first() as GamesEvent.ResumeGame).gameId)
        advanceTimeBy(20_000)
        runCurrent()
        // The late answer changes nothing.
        assertEquals(GameStatus.IN_PROGRESS, games["g1"].status)
        assertNull(viewModel.state.value.message)
    }

    @Test
    fun anAnswerJustBeforeThreeSecondsIsHeard() = runTest(dispatcher) {
        games.stored.value += ("g1" to savedGame("g1"))
        quizzes.answer = QuizDetailResult.NotFound
        quizzes.latency = 2_900
        val viewModel = viewModel()

        act(viewModel, GamesAction.OnResumeClick)
        advanceTimeBy(2_901)
        runCurrent()

        assertEquals(GameStatus.ABANDONED, games["g1"].status)
        assertEquals(GamesMessage.QUIZ_GONE, viewModel.state.value.message)
    }

    @Test
    fun aSecondTapDuringTheCheckResumesOnce() = runTest(dispatcher) {
        games.stored.value += ("g1" to savedGame("g1"))
        quizzes.latency = 500
        val viewModel = viewModel()

        act(viewModel, GamesAction.OnResumeClick)
        act(viewModel, GamesAction.OnResumeClick)
        advanceTimeBy(501)
        runCurrent()

        assertEquals(1, quizzes.loads.size)
        assertNotNull(withTimeoutOrNull(1) { viewModel.events.first() })
        assertTrue(viewModel.noEvent())
    }

    @Test
    fun theMessageLeavesOnceShown() = runTest(dispatcher) {
        games.stored.value += ("g1" to savedGame("g1"))
        quizzes.answer = QuizDetailResult.NotFound
        val viewModel = viewModel()
        act(viewModel, GamesAction.OnResumeClick)

        act(viewModel, GamesAction.OnMessageShown)

        assertNull(viewModel.state.value.message)
    }

    // Recent quiz

    @Test
    fun aRecentQuizOpensTheSettingsOfItsLastGame() = runTest(dispatcher) {
        games.recent.value = listOf(recent("a", expert), recent("b"))
        quizzes.latency = 200
        val viewModel = viewModel()

        act(viewModel, GamesAction.OnReplayClick("a"))
        assertEquals("a", viewModel.state.value.loadingQuizId)
        assertNull(viewModel.state.value.settings)
        advanceTimeBy(201)
        runCurrent()

        assertNull(viewModel.state.value.loadingQuizId)
        assertEquals(SettingsRequest("a", photoCounts = listOf(3, 3, 0, 2, 3), proposed = expert), viewModel.state.value.settings)
        assertEquals(listOf("a"), quizzes.loads)
    }

    @Test
    fun customSettingsAreProposedAsTheyWerePlayed() = runTest(dispatcher) {
        games.recent.value = listOf(recent("a", custom))
        val viewModel = viewModel()

        act(viewModel, GamesAction.OnReplayClick("a"))

        // The sheet limits them to the quiz, which has fewer plants than these settings.
        assertEquals(custom, viewModel.state.value.settings?.proposed)
    }

    @Test
    fun startingFromTheSettingsOpensANewGameOfThisQuiz() = runTest(dispatcher) {
        games.recent.value = listOf(recent("a", expert))
        val viewModel = viewModel()
        act(viewModel, GamesAction.OnReplayClick("a"))

        act(viewModel, GamesAction.OnGameStart(custom))

        assertEquals(GamesEvent.StartGame("a", custom), viewModel.events.first())
        assertNull(viewModel.state.value.settings)
    }

    @Test
    fun closingTheSettingsStartsNothing() = runTest(dispatcher) {
        games.recent.value = listOf(recent("a"))
        val viewModel = viewModel()
        act(viewModel, GamesAction.OnReplayClick("a"))

        act(viewModel, GamesAction.OnSettingsDismiss)

        assertNull(viewModel.state.value.settings)
        assertTrue(viewModel.noEvent())
    }

    @Test
    fun withoutNetworkARecentQuizAsksForAConnection() = runTest(dispatcher) {
        games.recent.value = listOf(recent("a"))
        quizzes.answer = QuizDetailResult.Error(DataError.Remote.NO_INTERNET)
        val viewModel = viewModel()

        act(viewModel, GamesAction.OnReplayClick("a"))

        assertEquals(GamesMessage.NEEDS_CONNECTION, viewModel.state.value.message)
        assertNull(viewModel.state.value.settings)
        assertNull(viewModel.state.value.loadingQuizId)
    }

    @Test
    fun theOfflineSnapshotOfAFavoriteIsNotEnoughToPlay() = runTest(dispatcher) {
        games.recent.value = listOf(recent("a"))
        quizzes.answer = QuizDetailResult.OfflineSnapshot(favorite("a", "https://example.org/1.jpg"))
        val viewModel = viewModel()

        act(viewModel, GamesAction.OnReplayClick("a"))

        assertEquals(GamesMessage.NEEDS_CONNECTION, viewModel.state.value.message)
        assertNull(viewModel.state.value.settings)
    }

    @Test
    fun aRecentQuizThatIsGoneSaysSoAndKeepsItsLine() = runTest(dispatcher) {
        games.recent.value = listOf(recent("a"), recent("b"))
        quizzes.answer = QuizDetailResult.NotFound
        val viewModel = viewModel()

        act(viewModel, GamesAction.OnReplayClick("a"))

        assertEquals(GamesMessage.QUIZ_GONE, viewModel.state.value.message)
        assertNull(viewModel.state.value.settings)
        assertEquals(listOf("a", "b"), viewModel.state.value.recentQuizzes.map { it.quizId })
        assertTrue(games.writes.isEmpty())
    }

    @Test
    fun anotherFailureAsksToTryAgain() = runTest(dispatcher) {
        games.recent.value = listOf(recent("a"))
        val viewModel = viewModel()

        listOf(DataError.Remote.SERVER, DataError.Remote.REQUEST_TIMEOUT, DataError.Remote.UNKNOWN).forEach { error ->
            quizzes.answer = QuizDetailResult.Error(error)
            act(viewModel, GamesAction.OnReplayClick("a"))
            assertEquals(GamesMessage.TRY_AGAIN, viewModel.state.value.message, "$error")
            assertNull(viewModel.state.value.settings)
        }
    }

    @Test
    fun theLineOfARecentQuizLoadsNothingBecauseItOnlyNavigates() = runTest(dispatcher) {
        games.recent.value = listOf(recent("a"))
        val viewModel = viewModel()

        act(viewModel, GamesAction.OnRecentQuizClick("a"))

        assertTrue(quizzes.loads.isEmpty())
        assertNull(viewModel.state.value.loadingQuizId)
        assertNull(viewModel.state.value.settings)
        assertTrue(viewModel.noEvent())
    }

    @Test
    fun aQuizThatIsNotInTheListOpensNothing() = runTest(dispatcher) {
        val viewModel = viewModel()

        act(viewModel, GamesAction.OnReplayClick("unknown"))

        assertTrue(quizzes.loads.isEmpty())
        assertNull(viewModel.state.value.loadingQuizId)
    }
}
