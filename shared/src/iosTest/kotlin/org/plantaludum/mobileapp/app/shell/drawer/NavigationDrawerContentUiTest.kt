package org.plantaludum.mobileapp.app.shell.drawer

import androidx.compose.runtime.Composable
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.runComposeUiTest
import org.jetbrains.compose.resources.stringResource
import org.plantaludum.mobileapp.core.auth.model.UserProfile
import org.plantaludum.mobileapp.core.ui.theme.PlantaludumTheme
import plantaludum.shared.generated.resources.Res
import plantaludum.shared.generated.resources.create_menu_quiz
import plantaludum.shared.generated.resources.drawer_favorites
import plantaludum.shared.generated.resources.drawer_feedback
import plantaludum.shared.generated.resources.drawer_username_view_profile
import plantaludum.shared.generated.resources.drawer_view_profile
import plantaludum.shared.generated.resources.games_recent_title
import plantaludum.shared.generated.resources.profile_game_history
import plantaludum.shared.generated.resources.profile_guest_device
import plantaludum.shared.generated.resources.profile_guest_name
import plantaludum.shared.generated.resources.profile_log_in
import plantaludum.shared.generated.resources.profile_my_quizzes
import plantaludum.shared.generated.resources.settings_title
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** The texts of the drawer in the language of the simulator, read in the composition under test. */
private class DrawerTexts {
    var favorites = ""
    var myQuizzes = ""
    var gameHistory = ""
    var createQuiz = ""
    var recentTitle = ""
    var settings = ""
    var feedback = ""
    var viewProfile = ""
    var usernameViewProfile = ""
    var guest = ""
    var guestDevice = ""
    var logIn = ""

    @Composable
    fun Read() {
        favorites = stringResource(Res.string.drawer_favorites)
        myQuizzes = stringResource(Res.string.profile_my_quizzes)
        gameHistory = stringResource(Res.string.profile_game_history)
        createQuiz = stringResource(Res.string.create_menu_quiz)
        recentTitle = stringResource(Res.string.games_recent_title)
        settings = stringResource(Res.string.settings_title)
        feedback = stringResource(Res.string.drawer_feedback)
        viewProfile = stringResource(Res.string.drawer_view_profile)
        usernameViewProfile = stringResource(Res.string.drawer_username_view_profile, "alex")
        guest = stringResource(Res.string.profile_guest_name)
        guestDevice = stringResource(Res.string.profile_guest_device)
        logIn = stringResource(Res.string.profile_log_in)
    }
}

@OptIn(ExperimentalTestApi::class)
class NavigationDrawerContentUiTest {

    private val alex = UserProfile("user-a", "Alex Martin", "alex", null, null, "Alex", "Martin")
    private val quizzes = listOf(DrawerQuiz("q1", "Park trees"), DrawerQuiz("q2", "Alpine flora"), DrawerQuiz("q3", "Wild orchids"))
    private val account = NavigationDrawerState(profile = alex, recentQuizzes = quizzes)
    private val guest = NavigationDrawerState(recentQuizzes = quizzes)

    private val accountEntries =
        listOf(DRAWER_FAVORITES_TAG, DRAWER_MY_QUIZZES_TAG, DRAWER_GAME_HISTORY_TAG, DRAWER_CREATE_QUIZ_TAG)

    private fun drawerTest(
        state: NavigationDrawerState,
        check: ComposeUiTest.(texts: DrawerTexts, actions: List<NavigationDrawerAction>) -> Unit,
    ) = runComposeUiTest {
        val texts = DrawerTexts()
        val actions = mutableListOf<NavigationDrawerAction>()
        setContent {
            texts.Read()
            PlantaludumTheme { NavigationDrawerContent(state, onAction = { actions += it }) }
        }
        check(texts, actions)
    }

    private fun SemanticsNodeInteraction.texts(): List<String> =
        fetchSemanticsNode().config.getOrNull(SemanticsProperties.Text).orEmpty().map { it.text }

    private fun SemanticsNodeInteraction.descriptions(): List<String> =
        fetchSemanticsNode().config.getOrNull(SemanticsProperties.ContentDescription).orEmpty()

    private fun SemanticsNodeInteraction.role(): Role? = fetchSemanticsNode().config.getOrNull(SemanticsProperties.Role)

    private fun SemanticsNodeInteraction.top(): Float = fetchSemanticsNode().boundsInRoot.top

    private fun ComposeUiTest.assertInOrder(tags: List<String>) {
        val tops = tags.map { onNodeWithTag(it).top() }
        assertEquals(tops.sorted(), tops, "order of $tags")
    }

    @Test
    fun anAccountSeesItsHeaderItsEntriesTheRecentQuizzesAndTheSettingsInOrder() = drawerTest(account) { texts, _ ->
        assertInOrder(
            listOf(DRAWER_HEADER_TAG) + accountEntries + DRAWER_RECENT_TITLE_TAG + quizzes.map { drawerRecentQuizTag(it.quizId) } +
                DRAWER_FEEDBACK_TAG + DRAWER_SETTINGS_TAG,
        )
        assertEquals(listOf(texts.favorites), onNodeWithTag(DRAWER_FAVORITES_TAG).texts())
        assertEquals(listOf(texts.gameHistory), onNodeWithTag(DRAWER_GAME_HISTORY_TAG).texts())
        assertEquals(listOf(texts.createQuiz), onNodeWithTag(DRAWER_CREATE_QUIZ_TAG).texts())
        assertEquals(listOf(texts.feedback), onNodeWithTag(DRAWER_FEEDBACK_TAG).texts())
        assertEquals(listOf(texts.settings), onNodeWithTag(DRAWER_SETTINGS_TAG).texts())
        onNodeWithTag(DRAWER_LOG_IN_TAG).assertDoesNotExist()
    }

    @Test
    fun aGuestSeesTheGuestHeaderLogInFavoritesTheRecentQuizzesAndTheSettingsOnly() = drawerTest(guest) { texts, _ ->
        assertInOrder(listOf(DRAWER_HEADER_TAG, DRAWER_LOG_IN_TAG, DRAWER_FAVORITES_TAG, DRAWER_RECENT_TITLE_TAG, DRAWER_FEEDBACK_TAG, DRAWER_SETTINGS_TAG))
        assertEquals(listOf(texts.feedback), onNodeWithTag(DRAWER_FEEDBACK_TAG).texts())
        assertEquals(listOf(texts.guest, texts.guestDevice), onNodeWithTag(DRAWER_HEADER_TAG).texts())
        assertEquals(listOf(texts.logIn), onNodeWithTag(DRAWER_LOG_IN_TAG).texts())
        onNodeWithTag(DRAWER_MY_QUIZZES_TAG).assertDoesNotExist()
        onNodeWithTag(DRAWER_GAME_HISTORY_TAG).assertDoesNotExist()
        onNodeWithTag(DRAWER_CREATE_QUIZ_TAG).assertDoesNotExist()
    }

    @Test
    fun theSectionIsLeftOutWithoutAFinishedGame() = drawerTest(NavigationDrawerState(profile = alex)) { texts, _ ->
        onNodeWithTag(DRAWER_RECENT_TITLE_TAG).assertDoesNotExist()
        onAllNodesWithText(texts.recentTitle).assertCountEquals(0)
        onNodeWithTag(DRAWER_SETTINGS_TAG).assertExists()
    }

    @Test
    fun theHeaderIsOneButtonThatOpensTheProfile() = drawerTest(account) { texts, actions ->
        val header = onNodeWithTag(DRAWER_HEADER_TAG)

        assertEquals(Role.Button, header.role())
        assertEquals(listOf("Alex Martin", texts.usernameViewProfile), header.texts())
        assertEquals(emptyList(), header.descriptions())
        header.performClick()
        assertEquals(listOf<NavigationDrawerAction>(NavigationDrawerAction.OnHeaderClick), actions)
    }

    @Test
    fun anAccountWithoutAnotherNameShowsItsUsernameOnce() =
        drawerTest(NavigationDrawerState(profile = alex.copy(name = null))) { texts, _ ->
            assertEquals(listOf("alex", texts.viewProfile), onNodeWithTag(DRAWER_HEADER_TAG).texts())
        }

    @Test
    fun myQuizzesIsAnnouncedOnceAsAButtonWithoutItsIcon() = drawerTest(account) { texts, _ ->
        val entry = onNodeWithTag(DRAWER_MY_QUIZZES_TAG)

        assertEquals(Role.Button, entry.role())
        assertEquals(listOf(texts.myQuizzes), entry.texts())
        assertEquals(emptyList(), entry.descriptions())
        onAllNodesWithText(texts.myQuizzes).assertCountEquals(1)
    }

    @Test
    fun recentlyPlayedIsAHeadingAndItsQuizzesAreButtonsWithTheirTitle() = drawerTest(account) { texts, _ ->
        val title = onNodeWithTag(DRAWER_RECENT_TITLE_TAG)

        assertTrue(SemanticsProperties.Heading in title.fetchSemanticsNode().config)
        assertEquals(listOf(texts.recentTitle), title.texts())
        quizzes.forEach { quiz ->
            val entry = onNodeWithTag(drawerRecentQuizTag(quiz.quizId))
            assertEquals(Role.Button, entry.role())
            assertEquals(listOf(quiz.title), entry.texts())
            assertEquals(emptyList(), entry.descriptions())
        }
    }

    @Test
    fun noEntryIsMarkedAsSelected() = drawerTest(account) { _, _ ->
        (accountEntries + DRAWER_FEEDBACK_TAG + DRAWER_SETTINGS_TAG).forEach { tag ->
            assertFalse(SemanticsProperties.Selected in onNodeWithTag(tag).fetchSemanticsNode().config, tag)
        }
    }

    @Test
    fun eachEntrySendsItsAction() = drawerTest(account) { _, actions ->
        (accountEntries + drawerRecentQuizTag("q2") + DRAWER_FEEDBACK_TAG + DRAWER_SETTINGS_TAG).forEach { onNodeWithTag(it).performClick() }

        assertEquals(
            listOf(
                NavigationDrawerAction.OnFavoritesClick,
                NavigationDrawerAction.OnMyQuizzesClick,
                NavigationDrawerAction.OnGameHistoryClick,
                NavigationDrawerAction.OnCreateQuizClick,
                NavigationDrawerAction.OnRecentQuizClick("q2"),
                NavigationDrawerAction.OnFeedbackClick,
                NavigationDrawerAction.OnSettingsClick,
            ),
            actions,
        )
    }

    @Test
    fun logInSendsItsAction() = drawerTest(guest) { _, actions ->
        onNodeWithTag(DRAWER_LOG_IN_TAG).performClick()

        assertEquals(listOf<NavigationDrawerAction>(NavigationDrawerAction.OnLogInClick), actions)
    }
}
