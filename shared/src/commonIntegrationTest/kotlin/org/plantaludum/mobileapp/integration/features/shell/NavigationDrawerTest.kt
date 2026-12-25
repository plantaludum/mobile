package org.plantaludum.mobileapp.integration.features.shell

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import org.plantaludum.mobileapp.app.shell.AppShell
import org.plantaludum.mobileapp.app.shell.drawer.DRAWER_CREATE_QUIZ_TAG
import org.plantaludum.mobileapp.app.shell.drawer.DRAWER_FAVORITES_TAG
import org.plantaludum.mobileapp.app.shell.drawer.DRAWER_GAME_HISTORY_TAG
import org.plantaludum.mobileapp.app.shell.drawer.DRAWER_LOG_IN_TAG
import org.plantaludum.mobileapp.app.shell.drawer.DRAWER_MY_QUIZZES_TAG
import org.plantaludum.mobileapp.app.shell.drawer.DRAWER_SETTINGS_TAG
import org.plantaludum.mobileapp.features.explore.presentation.feed.FEED_MENU_TAG
import org.plantaludum.mobileapp.integration.harness.FEED_PATH
import org.plantaludum.mobileapp.integration.harness.IntegrationTestScope
import org.plantaludum.mobileapp.integration.harness.Reply
import org.plantaludum.mobileapp.integration.harness.finishedGamesPath
import org.plantaludum.mobileapp.integration.harness.gameJson
import org.plantaludum.mobileapp.integration.harness.integrationTest
import org.plantaludum.mobileapp.integration.harness.pageJson
import org.plantaludum.mobileapp.integration.harness.shellSyncReplies
import plantaludum.shared.generated.resources.Res
import plantaludum.shared.generated.resources.profile_cd_back
import kotlin.test.Test

private const val USER = "u1"

class NavigationDrawerTest {

    private fun IntegrationTestScope.awaitTag(tag: String) {
        waitUntil { onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty() }
        onNodeWithTag(tag).assertIsDisplayed()
    }

    private fun IntegrationTestScope.awaitNoTag(tag: String) =
        waitUntil { onAllNodesWithTag(tag).fetchSemanticsNodes().isEmpty() }

    private fun IntegrationTestScope.openDrawer() {
        awaitTag(FEED_MENU_TAG)
        // The closed drawer offers nothing, to a finder as to a screen reader.
        awaitNoTag(DRAWER_SETTINGS_TAG)
        onNodeWithTag(FEED_MENU_TAG).performClick()
        awaitTag(DRAWER_SETTINGS_TAG)
    }

    @Test
    fun aSignedInUserOpensTheGameHistoryFromTheDrawerOfExploreAndComesBackToExplore() {
        integrationTest(
            Reply(FEED_PATH, pageJson(emptyList())),
            Reply(finishedGamesPath(size = 20), pageJson(listOf(gameJson("g1", quizName = "Prairie")))),
            ambient = shellSyncReplies(USER),
        ) {
            app.signIn(USER, username = "alex")
            setScreen { AppShell() }

            openDrawer()
            awaitTag(DRAWER_MY_QUIZZES_TAG)
            onNodeWithTag(DRAWER_GAME_HISTORY_TAG).performClick()

            awaitText("Prairie")
            awaitNoTag(DRAWER_SETTINGS_TAG)

            onNodeWithContentDescription(label(Res.string.profile_cd_back)).performClick()

            awaitTag(FEED_MENU_TAG)
            awaitNoText("Prairie")
            awaitNoTag(DRAWER_SETTINGS_TAG)
        }
    }

    @Test
    fun aGuestSeesNeitherMyQuizzesNorTheGameHistoryInTheDrawerAndSwipesItClosedAndOpen() {
        integrationTest(Reply(FEED_PATH, pageJson(emptyList()))) {
            setScreen { AppShell() }

            openDrawer()

            awaitTag(DRAWER_LOG_IN_TAG)
            awaitTag(DRAWER_FAVORITES_TAG)
            awaitNoTag(DRAWER_MY_QUIZZES_TAG)
            awaitNoTag(DRAWER_GAME_HISTORY_TAG)
            awaitNoTag(DRAWER_CREATE_QUIZ_TAG)

            onRoot().performTouchInput { swipeLeft() }
            awaitNoTag(DRAWER_SETTINGS_TAG)

            onRoot().performTouchInput { swipeRight() }
            awaitTag(DRAWER_SETTINGS_TAG)
        }
    }
}
