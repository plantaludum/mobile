package org.plantaludum.mobileapp.integration.features.explore

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import kotlinx.coroutines.runBlocking
import org.plantaludum.mobileapp.core.ui.components.CONNECTION_DIALOG_CLOSE_TAG
import org.plantaludum.mobileapp.core.ui.components.CONNECTION_DIALOG_TAG
import org.plantaludum.mobileapp.core.ui.components.CONNECTION_OFFLINE_ICON_TAG
import org.plantaludum.mobileapp.core.ui.components.CONNECTION_UNREACHABLE_ICON_TAG
import org.plantaludum.mobileapp.features.explore.data.local.QuizLocalDataSource
import org.plantaludum.mobileapp.features.explore.domain.Quiz
import org.plantaludum.mobileapp.features.explore.domain.QuizSpecies
import org.plantaludum.mobileapp.features.explore.domain.TaxonMetadata
import org.plantaludum.mobileapp.features.explore.presentation.feed.FeedScreenRoot
import org.plantaludum.mobileapp.integration.harness.IntegrationTestScope
import org.plantaludum.mobileapp.integration.harness.Reply
import org.plantaludum.mobileapp.integration.harness.TestApp
import org.plantaludum.mobileapp.integration.harness.integrationTest
import org.plantaludum.mobileapp.integration.harness.pageJson
import plantaludum.shared.generated.resources.Res
import plantaludum.shared.generated.resources.connection_offline_text
import plantaludum.shared.generated.resources.connection_unreachable_text
import plantaludum.shared.generated.resources.feed_error_network
import kotlin.test.Test
import kotlin.test.assertEquals

private const val FEED_PATH = "/api/v1/feed?page=0&size=20&includeTaxon=true&includeTaxonPreview=true&includeAuthor=true"

// The plant carries its names, as the feed asks with includeTaxon: the saved feed keeps them.
private const val FRESH_QUIZ = """{"id":"q2","name":"Flore des Alpes","type":"USER_REGISTERED","visibility":"GLOBAL",""" +
    """"createdAt":"1969-12-01T10:00:00","updatedAt":"1969-12-31T10:00:00","species":[{"taxonId":"2","observationIds":[],""" +
    """"taxon":{"id":"2","scientificName":"Gentiana lutea","classification":{}}}]}"""

private val FRESH_FEED = pageJson(listOf("""{"type":"QUIZ","quiz":$FRESH_QUIZ}"""))

class FeedConnectionTest {

    private fun IntegrationTestScope.awaitNoTag(tag: String) = waitUntil { onAllNodesWithTag(tag).fetchSemanticsNodes().isEmpty() }

    private fun IntegrationTestScope.awaitTag(tag: String) = waitUntil { onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty() }

    /** Checks that the icon ends the top bar: no avatar and no other control follows it. */
    private fun IntegrationTestScope.assertNothingAfterIcon() {
        val icon = onNodeWithTag(CONNECTION_OFFLINE_ICON_TAG).fetchSemanticsNode().boundsInRoot
        val after = onAllNodes(hasClickAction()).fetchSemanticsNodes().map { it.boundsInRoot }
            .filter { it.left >= icon.right && it.top < icon.bottom && it.bottom > icon.top }
        assertEquals(emptyList(), after)
    }

    /** Opens the dialog of the icon, checks its [text], and closes it. */
    private fun IntegrationTestScope.readDialog(iconTag: String, text: String) {
        onNodeWithTag(iconTag).performClick()
        awaitTag(CONNECTION_DIALOG_TAG)
        awaitText(text)
        onNodeWithTag(CONNECTION_DIALOG_CLOSE_TAG).performClick()
        awaitNoTag(CONNECTION_DIALOG_TAG)
    }

    @Test
    fun savedQuizzesAreReplacedByFreshOnesWhenTheNetworkReturns() {
        integrationTest(
            Reply(FEED_PATH, offline = true),
            Reply(FEED_PATH, FRESH_FEED),
        ) {
            app.network.setOnline(false)
            runBlocking {
                app.get<QuizLocalDataSource>().replaceFeed(
                    quizzes = listOf(Quiz("q1", "Flore du jardin", listOf(QuizSpecies("1", "Bellis perennis")))),
                    taxons = listOf(TaxonMetadata("1", "Bellis perennis", null, null, null, null, null, null, null, cachedAt = 0)),
                    now = 0,
                )
            }

            setScreen { FeedScreenRoot() }
            awaitText("Flore du jardin")
            awaitTag(CONNECTION_OFFLINE_ICON_TAG)
            onNodeWithTag(CONNECTION_OFFLINE_ICON_TAG).assertIsDisplayed()
            assertNothingAfterIcon()
            readDialog(CONNECTION_OFFLINE_ICON_TAG, label(Res.string.connection_offline_text))

            app.network.setOnline(true)

            awaitText("Flore des Alpes")
            awaitNoText("Flore du jardin")
            awaitNoTag(CONNECTION_OFFLINE_ICON_TAG)
            awaitCalls(2)
        }
    }

    @Test
    fun theFeedLoadsWithoutATapWhenAnUnreachableServiceAnswersAgain() {
        integrationTest(
            Reply(FEED_PATH, offline = true),
            Reply(TestApp.STATUS_PATH, offline = true),
            Reply(FEED_PATH, FRESH_FEED),
        ) {
            setScreen { FeedScreenRoot() }
            awaitText(Res.string.feed_error_network)
            awaitTag(CONNECTION_UNREACHABLE_ICON_TAG)
            readDialog(CONNECTION_UNREACHABLE_ICON_TAG, label(Res.string.connection_unreachable_text))

            // The status route now answers. The return to the foreground starts the check that
            // the app would otherwise run 5 seconds after the failed one.
            app.returnToForeground()

            awaitText("Flore des Alpes")
            awaitNoTag(CONNECTION_UNREACHABLE_ICON_TAG)
            awaitCalls(3)
        }
    }
}
