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
import org.plantaludum.mobileapp.app.shell.TopLevelDestination
import org.plantaludum.mobileapp.features.feedback.domain.FeedbackType
import org.plantaludum.mobileapp.features.feedback.presentation.feedback.FEEDBACK_CONTACT_TAG
import org.plantaludum.mobileapp.features.feedback.presentation.feedback.FEEDBACK_DONE_TAG
import org.plantaludum.mobileapp.features.feedback.presentation.feedback.FEEDBACK_MESSAGE_TAG
import org.plantaludum.mobileapp.features.feedback.presentation.feedback.FEEDBACK_SEND_TAG
import org.plantaludum.mobileapp.features.feedback.presentation.feedback.FEEDBACK_THANKS_TAG
import org.plantaludum.mobileapp.features.feedback.presentation.feedback.feedbackTypeTag
import org.plantaludum.mobileapp.features.settings.presentation.settings.SETTINGS_FEEDBACK_TAG
import org.plantaludum.mobileapp.integration.features.shell.signedInReplies
import org.plantaludum.mobileapp.integration.harness.FEED_PATH
import org.plantaludum.mobileapp.integration.harness.IntegrationTestScope
import org.plantaludum.mobileapp.integration.harness.Reply
import org.plantaludum.mobileapp.integration.harness.TestApp
import org.plantaludum.mobileapp.integration.harness.awaitNoNavigationBar
import org.plantaludum.mobileapp.integration.harness.awaitSelectedTab
import org.plantaludum.mobileapp.integration.harness.integrationTest
import org.plantaludum.mobileapp.integration.harness.openSettings
import org.plantaludum.mobileapp.integration.harness.pageJson
import plantaludum.shared.generated.resources.Res
import plantaludum.shared.generated.resources.feedback_cd_close
import plantaludum.shared.generated.resources.feedback_error_network
import plantaludum.shared.generated.resources.feedback_error_too_many
import plantaludum.shared.generated.resources.feedback_thanks_title
import plantaludum.shared.generated.resources.feedback_title
import plantaludum.shared.generated.resources.profile_guest_name
import plantaludum.shared.generated.resources.settings_cd_close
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

    private fun IntegrationTestScope.openForm() {
        openSettings()
        onNodeWithTag(SETTINGS_FEEDBACK_TAG).performScrollTo().performClick()
        awaitText(Res.string.feedback_title)
    }

    private fun IntegrationTestScope.lastBody(): JsonObject = Json.parseToJsonElement(api.bodies.last()).jsonObject

    @Test
    fun aGuestSendsAFeedbackFromTheSettingsAfterAFirstTryWithoutNetwork() {
        integrationTest(
            Reply(FEED_PATH, pageJson(emptyList())),
            Reply(FEEDBACK_PATH, method = HttpMethod.Post, offline = true),
            Reply(FEEDBACK_PATH, json = "", status = HttpStatusCode.Accepted, method = HttpMethod.Post),
        ) {
            setScreen { AppShell() }
            openForm()
            // The form hides the bottom bar.
            awaitNoNavigationBar()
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
            awaitNoNavigationBar()
            val body = lastBody()
            assertEquals(JsonPrimitive("idea"), body["type"])
            assertEquals(JsonPrimitive("Add a dark theme, please."), body["message"])
            assertEquals(JsonPrimitive(false), body["contactAllowed"])
            assertEquals(JsonPrimitive(TestApp.VERSION), body["appVersion"])
            assertEquals(JsonPrimitive(TestApp.DEVICE_MODEL), body["deviceModel"])
            assertEquals(JsonPrimitive(TestApp.DEVICE_SYSTEM_VERSION), body["osVersion"])

            onNodeWithTag(FEEDBACK_DONE_TAG).performClick()

            awaitText(Res.string.settings_title)
            awaitNoTag(FEEDBACK_THANKS_TAG)
            onNodeWithContentDescription(label(Res.string.settings_cd_close)).performClick()
            awaitText(Res.string.profile_guest_name)
            awaitSelectedTab(TopLevelDestination.Profile)
            awaitCalls(3)
        }
    }

    @Test
    fun aSignedInUserOverTheLimitReadsToTryLaterAndClosesBackToTheSettings() {
        integrationTest(
            Reply(FEED_PATH, pageJson(emptyList())),
            Reply(FEEDBACK_PATH, status = HttpStatusCode.TooManyRequests, method = HttpMethod.Post),
            ambient = signedInReplies("u1"),
        ) {
            app.signIn("u1", username = "alex")
            setScreen { AppShell() }

            openForm()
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
