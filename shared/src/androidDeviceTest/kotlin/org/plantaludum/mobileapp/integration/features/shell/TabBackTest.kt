package org.plantaludum.mobileapp.integration.features.shell

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.AndroidComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import org.plantaludum.mobileapp.app.shell.AppShell
import org.plantaludum.mobileapp.app.shell.TopLevelDestination
import org.plantaludum.mobileapp.app.shell.drawer.DRAWER_SETTINGS_TAG
import org.plantaludum.mobileapp.features.explore.presentation.feed.FEED_LIST_TAG
import org.plantaludum.mobileapp.features.`quiz-play`.presentation.games.GAMES_LIST_TAG
import org.plantaludum.mobileapp.features.`quiz-play`.presentation.games.GAMES_MENU_TAG
import org.plantaludum.mobileapp.features.search.presentation.search.SEARCH_LIST_TAG
import org.plantaludum.mobileapp.integration.harness.IntegrationTestScope
import org.plantaludum.mobileapp.integration.harness.awaitSelectedTab
import org.plantaludum.mobileapp.integration.harness.integrationTest
import org.plantaludum.mobileapp.integration.harness.tapTab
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
    fun aSearchLeftWithBackKeepsItsTextAndItsResults() =
        integrationTest(longFeedReply(), searchReply()) {
            setScreen { AppShell() }
            awaitTag(FEED_LIST_TAG)
            tapTab(TopLevelDestination.Search)
            searchQuizzes()
            val top = scrollToQuiz(SEARCH_LIST_TAG, 15)

            pressBack()
            awaitTag(FEED_LIST_TAG)
            awaitNoTag(SEARCH_LIST_TAG)
            awaitSelectedTab(TopLevelDestination.Explore)
            tapTab(TopLevelDestination.Search)

            awaitTag(SEARCH_LIST_TAG)
            awaitNoTag(FEED_LIST_TAG)
            awaitText(SEARCH_TERM)
            awaitQuizAt(15, top)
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
    fun theFirstBackClosesTheDrawerOfGamesAndTheSecondShowsExplore() =
        integrationTest(longFeedReply()) {
            setScreen { AppShell() }
            awaitTag(FEED_LIST_TAG)
            tapTab(TopLevelDestination.Games)
            awaitTag(GAMES_MENU_TAG)
            awaitNoTag(FEED_LIST_TAG)
            onNodeWithTag(GAMES_MENU_TAG).performClick()
            awaitTag(DRAWER_SETTINGS_TAG)

            pressBack()
            awaitNoTag(DRAWER_SETTINGS_TAG)
            awaitTag(GAMES_LIST_TAG)
            awaitSelectedTab(TopLevelDestination.Games)

            pressBack()
            awaitTag(FEED_LIST_TAG)
            awaitNoTag(GAMES_LIST_TAG)
        }

    @Test
    fun backShowsExploreWhateverTheTabsVisitedAndTheTapsOnThem() =
        integrationTest(longFeedReply()) {
            setScreen { AppShell() }
            awaitTag(FEED_LIST_TAG)
            tapTab(TopLevelDestination.Ranking)
            awaitSelectedTab(TopLevelDestination.Ranking)
            tapTab(TopLevelDestination.Biodex)
            awaitSelectedTab(TopLevelDestination.Biodex)
            repeat(3) { tapTab(TopLevelDestination.Biodex) }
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
}
