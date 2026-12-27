package org.plantaludum.mobileapp.integration.features.shell

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.AndroidComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import org.plantaludum.mobileapp.app.AppNavHost
import org.plantaludum.mobileapp.app.Route
import org.plantaludum.mobileapp.app.shell.AppShell
import org.plantaludum.mobileapp.app.shell.TopLevelDestination
import org.plantaludum.mobileapp.features.explore.presentation.feed.FEED_LIST_TAG
import org.plantaludum.mobileapp.features.`quiz-play`.presentation.games.GAMES_LIST_TAG
import org.plantaludum.mobileapp.features.search.presentation.search.SEARCH_LIST_TAG
import org.plantaludum.mobileapp.integration.harness.IntegrationTestScope
import org.plantaludum.mobileapp.integration.harness.awaitSelectedTab
import org.plantaludum.mobileapp.integration.harness.integrationTest
import org.plantaludum.mobileapp.integration.harness.tapTab
import plantaludum.shared.generated.resources.Res
import plantaludum.shared.generated.resources.search_invitation
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** The system back, which only Android has on the first screen of a tab. */
@OptIn(ExperimentalTestApi::class)
class TabBackTest {

    private val IntegrationTestScope.activity: ComponentActivity
        get() = checkNotNull((ui as AndroidComposeUiTest<*>).activity)

    private fun IntegrationTestScope.pressBack() {
        ui.waitForIdle()
        ui.runOnUiThread { activity.onBackPressedDispatcher.onBackPressed() }
        ui.waitForIdle()
    }

    private fun IntegrationTestScope.assertBackLeavesTheApp() {
        assertFalse(activity.isFinishing)
        pressBack()
        assertTrue(activity.isFinishing)
    }

    @Test
    fun backFromTheSearchShowsTheListAndForgetsTheSearch() =
        integrationTest(longFeedReply(), searchReply()) {
            setScreen { AppShell() }
            openSearch()
            searchQuizzes()

            pressBack()

            awaitTag(FEED_LIST_TAG)
            awaitNoTag(SEARCH_LIST_TAG)
            awaitSelectedTab(TopLevelDestination.Explore)
            openSearch()
            awaitText(Res.string.search_invitation)
            awaitNoText(SEARCH_TERM)
            awaitCalls(2)
        }

    @Test
    fun backFromGamesShowsTheQuizLeftOpenInExploreThenTheList() =
        integrationTest(longFeedReply(), detailReply(1)) {
            setScreen { AppShell() }
            awaitTag(FEED_LIST_TAG)
            openQuiz(1)
            awaitDetail(FEED_LIST_TAG)
            tapTab(TopLevelDestination.Games)
            awaitTag(GAMES_LIST_TAG)

            pressBack()

            awaitDetail(GAMES_LIST_TAG)
            awaitSelectedTab(TopLevelDestination.Explore)
            pressBack()
            awaitList(FEED_LIST_TAG)
            assertBackLeavesTheApp()
        }

    @Test
    fun gamesLeftWithBackKeepsItsPosition() =
        integrationTest(longFeedReply()) {
            storeFinishedGames()
            setScreen { AppShell() }
            awaitTag(FEED_LIST_TAG)
            tapTab(TopLevelDestination.Games)
            awaitText(quizName(FINISHED_GAME_COUNT))
            awaitNoTag(FEED_LIST_TAG)
            val top = scrollToQuiz(GAMES_LIST_TAG, 1)

            pressBack()
            awaitTag(FEED_LIST_TAG)
            awaitNoTag(GAMES_LIST_TAG)
            tapTab(TopLevelDestination.Games)
            awaitTag(GAMES_LIST_TAG)
            awaitNoTag(FEED_LIST_TAG)

            awaitQuizAt(1, top)
        }

    @Test
    fun backShowsExploreWhateverTheTabsVisitedAndTheTapsOnThem() =
        integrationTest(longFeedReply()) {
            setScreen { AppShell() }
            awaitTag(FEED_LIST_TAG)
            tapTab(TopLevelDestination.Games)
            awaitSelectedTab(TopLevelDestination.Games)
            tapTab(TopLevelDestination.Profile)
            awaitSelectedTab(TopLevelDestination.Profile)
            repeat(3) { tapTab(TopLevelDestination.Profile) }
            awaitNoTag(FEED_LIST_TAG)

            pressBack()

            awaitTag(FEED_LIST_TAG)
            awaitSelectedTab(TopLevelDestination.Explore)
            assertBackLeavesTheApp()
        }

    @Test
    fun backLeavesTheAppAfterATapOnExploreFromAnInnerScreen() =
        integrationTest(longFeedReply(), detailReply(1)) {
            setScreen { AppShell() }
            awaitTag(FEED_LIST_TAG)
            openQuiz(1)
            awaitDetail(FEED_LIST_TAG)

            tapTab(TopLevelDestination.Explore)

            awaitList(FEED_LIST_TAG)
            assertBackLeavesTheApp()
        }

    @Test
    fun backFromTheProfileShownAfterASignInShowsExplore() =
        integrationTest(longFeedReply(), longFeedReply(), acceptedConsentReply(), ambient = signedInReplies(NEW_ACCOUNT)) {
            app.storeConsent(true)
            setScreen { AppNavHost(startDestination = Route.Main()) }
            awaitTag(FEED_LIST_TAG)
            logInFromTheSettings()
            awaitProfileOfTheNewAccount()

            pressBack()

            awaitTag(FEED_LIST_TAG)
            awaitSelectedTab(TopLevelDestination.Explore)
            assertBackLeavesTheApp()
        }
}
