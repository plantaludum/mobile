package org.plantaludum.mobileapp.features.`quiz-play`

import androidx.compose.runtime.Composable
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.runComposeUiTest
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.plantaludum.mobileapp.core.auth.model.UserProfile
import org.plantaludum.mobileapp.core.i18n.LocaleFormatter
import org.plantaludum.mobileapp.core.i18n.RelativeDay
import org.plantaludum.mobileapp.core.ui.theme.PlantaludumTheme
import org.plantaludum.mobileapp.features.`quiz-play`.domain.GameInProgress
import org.plantaludum.mobileapp.features.`quiz-play`.domain.GameLevel
import org.plantaludum.mobileapp.features.`quiz-play`.domain.GameRules
import org.plantaludum.mobileapp.features.`quiz-play`.domain.GameSettings
import org.plantaludum.mobileapp.features.`quiz-play`.domain.NameDisplay
import org.plantaludum.mobileapp.features.`quiz-play`.domain.PlantPhoto
import org.plantaludum.mobileapp.features.`quiz-play`.domain.RecentQuiz
import org.plantaludum.mobileapp.features.`quiz-play`.presentation.games.FavoriteCard
import org.plantaludum.mobileapp.features.`quiz-play`.presentation.games.GAMES_AVATAR_TAG
import org.plantaludum.mobileapp.features.`quiz-play`.presentation.games.GAMES_CREATE_TAG
import org.plantaludum.mobileapp.features.`quiz-play`.presentation.games.GAMES_LIST_TAG
import org.plantaludum.mobileapp.features.`quiz-play`.presentation.games.GamesAction
import org.plantaludum.mobileapp.features.`quiz-play`.presentation.games.GamesMessage
import org.plantaludum.mobileapp.features.`quiz-play`.presentation.games.GamesScreen
import org.plantaludum.mobileapp.features.`quiz-play`.presentation.games.GamesState
import org.plantaludum.mobileapp.features.`quiz-play`.presentation.games.components.GAMES_FAVORITES_TITLE_TAG
import org.plantaludum.mobileapp.features.`quiz-play`.presentation.games.components.GAMES_INVITATION_TAG
import org.plantaludum.mobileapp.features.`quiz-play`.presentation.games.components.GAMES_RESUME_TAG
import org.plantaludum.mobileapp.features.`quiz-play`.presentation.games.components.favoriteTag
import org.plantaludum.mobileapp.features.`quiz-play`.presentation.games.components.recentLoadingTag
import org.plantaludum.mobileapp.features.`quiz-play`.presentation.games.components.recentQuizTag
import org.plantaludum.mobileapp.features.`quiz-play`.presentation.games.components.recentReplayTag
import plantaludum.shared.generated.resources.Res
import plantaludum.shared.generated.resources.games_cd_replay
import plantaludum.shared.generated.resources.games_day_today
import plantaludum.shared.generated.resources.games_day_yesterday
import plantaludum.shared.generated.resources.games_explore
import plantaludum.shared.generated.resources.detail_play_needs_connection
import plantaludum.shared.generated.resources.games_loading
import plantaludum.shared.generated.resources.games_message_retry
import plantaludum.shared.generated.resources.games_recent_title
import plantaludum.shared.generated.resources.games_resume_caption
import plantaludum.shared.generated.resources.games_resume_progress
import plantaludum.shared.generated.resources.play_level_custom
import plantaludum.shared.generated.resources.play_level_discovery
import plantaludum.shared.generated.resources.play_level_intermediate
import plantaludum.shared.generated.resources.play_result_credits
import plantaludum.shared.generated.resources.play_summary_plants
import plantaludum.shared.generated.resources.profile_cd_open
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** The texts of the screen in the language of the simulator, read in the composition under test. */
private class GamesTexts {
    var caption = ""
    var progress = ""
    var intermediate = ""
    var discovery = ""
    var custom = ""
    var today = ""
    var yesterday = ""
    var recentTitle = ""
    var replayB = ""
    var loading = ""
    var explore = ""
    var credits = ""
    var eightPlants = ""
    var tryAgain = ""
    var needsConnection = ""
    var openProfile = ""

    @Composable
    fun Read() {
        caption = stringResource(Res.string.games_resume_caption)
        progress = stringResource(Res.string.games_resume_progress, 3, 16)
        intermediate = stringResource(Res.string.play_level_intermediate)
        discovery = stringResource(Res.string.play_level_discovery)
        custom = stringResource(Res.string.play_level_custom)
        today = stringResource(Res.string.games_day_today)
        yesterday = stringResource(Res.string.games_day_yesterday)
        recentTitle = stringResource(Res.string.games_recent_title)
        replayB = stringResource(Res.string.games_cd_replay, "Quiz b")
        loading = stringResource(Res.string.games_loading)
        explore = stringResource(Res.string.games_explore)
        credits = stringResource(Res.string.play_result_credits)
        eightPlants = pluralStringResource(Res.plurals.play_summary_plants, 8, 8)
        tryAgain = stringResource(Res.string.games_message_retry)
        needsConnection = stringResource(Res.string.detail_play_needs_connection)
        openProfile = stringResource(Res.string.profile_cd_open)
    }
}

/** Days chosen by the test through `endedAt`: 0 today, 1 yesterday, 2 a day of the week, else a date. */
private object ScriptedDays : LocaleFormatter {
    override fun countryName(isoCode: String): String? = null
    override fun formatDate(isoDate: String): String = isoDate
    override fun formatTime(isoTime: String): String? = null
    override fun monthYear(epochMillis: Long): String = ""
    override fun monthName(month: Int): String = ""
    override fun relativeDay(epochMillis: Long, nowEpochMillis: Long): RelativeDay = when (epochMillis) {
        0L -> RelativeDay.Today
        1L -> RelativeDay.Yesterday
        2L -> RelativeDay.Weekday("Lundi")
        else -> RelativeDay.Date("3 mars 2026")
    }
}

@OptIn(ExperimentalTestApi::class)
class GamesScreenUiTest {

    private val photo = PlantPhoto(1, "https://example.org/1.jpg", "Adrian Matala", "CC_BY_NC")
    private val profile = UserProfile("alex", "Alex Martin", "alex", null, null, "Alex", "Martin")
    private val intermediate = GameSettings.Level(GameLevel.INTERMEDIATE)

    private val game = GameInProgress("g1", "q1", "Plantes médicinales", questionNumber = 3, questionCount = 16, settings = intermediate, photo = photo)

    private fun recent(quizId: String, endedAt: Long, settings: GameSettings = intermediate) =
        RecentQuiz("game-$quizId", quizId, "Quiz $quizId", endedAt, settings, rightCount = 13, questionCount = 16, photo = photo)

    private val full = GamesState(
        areGamesLoaded = true,
        profile = profile,
        gameInProgress = game,
        favorites = listOf(FavoriteCard("f1", "Fleurs des Alpes", 8, photo), FavoriteCard("f2", "Arbres", 3, photo = null)),
        recentQuizzes = listOf(
            recent("a", 0),
            recent("b", 1, GameSettings.Level(GameLevel.DISCOVERY)),
            recent("c", 2, GameSettings.Custom(GameRules(6, 2, NameDisplay.COMMON, timeLimited = true))),
            recent("d", 3),
            recent("e", 3),
            recent("f", 3),
        ),
    )

    private fun gamesTest(state: GamesState, check: ComposeUiTest.(texts: GamesTexts, actions: List<GamesAction>) -> Unit) = runComposeUiTest {
        val texts = GamesTexts()
        val actions = mutableListOf<GamesAction>()
        setContent {
            texts.Read()
            PlantaludumTheme { GamesScreen(state, onAction = { actions += it }, nowEpochMillis = 0, formatter = ScriptedDays) }
        }
        check(texts, actions)
    }

    private fun SemanticsNodeInteraction.spoken(): List<String> = fetchSemanticsNode().config.let { config ->
        config.getOrNull(SemanticsProperties.Text).orEmpty().map { it.text } + config.getOrNull(SemanticsProperties.ContentDescription).orEmpty()
    }

    private fun SemanticsNodeInteraction.isButton() = fetchSemanticsNode().config.getOrNull(SemanticsProperties.Role) == Role.Button

    private fun ComposeUiTest.scrollTo(tag: String): SemanticsNodeInteraction {
        onNodeWithTag(GAMES_LIST_TAG).performScrollToNode(hasTestTag(tag))
        return onNodeWithTag(tag)
    }

    @Test
    fun theResumeCardIsOneButtonWithTheQuizTheQuestionAndTheLevel() = gamesTest(full) { texts, actions ->
        val card = onNodeWithTag(GAMES_RESUME_TAG).assertIsDisplayed().assertHasClickAction()

        assertTrue(card.isButton())
        val spoken = card.spoken()
        assertTrue(texts.caption in spoken, "$spoken")
        assertTrue("Plantes médicinales" in spoken, "$spoken")
        assertTrue("${texts.progress} · ${texts.intermediate}" in spoken, "$spoken")
        // The credit of the photo, and nothing else: no name of the plant of the question.
        assertEquals(4, spoken.size, "$spoken")
        assertTrue(spoken.any { "Adrian Matala" in it }, "$spoken")

        card.performClick()
        assertEquals(listOf<GamesAction>(GamesAction.OnResumeClick), actions)
    }

    @Test
    fun theResumeCardSaysThatItIsCheckingAndCannotBeTappedAgain() = gamesTest(full.copy(isResuming = true)) { texts, _ ->
        val card = onNodeWithTag(GAMES_RESUME_TAG).assertIsNotEnabled()

        assertEquals(texts.loading, card.fetchSemanticsNode().config.getOrNull(SemanticsProperties.StateDescription))
    }

    @Test
    fun aRecentQuizIsOneButtonWithItsNameItsDayAndItsLevelThatOpensItsDetail() = gamesTest(full) { texts, actions ->
        val today = scrollTo(recentQuizTag("a")).assertHasClickAction()
        assertTrue(today.isButton())
        assertEquals(listOf("Quiz a", "${texts.today} · ${texts.intermediate}"), today.spoken())

        assertEquals(listOf("Quiz b", "${texts.yesterday} · ${texts.discovery}"), scrollTo(recentQuizTag("b")).spoken())
        assertEquals(listOf("Quiz c", "Lundi · ${texts.custom}"), scrollTo(recentQuizTag("c")).spoken())
        assertEquals(listOf("Quiz d", "3 mars 2026 · ${texts.intermediate}"), scrollTo(recentQuizTag("d")).spoken())

        scrollTo(recentQuizTag("b")).performClick()
        assertEquals(listOf<GamesAction>(GamesAction.OnRecentQuizClick("b")), actions)
    }

    @Test
    fun theReplayButtonIsItsOwnTargetNamedAfterItsQuiz() = gamesTest(full) { texts, actions ->
        scrollTo(recentQuizTag("b"))
        val replay = onNodeWithTag(recentReplayTag("b")).assertHasClickAction()

        assertEquals(listOf(texts.replayB), replay.spoken())
        // Not a touch: the row scrolled to sits at the bottom of the list, under the create button.
        replay.performSemanticsAction(SemanticsActions.OnClick)
        assertEquals(listOf<GamesAction>(GamesAction.OnReplayClick("b")), actions)
    }

    @Test
    fun aRecentQuizThatLoadsShowsAProgressIndicatorInPlaceOfItsReplayButton() = gamesTest(full.copy(loadingQuizId = "a")) { texts, _ ->
        scrollTo(recentQuizTag("a"))

        onNodeWithTag(recentReplayTag("a"), useUnmergedTree = true).assertDoesNotExist()
        assertEquals(listOf(texts.loading), onNodeWithTag(recentLoadingTag("a"), useUnmergedTree = true).spoken())
        onNodeWithTag(recentReplayTag("b"), useUnmergedTree = true).assertExists()
    }

    @Test
    fun theSectionTitlesAreHeadingsAndTheFavoritesTitleOpensTheirScreen() = gamesTest(full) { texts, actions ->
        val favoritesTitle = scrollTo(GAMES_FAVORITES_TITLE_TAG).assertHasClickAction()
        assertTrue(SemanticsProperties.Heading in favoritesTitle.fetchSemanticsNode().config)

        onNodeWithTag(GAMES_LIST_TAG).performScrollToNode(hasText(texts.recentTitle))
        assertTrue(SemanticsProperties.Heading in onNodeWithText(texts.recentTitle).fetchSemanticsNode().config)

        scrollTo(GAMES_FAVORITES_TITLE_TAG).performClick()
        assertEquals(listOf<GamesAction>(GamesAction.OnFavoritesClick), actions)
    }

    @Test
    fun aFavoriteIsOneButtonWithItsNameAndItsNumberOfPlants() = gamesTest(full) { texts, actions ->
        val favorite = scrollTo(favoriteTag("f1")).assertHasClickAction()

        assertEquals(listOf("Fleurs des Alpes", texts.eightPlants), favorite.spoken())
        favorite.performClick()
        assertEquals(listOf<GamesAction>(GamesAction.OnFavoriteClick("f1")), actions)
    }

    @Test
    fun aSignedInUserHasAnAvatarAndACreationButton() = gamesTest(full) { texts, actions ->
        // The initials are not read: the avatar is announced by what it does.
        assertEquals(listOf(texts.openProfile), onNodeWithTag(GAMES_AVATAR_TAG).spoken())
        onNodeWithTag(GAMES_AVATAR_TAG).assertIsDisplayed().performClick()
        onNodeWithTag(GAMES_CREATE_TAG).assertIsDisplayed().performClick()

        assertEquals(listOf(GamesAction.OnProfileClick, GamesAction.OnCreateQuizClick), actions)
    }

    @Test
    fun aGuestHasAnAvatarThatOpensTheProfileNoCreationButtonAndTheSameContent() = gamesTest(full.copy(profile = null)) { texts, actions ->
        val avatar = onNodeWithTag(GAMES_AVATAR_TAG).assertIsDisplayed().assertHasClickAction()
        assertTrue(avatar.isButton())
        assertEquals(listOf(texts.openProfile), avatar.spoken())
        avatar.performClick()
        assertEquals(listOf<GamesAction>(GamesAction.OnProfileClick), actions)
        onNodeWithTag(GAMES_CREATE_TAG).assertDoesNotExist()

        onNodeWithTag(GAMES_RESUME_TAG).assertIsDisplayed()
        scrollTo(recentQuizTag("a")).assertIsDisplayed()
        onNodeWithTag(GAMES_INVITATION_TAG).assertDoesNotExist()
    }

    @Test
    fun theCreationButtonDoesNotCoverTheLastItemAtTheEndOfTheList() = gamesTest(full) { texts, _ ->
        onNodeWithTag(GAMES_LIST_TAG).performScrollToNode(hasText(texts.credits) and hasClickAction())
        waitForIdle()

        val last = onNode(hasText(texts.credits) and hasClickAction()).assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        val button = onNodeWithTag(GAMES_CREATE_TAG).fetchSemanticsNode().boundsInRoot
        assertTrue(last.bottom <= button.top, "last item $last under the button $button")
    }

    @Test
    fun nothingPlayedShowsTheInvitationWhichOpensExplore() = gamesTest(GamesState(areGamesLoaded = true)) { texts, actions ->
        onNodeWithTag(GAMES_INVITATION_TAG).assertIsDisplayed()
        onNodeWithTag(GAMES_RESUME_TAG).assertDoesNotExist()
        onNodeWithText(texts.recentTitle).assertDoesNotExist()

        onNode(hasText(texts.explore) and hasClickAction()).performClick()
        assertEquals(listOf<GamesAction>(GamesAction.OnExploreClick), actions)
    }

    @Test
    fun aFirstGameInProgressShowsOnlyItsCard() = gamesTest(GamesState(areGamesLoaded = true, gameInProgress = game)) { texts, _ ->
        onNodeWithTag(GAMES_RESUME_TAG).assertIsDisplayed()
        onNodeWithTag(GAMES_INVITATION_TAG).assertDoesNotExist()
        onNodeWithText(texts.recentTitle).assertDoesNotExist()
        onNodeWithTag(GAMES_FAVORITES_TITLE_TAG).assertDoesNotExist()
    }

    @Test
    fun aMessageIsShownAndStaysOnScreen() = gamesTest(full.copy(message = GamesMessage.NEEDS_CONNECTION)) { texts, actions ->
        waitUntil(timeoutMillis = 5_000) { onAllNodes(hasText(texts.needsConnection)).fetchSemanticsNodes().isNotEmpty() }

        onNodeWithText(texts.needsConnection).assertIsDisplayed()
        // The message is cleared once the snackbar has left, not while it is shown.
        assertTrue(actions.isEmpty(), "$actions")
    }

    @Test
    fun nothingIsShownBeforeTheGamesAreRead() = gamesTest(GamesState()) { _, _ ->
        onNodeWithTag(GAMES_INVITATION_TAG).assertDoesNotExist()
        onNodeWithTag(GAMES_RESUME_TAG).assertDoesNotExist()
    }
}
