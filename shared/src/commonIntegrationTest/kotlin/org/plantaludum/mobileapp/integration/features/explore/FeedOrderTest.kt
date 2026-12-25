package org.plantaludum.mobileapp.integration.features.explore

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import org.koin.compose.viewmodel.koinViewModel
import org.plantaludum.mobileapp.core.ui.components.CONNECTION_OFFLINE_ICON_TAG
import org.plantaludum.mobileapp.features.explore.presentation.feed.FeedScreenRoot
import org.plantaludum.mobileapp.integration.harness.FEED_PATH
import org.plantaludum.mobileapp.integration.harness.IntegrationTestScope
import org.plantaludum.mobileapp.integration.harness.Reply
import org.plantaludum.mobileapp.integration.harness.integrationTest
import org.plantaludum.mobileapp.integration.harness.pageJson
import kotlin.test.Test
import kotlin.test.assertTrue

private const val OLD_FRENCH = "Flore du jardin"
private const val RECENT_FINNISH = "Puutarhan kasvit"

private fun feedQuiz(id: String, name: String, createdAt: String, language: String) =
    """{"type":"QUIZ","quiz":{"id":"$id","name":"$name","type":"USER_REGISTERED","visibility":"GLOBAL",""" +
        """"createdAt":"$createdAt","updatedAt":"$createdAt","species":[],"language":"$language"}}"""

// The order of a French reader: the language rank comes before the creation date.
private val RANKED_FEED = pageJson(
    listOf(
        feedQuiz("q-fr", OLD_FRENCH, createdAt = "1969-06-01T10:00:00", language = "fra"),
        feedQuiz("q-fi", RECENT_FINNISH, createdAt = "1969-12-31T10:00:00", language = "fin"),
    ),
)

@OptIn(ExperimentalTestApi::class)
class FeedOrderTest {

    private fun IntegrationTestScope.top(text: String): Float = onNodeWithText(text).fetchSemanticsNode().positionInRoot.y

    private fun IntegrationTestScope.awaitTheFrenchQuizAboveTheFinnishOne() {
        waitUntil { listOf(OLD_FRENCH, RECENT_FINNISH).all { onAllNodesWithText(it).fetchSemanticsNodes().isNotEmpty() } }
        assertTrue(top(OLD_FRENCH) < top(RECENT_FINNISH), "the order of the server must be kept")
    }

    @Test
    fun theFeedOpenedWithoutNetworkKeepsTheOrderOfTheServer() {
        var opening by mutableIntStateOf(0)
        integrationTest(
            Reply(FEED_PATH, RANKED_FEED),
            Reply(FEED_PATH, offline = true),
        ) {
            setScreen {
                // A new key gives a new ViewModel, as after a relaunch of the app.
                FeedScreenRoot(viewModel = koinViewModel(key = "feed-$opening"))
            }
            awaitTheFrenchQuizAboveTheFinnishOne()
            awaitCalls(1)

            app.network.setOnline(false)
            ui.runOnIdle { opening++ }
            ui.waitForIdle()

            awaitCalls(2)
            waitUntil { onAllNodesWithTag(CONNECTION_OFFLINE_ICON_TAG).fetchSemanticsNodes().isNotEmpty() }
            awaitTheFrenchQuizAboveTheFinnishOne()
        }
    }
}
