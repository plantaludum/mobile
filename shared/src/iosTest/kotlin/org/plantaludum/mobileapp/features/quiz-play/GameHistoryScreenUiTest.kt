package org.plantaludum.mobileapp.features.`quiz-play`

import androidx.compose.runtime.Composable
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.click
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.runComposeUiTest
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.plantaludum.mobileapp.core.domain.LoadFailure
import org.plantaludum.mobileapp.core.i18n.LocaleFormatter
import org.plantaludum.mobileapp.core.i18n.RelativeDay
import org.plantaludum.mobileapp.core.ui.components.LIST_LOADING_TAG
import org.plantaludum.mobileapp.core.ui.components.LIST_NEXT_PAGE_LOADING_TAG
import org.plantaludum.mobileapp.core.ui.components.LIST_NEXT_PAGE_RETRY_TAG
import org.plantaludum.mobileapp.core.ui.components.LIST_RETRY_TAG
import org.plantaludum.mobileapp.core.ui.components.PHOTO_CREDITS_BUTTON_TAG
import org.plantaludum.mobileapp.core.ui.components.PHOTO_CREDITS_SHEET_TAG
import org.plantaludum.mobileapp.core.ui.theme.PlantaludumTheme
import org.plantaludum.mobileapp.features.`quiz-play`.domain.GameLevel
import org.plantaludum.mobileapp.features.`quiz-play`.domain.GamePeriod
import org.plantaludum.mobileapp.features.`quiz-play`.domain.GameRules
import org.plantaludum.mobileapp.features.`quiz-play`.domain.GameSettings
import org.plantaludum.mobileapp.features.`quiz-play`.domain.NameDisplay
import org.plantaludum.mobileapp.features.`quiz-play`.domain.PastGame
import org.plantaludum.mobileapp.features.`quiz-play`.domain.PastGameGroup
import org.plantaludum.mobileapp.features.`quiz-play`.domain.PlantPhoto
import org.plantaludum.mobileapp.features.`quiz-play`.presentation.history.GameHistoryAction
import org.plantaludum.mobileapp.features.`quiz-play`.presentation.history.GameHistoryScreen
import org.plantaludum.mobileapp.features.`quiz-play`.presentation.history.GameHistoryState
import org.plantaludum.mobileapp.features.`quiz-play`.presentation.history.HISTORY_EXPLORE_TAG
import org.plantaludum.mobileapp.features.`quiz-play`.presentation.history.HISTORY_LIST_TAG
import org.plantaludum.mobileapp.features.`quiz-play`.presentation.history.components.pastGameTag
import plantaludum.shared.generated.resources.Res
import plantaludum.shared.generated.resources.games_day_today
import plantaludum.shared.generated.resources.games_day_yesterday
import plantaludum.shared.generated.resources.games_explore
import plantaludum.shared.generated.resources.history_cd_score
import plantaludum.shared.generated.resources.history_earlier_in_month
import plantaludum.shared.generated.resources.history_error
import plantaludum.shared.generated.resources.history_month_year
import plantaludum.shared.generated.resources.history_quiz_unavailable
import plantaludum.shared.generated.resources.history_this_week
import plantaludum.shared.generated.resources.list_loading_more
import plantaludum.shared.generated.resources.list_next_page_error
import plantaludum.shared.generated.resources.play_level_custom
import plantaludum.shared.generated.resources.play_level_expert
import plantaludum.shared.generated.resources.play_summary_plants
import plantaludum.shared.generated.resources.profile_cd_back
import plantaludum.shared.generated.resources.profile_error_network
import plantaludum.shared.generated.resources.profile_game_history
import plantaludum.shared.generated.resources.profile_game_history_empty
import plantaludum.shared.generated.resources.profile_game_history_loading
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Instant

/** The texts of the screen in the language of the simulator, read in the composition under test. */
private class HistoryTexts {
    var title = ""
    var back = ""
    var thisWeek = ""
    var earlierInDecember = ""
    var december2025 = ""
    var unavailable = ""
    var today = ""
    var yesterday = ""
    var expert = ""
    var custom = ""
    var fourPlants = ""
    var sevenOutOfEight = ""
    var oneOutOfEight = ""
    var empty = ""
    var explore = ""
    var loading = ""
    var errorNetwork = ""
    var error = ""
    var nextPageError = ""
    var loadingMore = ""

    @Composable
    fun Read() {
        title = stringResource(Res.string.profile_game_history)
        back = stringResource(Res.string.profile_cd_back)
        thisWeek = stringResource(Res.string.history_this_week)
        earlierInDecember = stringResource(Res.string.history_earlier_in_month, "décembre")
        december2025 = stringResource(Res.string.history_month_year, "Décembre", 2025)
        unavailable = stringResource(Res.string.history_quiz_unavailable)
        today = stringResource(Res.string.games_day_today)
        yesterday = stringResource(Res.string.games_day_yesterday)
        expert = stringResource(Res.string.play_level_expert)
        custom = stringResource(Res.string.play_level_custom)
        fourPlants = pluralStringResource(Res.plurals.play_summary_plants, 4, 4)
        sevenOutOfEight = pluralStringResource(Res.plurals.history_cd_score, 7, 7, 8)
        oneOutOfEight = pluralStringResource(Res.plurals.history_cd_score, 1, 1, 8)
        empty = stringResource(Res.string.profile_game_history_empty)
        explore = stringResource(Res.string.games_explore)
        loading = stringResource(Res.string.profile_game_history_loading)
        errorNetwork = stringResource(Res.string.profile_error_network)
        error = stringResource(Res.string.history_error)
        nextPageError = stringResource(Res.string.list_next_page_error)
        loadingMore = stringResource(Res.string.list_loading_more)
    }
}

/** Days chosen by the test through the end of a game: 0 today, 1 yesterday, else a date. Months are in French, as a device names them. */
private object ScriptedHistoryDays : LocaleFormatter {
    override fun countryName(isoCode: String): String? = null
    override fun formatDate(isoDate: String): String = isoDate
    override fun formatTime(isoTime: String): String? = null
    override fun monthYear(epochMillis: Long): String = ""
    override fun monthName(month: Int): String = if (month == 12) "décembre" else "novembre"
    override fun languageName(code: String): String? = null
    override fun relativeDay(epochMillis: Long, nowEpochMillis: Long): RelativeDay = when (epochMillis) {
        0L -> RelativeDay.Today
        1L -> RelativeDay.Yesterday
        else -> RelativeDay.Date("3 mars 2026")
    }
}

private fun SemanticsNodeInteraction.spoken(): List<String> = fetchSemanticsNode().config.let { config ->
    config.getOrNull(SemanticsProperties.Text).orEmpty().map { it.text } + config.getOrNull(SemanticsProperties.ContentDescription).orEmpty()
}

private fun SemanticsNodeInteraction.role() = fetchSemanticsNode().config.getOrNull(SemanticsProperties.Role)

@OptIn(ExperimentalTestApi::class)
class GameHistoryScreenUiTest {

    private fun game(id: String, day: Long, quizName: String? = "Quiz of $id", settings: GameSettings = GameSettings.Level(GameLevel.EXPERT), right: Int = 7) =
        PastGame(
            gameId = id,
            quizId = "quiz-$id",
            quizName = quizName,
            photo = quizName?.let { PlantPhoto(0, "https://example.org/$id.jpg", "Sam — CC_BY_NC", "CC_BY_NC") },
            endedAt = Instant.fromEpochMilliseconds(day),
            settings = settings,
            plantCount = 4,
            rightCount = right,
            questionCount = 8,
        )

    private val listed = GameHistoryState(
        isLoading = false,
        groups = listOf(
            PastGameGroup(GamePeriod.ThisWeek, listOf(game("g1", 0), game("g2", 1, quizName = null))),
            PastGameGroup(
                GamePeriod.EarlierThisMonth(12),
                listOf(game("g3", 2, settings = GameSettings.Custom(GameRules(4, 2, NameDisplay.BOTH, false)), right = 1)),
            ),
            PastGameGroup(GamePeriod.Month(11, year = null), listOf(game("g4", 2))),
            PastGameGroup(GamePeriod.Month(12, year = 2025), listOf(game("g5", 2))),
        ),
    )

    private fun historyTest(state: GameHistoryState, check: ComposeUiTest.(texts: HistoryTexts, actions: List<GameHistoryAction>) -> Unit) = runComposeUiTest {
        val texts = HistoryTexts()
        val actions = mutableListOf<GameHistoryAction>()
        setContent {
            texts.Read()
            // The end of a short list is in view at once: that request is not what these tests look at.
            PlantaludumTheme {
                GameHistoryScreen(state, onAction = { if (it != GameHistoryAction.OnNearEnd) actions += it }, nowEpochMillis = 0, formatter = ScriptedHistoryDays)
            }
        }
        check(texts, actions)
    }

    private fun ComposeUiTest.scrollTo(tag: String): SemanticsNodeInteraction {
        onNodeWithTag(HISTORY_LIST_TAG).performScrollToNode(hasTestTag(tag))
        return onNodeWithTag(tag)
    }

    @Test
    fun theScreenHasItsTitleAndABackControl() = historyTest(listed) { texts, actions ->
        onNodeWithText(texts.title).assertIsDisplayed()

        onNodeWithContentDescription(texts.back).assertHasClickAction().performClick()
        assertEquals(listOf<GameHistoryAction>(GameHistoryAction.OnBackClick), actions)
    }

    @Test
    fun eachPeriodHasOneTitleWhichIsAHeading() = historyTest(listed) { texts, _ ->
        listOf(texts.thisWeek, texts.earlierInDecember, "Novembre", texts.december2025).forEach { title ->
            onNodeWithTag(HISTORY_LIST_TAG).performScrollToNode(hasText(title))
            onAllNodesWithText(title).assertCountEquals(1)
            assertTrue(SemanticsProperties.Heading in onNodeWithText(title).fetchSemanticsNode().config, title)
        }
    }

    @Test
    fun aGameIsOneButtonReadWithItsPlantsAndItsRightAnswersInWords() = historyTest(listed) { texts, actions ->
        val row = scrollTo(pastGameTag("g1")).assertHasClickAction()

        assertEquals(Role.Button, row.role())
        assertEquals(listOf("Quiz of g1", listOf(texts.today, texts.expert, texts.fourPlants).joinToString(" · "), texts.sevenOutOfEight), row.spoken())
        // Advanced settings are named "Custom", and one right answer is in the singular.
        assertEquals(
            listOf("Quiz of g3", listOf("3 mars 2026", texts.custom, texts.fourPlants).joinToString(" · "), texts.oneOutOfEight),
            scrollTo(pastGameTag("g3")).spoken(),
        )

        scrollTo(pastGameTag("g1")).performClick()
        assertEquals(listOf<GameHistoryAction>(GameHistoryAction.OnGameClick("quiz-g1")), actions)
    }

    @Test
    fun anUnavailableQuizIsReadInOneGoButIsNotAButtonAndOpensNothing() = historyTest(listed) { texts, actions ->
        val row = scrollTo(pastGameTag("g2"))

        assertEquals(listOf(texts.unavailable, listOf(texts.yesterday, texts.expert, texts.fourPlants).joinToString(" · "), texts.sevenOutOfEight), row.spoken())
        assertEquals(null, row.role())
        assertFalse(SemanticsActions.OnClick in row.fetchSemanticsNode().config)
        row.performTouchInput { click() }
        assertEquals(emptyList(), actions)
    }

    @Test
    fun thePhotoCreditsListThePhotoOfEachGameUnderTheNameOfItsQuizAndNoneForAnUnavailableQuiz() = historyTest(listed) { texts, _ ->
        scrollTo(PHOTO_CREDITS_BUTTON_TAG).performClick()
        waitForIdle()

        onNodeWithTag(PHOTO_CREDITS_SHEET_TAG).assertIsDisplayed()
        onAllNodesWithText("Sam — CC BY-NC").assertCountEquals(4)
        onAllNodesWithText(texts.unavailable).assertCountEquals(1)
    }

    @Test
    fun theFirstPageShowsALoadingStateThatIsAnnounced() = historyTest(GameHistoryState()) { texts, _ ->
        assertEquals(listOf(texts.loading), onNodeWithTag(LIST_LOADING_TAG).spoken())
        onNodeWithText(texts.empty).assertDoesNotExist()
        onNodeWithTag(PHOTO_CREDITS_BUTTON_TAG).assertDoesNotExist()
    }

    @Test
    fun withoutAnyFinishedGameTheEmptyStateOffersToExplore() = historyTest(GameHistoryState(isLoading = false)) { texts, actions ->
        onNodeWithText(texts.empty).assertIsDisplayed()

        val explore = onNodeWithTag(HISTORY_EXPLORE_TAG).assertHasClickAction()
        assertEquals(listOf(texts.explore), explore.spoken())
        explore.performClick()
        assertEquals(listOf<GameHistoryAction>(GameHistoryAction.OnExploreClick), actions)
    }

    @Test
    fun eachErrorHasItsMessageAndRetry() {
        listOf(LoadFailure.NO_CONNECTION, LoadFailure.OTHER).forEach { failure ->
            historyTest(GameHistoryState(isLoading = false, failure = failure)) { texts, actions ->
                assertTrue(texts.errorNetwork != texts.error)
                val (shown, hidden) = if (failure == LoadFailure.NO_CONNECTION) texts.errorNetwork to texts.error else texts.error to texts.errorNetwork
                onNodeWithText(shown).assertIsDisplayed()
                onNodeWithText(hidden).assertDoesNotExist()
                onNodeWithText(texts.empty).assertDoesNotExist()

                onNodeWithTag(LIST_RETRY_TAG).assertHasClickAction().performClick()
                assertEquals(listOf<GameHistoryAction>(GameHistoryAction.OnRetryClick), actions)
            }
        }
    }

    @Test
    fun aNextPageThatFailedKeepsTheGamesWithRetryUnderThem() = historyTest(listed.copy(hasNextPageFailed = true)) { texts, actions ->
        scrollTo(pastGameTag("g1")).assertIsDisplayed()
        scrollTo(LIST_NEXT_PAGE_RETRY_TAG).assertHasClickAction()
        onNodeWithText(texts.nextPageError).assertIsDisplayed()

        onNodeWithTag(LIST_NEXT_PAGE_RETRY_TAG).performClick()
        assertEquals(listOf<GameHistoryAction>(GameHistoryAction.OnRetryNextPageClick), actions)
    }

    @Test
    fun aNextPageThatLoadsIsAnnouncedAtTheEndOfTheList() = historyTest(listed.copy(isLoadingNextPage = true)) { texts, _ ->
        assertEquals(listOf(texts.loadingMore), scrollTo(LIST_NEXT_PAGE_LOADING_TAG).spoken())
    }

    @Test
    fun theEndOfTheListAsksForTheNextPage() = runComposeUiTest {
        val actions = mutableListOf<GameHistoryAction>()
        setContent {
            PlantaludumTheme { GameHistoryScreen(listed, onAction = { actions += it }, nowEpochMillis = 0, formatter = ScriptedHistoryDays) }
        }
        waitForIdle()

        assertTrue(GameHistoryAction.OnNearEnd in actions)
    }
}
