package org.plantaludum.mobileapp.features.`quiz-play`

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeoutOrNull
import org.plantaludum.mobileapp.features.`quiz-play`.domain.GameLevel
import org.plantaludum.mobileapp.features.`quiz-play`.domain.GameRules
import org.plantaludum.mobileapp.features.`quiz-play`.domain.GameSettings
import org.plantaludum.mobileapp.features.`quiz-play`.domain.GameStatus
import org.plantaludum.mobileapp.features.`quiz-play`.domain.NameDisplay
import org.plantaludum.mobileapp.features.`quiz-play`.domain.encode
import org.plantaludum.mobileapp.features.`quiz-play`.presentation.settings.GameSettingsAction
import org.plantaludum.mobileapp.features.`quiz-play`.presentation.settings.GameSettingsEvent
import org.plantaludum.mobileapp.features.`quiz-play`.presentation.settings.GameSettingsViewModel
import org.plantaludum.mobileapp.features.`quiz-play`.presentation.settings.SettingsTab
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class GameSettingsViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    @BeforeTest
    fun setUp() = Dispatchers.setMain(dispatcher)

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private val custom = GameRules(plantCount = 7, photosPerQuestion = 3, names = NameDisplay.COMMON, timeLimited = true)

    /** A sheet opened on a quiz whose species have [photoCounts] photos. */
    private fun TestScope.opened(
        preferences: FakeUserPreferences = FakeUserPreferences(),
        vararg photoCounts: Int = IntArray(10) { 3 },
        games: FakeQuizGameRepository = FakeQuizGameRepository(),
        proposed: GameSettings? = null,
    ): GameSettingsViewModel {
        val viewModel = GameSettingsViewModel(preferences, games)
        viewModel.onAction(GameSettingsAction.OnOpen(proposed))
        viewModel.onAction(GameSettingsAction.OnQuizChange(photoCounts.toList()))
        advanceUntilIdle()
        return viewModel
    }

    private val GameSettingsViewModel.current get() = state.value

    @Test
    fun theFirstTimeTheSimpleTabShowsIntermediate() = runTest(dispatcher) {
        val viewModel = opened()
        assertTrue(viewModel.current.isReady)
        assertEquals(SettingsTab.SIMPLE, viewModel.current.tab)
        assertEquals(GameLevel.INTERMEDIATE, viewModel.current.level)
    }

    @Test
    fun theLevelOfTheLastGameIsProposedAgain() = runTest(dispatcher) {
        val viewModel = opened(FakeUserPreferences(GameSettings.Level(GameLevel.EXPERT).encode()))
        assertEquals(SettingsTab.SIMPLE, viewModel.current.tab)
        assertEquals(GameLevel.EXPERT, viewModel.current.level)
    }

    @Test
    fun theCustomValuesOfTheLastGameAreProposedOnTheAdvancedTab() = runTest(dispatcher) {
        val viewModel = opened(FakeUserPreferences(GameSettings.Custom(custom).encode()))
        assertEquals(SettingsTab.ADVANCED, viewModel.current.tab)
        assertEquals(custom, viewModel.current.customRules)
    }

    @Test
    fun theNumberOfPlantsIsLoweredOnASmallerQuiz() = runTest(dispatcher) {
        val viewModel = opened(FakeUserPreferences(GameSettings.Custom(custom).encode()), 3, 3, 3, 3, 3)
        assertEquals(custom.copy(plantCount = 5), viewModel.current.customRules)
    }

    @Test
    fun anUnreadableValueGivesIntermediate() = runTest(dispatcher) {
        val viewModel = opened(FakeUserPreferences("level:MASTER"))
        assertEquals(GameSettings.Level(GameLevel.INTERMEDIATE), viewModel.current.settings)
    }

    @Test
    fun plantsWithoutAPhotoAreLeftOutAndCounted() = runTest(dispatcher) {
        val viewModel = opened(FakeUserPreferences(), 3, 3, 3, 0, 3, 3, 3, 3)
        assertEquals(1, viewModel.current.plantsLeftOut)
        assertEquals(7, viewModel.current.playablePlants)
        assertTrue(viewModel.current.canPlay)
        assertEquals(7, viewModel.current.summary(GameLevel.INTERMEDIATE).plants)
    }

    @Test
    fun aLevelLargerThanTheQuizAnnouncesThePlantsReallyPlayed() = runTest(dispatcher) {
        val viewModel = opened(FakeUserPreferences(), 3, 3, 3, 3, 3, 3)
        val intermediate = viewModel.current.summary(GameLevel.INTERMEDIATE)
        assertEquals(6, intermediate.plants)
        assertTrue(intermediate.playsWholeQuiz)
        assertEquals(12, intermediate.questions)
        val discovery = viewModel.current.summary(GameLevel.DISCOVERY)
        assertEquals(5, discovery.plants)
        assertFalse(discovery.playsWholeQuiz)
        assertEquals(10, discovery.questions)
    }

    @Test
    fun theNumberOfQuestionsIsExactWhenEveryPlantHasTwoPhotos() = runTest(dispatcher) {
        val viewModel = opened(FakeUserPreferences(), 2, 3, 2, 3, 2, 3, 2, 3)
        val summary = viewModel.current.summary(GameLevel.INTERMEDIATE)
        assertEquals(16, summary.questions)
        assertFalse(summary.questionsAreAMaximum)
    }

    @Test
    fun theNumberOfQuestionsIsAMaximumWhenAPlantHasASinglePhoto() = runTest(dispatcher) {
        val viewModel = opened(FakeUserPreferences(), 2, 3, 1, 3, 2, 3, 2, 3)
        val summary = viewModel.current.summary(GameLevel.INTERMEDIATE)
        assertEquals(16, summary.questions)
        assertTrue(summary.questionsAreAMaximum)
    }

    @Test
    fun expertPlaysTheWholeQuizWithItsOwnNamesAndLimit() = runTest(dispatcher) {
        val summary = opened().current.summary(GameLevel.EXPERT)
        assertEquals(10, summary.plants)
        assertTrue(summary.playsWholeQuiz)
        assertEquals(1, summary.photosPerQuestion)
        assertEquals(NameDisplay.SCIENTIFIC, summary.names)
        assertTrue(summary.timeLimited)
    }

    @Test
    fun fewerThanFourPlayablePlantsCannotStartAGame() = runTest(dispatcher) {
        val preferences = FakeUserPreferences()
        val viewModel = opened(preferences, 3, 3, 3, 0, 0)
        assertFalse(viewModel.current.canPlay)

        viewModel.onAction(GameSettingsAction.OnStart)
        advanceUntilIdle()

        assertNull(preferences.stored.value)
        assertNull(withTimeoutOrNull(1_000) { viewModel.events.first() })
    }

    @Test
    fun aQuizOfFourPlayablePlantsHasASingleNumberOfPlants() = runTest(dispatcher) {
        val viewModel = opened(FakeUserPreferences(GameSettings.Custom(custom).encode()), 3, 3, 3, 3)
        assertEquals(4, viewModel.current.customRules.plantCount)
        assertEquals(4, viewModel.current.playablePlants)
    }

    @Test
    fun theAdvancedValuesFollowTheControls() = runTest(dispatcher) {
        val viewModel = opened()
        viewModel.onAction(GameSettingsAction.OnTabSelect(SettingsTab.ADVANCED))
        viewModel.onAction(GameSettingsAction.OnPlantCountChange(7))
        viewModel.onAction(GameSettingsAction.OnPhotosChange(3))
        viewModel.onAction(GameSettingsAction.OnNamesChange(NameDisplay.COMMON))
        viewModel.onAction(GameSettingsAction.OnTimeLimitChange(true))

        assertEquals(GameSettings.Custom(custom), viewModel.current.settings)
    }

    @Test
    fun startingAGameStoresItsSettingsAndSendsThem() = runTest(dispatcher) {
        val preferences = FakeUserPreferences()
        val viewModel = opened(preferences)
        viewModel.onAction(GameSettingsAction.OnLevelSelect(GameLevel.EXPERT))

        viewModel.onAction(GameSettingsAction.OnStart)
        advanceUntilIdle()

        assertEquals(GameSettings.Level(GameLevel.EXPERT).encode(), preferences.stored.value)
        assertEquals(GameSettingsEvent.StartGame(GameSettings.Level(GameLevel.EXPERT), announcedPlants = 10), viewModel.events.first())
    }

    @Test
    fun aProposedLevelWinsOverTheLastGameStarted() = runTest(dispatcher) {
        val preferences = FakeUserPreferences(GameSettings.Level(GameLevel.DISCOVERY).encode())

        val viewModel = opened(preferences, proposed = GameSettings.Level(GameLevel.EXPERT))

        assertEquals(SettingsTab.SIMPLE, viewModel.current.tab)
        assertEquals(GameSettings.Level(GameLevel.EXPERT), viewModel.current.settings)
        // Proposing stores nothing: only a game that starts does.
        assertEquals(GameSettings.Level(GameLevel.DISCOVERY).encode(), preferences.stored.value)
    }

    @Test
    fun proposedCustomValuesLargerThanTheQuizAreLimitedToIt() = runTest(dispatcher) {
        val proposed = GameSettings.Custom(custom.copy(plantCount = 9))

        val viewModel = opened(FakeUserPreferences(), 3, 3, 3, 3, 3, 0, proposed = proposed)

        assertEquals(SettingsTab.ADVANCED, viewModel.current.tab)
        assertEquals(GameSettings.Custom(custom.copy(plantCount = 5)), viewModel.current.settings)
    }

    @Test
    fun openingAgainForAnotherQuizReplacesWhatWasProposed() = runTest(dispatcher) {
        val viewModel = opened(proposed = GameSettings.Level(GameLevel.EXPERT))

        viewModel.onAction(GameSettingsAction.OnOpen(GameSettings.Custom(custom)))
        advanceUntilIdle()

        assertEquals(GameSettings.Custom(custom), viewModel.current.settings)
    }

    @Test
    fun startingAsksFirstWhenAGameIsInProgressAndRefusingChangesNothing() = runTest(dispatcher) {
        val preferences = FakeUserPreferences()
        val games = FakeQuizGameRepository(savedGame("first"))
        val viewModel = opened(preferences, games = games)

        viewModel.onAction(GameSettingsAction.OnStart)
        advanceUntilIdle()
        assertTrue(viewModel.current.isAbandonConfirmationOpen)
        assertNull(preferences.stored.value)

        viewModel.onAction(GameSettingsAction.OnKeepGameInProgress)
        advanceUntilIdle()

        assertFalse(viewModel.current.isAbandonConfirmationOpen)
        assertNull(preferences.stored.value)
        assertNull(withTimeoutOrNull(1_000) { viewModel.events.first() })
        assertEquals(GameStatus.IN_PROGRESS, games["first"].status)
        assertTrue(games.writes.isEmpty())
    }

    @Test
    fun theSettingsAreStoredOnlyOnceThePlayerAcceptsToAbandon() = runTest(dispatcher) {
        val preferences = FakeUserPreferences()
        val games = FakeQuizGameRepository(savedGame("first"))
        val viewModel = opened(preferences, games = games)
        viewModel.onAction(GameSettingsAction.OnLevelSelect(GameLevel.EXPERT))
        viewModel.onAction(GameSettingsAction.OnStart)
        advanceUntilIdle()
        assertNull(preferences.stored.value)

        viewModel.onAction(GameSettingsAction.OnConfirmAbandon)
        advanceUntilIdle()

        assertFalse(viewModel.current.isAbandonConfirmationOpen)
        assertEquals(GameSettings.Level(GameLevel.EXPERT).encode(), preferences.stored.value)
        assertEquals(GameSettingsEvent.StartGame(GameSettings.Level(GameLevel.EXPERT), announcedPlants = 10), viewModel.events.first())
        // The game screen abandons the first game, once the new one is ready.
        assertEquals(GameStatus.IN_PROGRESS, games["first"].status)
    }

    @Test
    fun theGameIsAnnouncedOnThePlantsThatHaveAPhoto() = runTest(dispatcher) {
        val viewModel = opened(photoCounts = intArrayOf(3, 3, 3, 3, 3, 3, 3, 0))

        viewModel.onAction(GameSettingsAction.OnStart)
        advanceUntilIdle()

        assertEquals(GameSettingsEvent.StartGame(GameSettings.Level(GameLevel.INTERMEDIATE), announcedPlants = 7), viewModel.events.first())
    }

    @Test
    fun aSecondTapOnStartSendsOneGame() = runTest(dispatcher) {
        val viewModel = opened()

        viewModel.onAction(GameSettingsAction.OnStart)
        viewModel.onAction(GameSettingsAction.OnStart)
        advanceUntilIdle()

        assertEquals(GameSettingsEvent.StartGame(GameSettings.Level(GameLevel.INTERMEDIATE), announcedPlants = 8), viewModel.events.first())
        assertNull(withTimeoutOrNull(1_000) { viewModel.events.first() })
    }

    @Test
    fun theStoredNumberOfPlantsIsTheOneOfTheGameStarted() = runTest(dispatcher) {
        val preferences = FakeUserPreferences(GameSettings.Custom(custom).encode())
        val viewModel = opened(preferences, 3, 3, 3, 3, 3)

        viewModel.onAction(GameSettingsAction.OnStart)
        advanceUntilIdle()

        assertEquals(GameSettings.Custom(custom.copy(plantCount = 5)).encode(), preferences.stored.value)
    }

    @Test
    fun settingsClosedWithoutStartingAreNotKept() = runTest(dispatcher) {
        val preferences = FakeUserPreferences(GameSettings.Level(GameLevel.DISCOVERY).encode())
        val viewModel = opened(preferences)
        viewModel.onAction(GameSettingsAction.OnTabSelect(SettingsTab.ADVANCED))
        viewModel.onAction(GameSettingsAction.OnPlantCountChange(9))

        viewModel.onAction(GameSettingsAction.OnOpen())
        advanceUntilIdle()

        assertEquals(GameSettings.Level(GameLevel.DISCOVERY).encode(), preferences.stored.value)
        assertEquals(GameSettings.Level(GameLevel.DISCOVERY), viewModel.current.settings)
    }

    @Test
    fun photosThatArriveWhileTheSheetIsOpenRaiseTheLimitWithoutLosingTheStoredNumber() = runTest(dispatcher) {
        val viewModel = opened(FakeUserPreferences(GameSettings.Custom(custom).encode()), 3, 3, 3, 3, 0, 0, 0, 0)
        assertEquals(4, viewModel.current.customRules.plantCount)

        viewModel.onAction(GameSettingsAction.OnQuizChange(List(8) { 3 }))

        assertEquals(7, viewModel.current.customRules.plantCount)
        assertEquals(0, viewModel.current.plantsLeftOut)
    }
}
