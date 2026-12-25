package org.plantaludum.mobileapp.integration.features.feedback

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject
import org.plantaludum.mobileapp.app.shell.AppShell
import org.plantaludum.mobileapp.app.shell.drawer.DRAWER_FEEDBACK_TAG
import org.plantaludum.mobileapp.app.shell.drawer.DRAWER_SETTINGS_TAG
import org.plantaludum.mobileapp.features.explore.presentation.feed.FEED_MENU_TAG
import org.plantaludum.mobileapp.features.feedback.domain.FeedbackType
import org.plantaludum.mobileapp.features.feedback.presentation.feedback.FEEDBACK_CONTACT_TAG
import org.plantaludum.mobileapp.features.feedback.presentation.feedback.FEEDBACK_DONE_TAG
import org.plantaludum.mobileapp.features.feedback.presentation.feedback.FEEDBACK_MESSAGE_TAG
import org.plantaludum.mobileapp.features.feedback.presentation.feedback.FEEDBACK_SEND_TAG
import org.plantaludum.mobileapp.features.feedback.presentation.feedback.FEEDBACK_THANKS_TAG
import org.plantaludum.mobileapp.features.feedback.presentation.feedback.feedbackTypeTag
import org.plantaludum.mobileapp.features.settings.presentation.settings.SETTINGS_FEEDBACK_TAG
import org.plantaludum.mobileapp.integration.harness.FEED_PATH
import org.plantaludum.mobileapp.integration.harness.IntegrationTestScope
import org.plantaludum.mobileapp.integration.harness.Reply
import org.plantaludum.mobileapp.integration.harness.TestApp
import org.plantaludum.mobileapp.integration.harness.integrationTest
import org.plantaludum.mobileapp.integration.harness.pageJson
import org.plantaludum.mobileapp.integration.harness.shellSyncReplies
import plantaludum.shared.generated.resources.Res
import plantaludum.shared.generated.resources.feed_tab_ranking
import plantaludum.shared.generated.resources.feedback_cd_close
import plantaludum.shared.generated.resources.feedback_error_network
import plantaludum.shared.generated.resources.feedback_error_too_many
import plantaludum.shared.generated.resources.feedback_thanks_title
import plantaludum.shared.generated.resources.feedback_title
import plantaludum.shared.generated.resources.settings_title
import kotlin.test.Test
import kotlin.test.assertEquals

private const val FEEDBACK_PATH = "/api/v1/feedback"

class FeedbackTest {

    private fun IntegrationTestScope.awaitTag(tag: String) {
        waitUntil { onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty() }
        onNodeWithTag(tag).assertIsDisplayed()
    }

    private fun IntegrationTestScope.awaitNoTag(tag: String) =
        waitUntil { onAllNodesWithTag(tag).fetchSemanticsNodes().isEmpty() }

    private fun IntegrationTestScope.openDrawer() {
        awaitTag(FEED_MENU_TAG)
        onNodeWithTag(FEED_MENU_TAG).performClick()
        awaitTag(DRAWER_SETTINGS_TAG)
    }

    private fun IntegrationTestScope.lastBody(): JsonObject = Json.parseToJsonElement(api.bodies.last()).jsonObject

    @Test
    fun aGuestSendsAFeedbackFromTheDrawerOfExploreAfterAFirstTryWithoutNetwork() {
        integrationTest(
            Reply(FEED_PATH, pageJson(emptyList())),
            Reply(FEEDBACK_PATH, method = HttpMethod.Post, offline = true),
            Reply(FEEDBACK_PATH, json = "", status = HttpStatusCode.Accepted, method = HttpMethod.Post),
        ) {
            setScreen { AppShell() }
            val rankingTab = label(Res.string.feed_tab_ranking)
            awaitText(rankingTab)

            openDrawer()
            onNodeWithTag(DRAWER_FEEDBACK_TAG).performClick()

            awaitText(Res.string.feedback_title)
            awaitNoTag(DRAWER_SETTINGS_TAG)
            // The form hides the bottom bar.
            awaitNoText(rankingTab)
            // A guest has no email to attach.
            awaitNoTag(FEEDBACK_CONTACT_TAG)

            onNodeWithTag(feedbackTypeTag(FeedbackType.Idea)).performClick()
            onNodeWithTag(FEEDBACK_MESSAGE_TAG).performTextInput("  Add a dark theme, please.  ")
            onNodeWithTag(FEEDBACK_SEND_TAG).performClick()

            awaitText(Res.string.feedback_error_network)
            onNodeWithTag(feedbackTypeTag(FeedbackType.Idea)).assertIsSelected()
            onNodeWithTag(FEEDBACK_MESSAGE_TAG).assertTextContains("  Add a dark theme, please.  ")
            awaitNoTag(FEEDBACK_THANKS_TAG)

            onNodeWithTag(FEEDBACK_SEND_TAG).performClick()

            awaitText(Res.string.feedback_thanks_title)
            awaitNoTag(FEEDBACK_SEND_TAG)
            awaitNoText(rankingTab)
            val body = lastBody()
            assertEquals(JsonPrimitive("idea"), body["type"])
            assertEquals(JsonPrimitive("Add a dark theme, please."), body["message"])
            assertEquals(JsonPrimitive(false), body["contactAllowed"])
            assertEquals(JsonPrimitive(TestApp.VERSION), body["appVersion"])
            assertEquals(JsonPrimitive(TestApp.DEVICE_MODEL), body["deviceModel"])
            assertEquals(JsonPrimitive(TestApp.DEVICE_SYSTEM_VERSION), body["osVersion"])

            onNodeWithTag(FEEDBACK_DONE_TAG).performClick()

            awaitTag(FEED_MENU_TAG)
            awaitText(rankingTab)
            awaitNoTag(FEEDBACK_THANKS_TAG)
            awaitCalls(3)
        }
    }

    @Test
    fun aSignedInUserOverTheLimitReadsToTryLaterAndClosesBackToTheSettings() {
        integrationTest(
            Reply(FEED_PATH, pageJson(emptyList())),
            Reply(FEEDBACK_PATH, status = HttpStatusCode.TooManyRequests, method = HttpMethod.Post),
            ambient = shellSyncReplies("u1"),
        ) {
            app.signIn("u1", username = "alex")
            setScreen { AppShell() }

            openDrawer()
            onNodeWithTag(DRAWER_SETTINGS_TAG).performClick()
            awaitText(Res.string.settings_title)
            onNodeWithTag(SETTINGS_FEEDBACK_TAG).performScrollTo().performClick()

            awaitText(Res.string.feedback_title)
            onNodeWithTag(feedbackTypeTag(FeedbackType.Bug)).performClick()
            onNodeWithTag(FEEDBACK_MESSAGE_TAG).performTextInput("The search field loses its text.")
            onNodeWithTag(FEEDBACK_CONTACT_TAG).performScrollTo().performClick()
            onNodeWithTag(FEEDBACK_CONTACT_TAG).assertIsOn()
            onNodeWithTag(FEEDBACK_SEND_TAG).performClick()

            awaitText(Res.string.feedback_error_too_many)
            onNodeWithTag(feedbackTypeTag(FeedbackType.Bug)).performScrollTo().assertIsSelected()
            assertEquals(JsonPrimitive(true), lastBody()["contactAllowed"])
            assertEquals(JsonPrimitive("bug"), lastBody()["type"])

            onNodeWithContentDescription(label(Res.string.feedback_cd_close)).performClick()

            awaitText(Res.string.settings_title)
            awaitTag(SETTINGS_FEEDBACK_TAG)
            awaitNoTag(FEEDBACK_SEND_TAG)
            awaitCalls(2)
        }
    }
}
