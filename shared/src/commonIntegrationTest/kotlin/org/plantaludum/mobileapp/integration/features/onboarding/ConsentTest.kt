package org.plantaludum.mobileapp.integration.features.onboarding

import androidx.compose.material3.Text
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import org.plantaludum.mobileapp.app.ConsentGate
import org.plantaludum.mobileapp.core.analytics.AnalyticsCall
import org.plantaludum.mobileapp.core.analytics.AnalyticsEvent
import org.plantaludum.mobileapp.core.analytics.AuthOrigin
import org.plantaludum.mobileapp.features.onboarding.presentation.consent.CONSENT_ACCEPT_TAG
import org.plantaludum.mobileapp.features.onboarding.presentation.consent.CONSENT_REFUSE_TAG
import org.plantaludum.mobileapp.integration.harness.IntegrationTestScope
import org.plantaludum.mobileapp.integration.harness.Reply
import org.plantaludum.mobileapp.integration.harness.TestApp.Companion.CONSENT_PATH
import org.plantaludum.mobileapp.integration.harness.integrationTest
import plantaludum.shared.generated.resources.Res
import plantaludum.shared.generated.resources.consent_title
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** The consent gate in front of a stand-in for the main area, over the production consent. */
@OptIn(ExperimentalTestApi::class)
class ConsentTest {

    @Test
    fun aDeviceNeverAskedShowsThePageThenTheMainAreaOnceAccepted() = integrationTest {
        setGate()

        awaitText(Res.string.consent_title)
        assertMainAreaHidden()
        assertFalse(app.analytics.enabled)

        onNodeWithTag(CONSENT_ACCEPT_TAG).performScrollTo().performClick()

        awaitText(MAIN_AREA)
        assertPageHidden()
        waitUntil { app.analytics.enabled }
        // A guest: the answer stays on the device.
        awaitCalls(0)
    }

    @Test
    fun noThanksShowsTheMainAreaAndLeavesTheAnalyticsDisabled() = integrationTest {
        setGate()
        awaitText(Res.string.consent_title)

        onNodeWithTag(CONSENT_REFUSE_TAG).performScrollTo().performClick()

        awaitText(MAIN_AREA)
        assertPageHidden()
        assertFalse(app.analytics.enabled)
        assertTrue(app.analytics.sent.isEmpty())
        awaitCalls(0)
    }

    @Test
    fun aStoredAnswerShowsTheMainAreaWithoutThePage() = integrationTest {
        app.storeConsent(accepted = false)

        setGate()

        awaitText(MAIN_AREA)
        assertPageHidden()
        assertFalse(app.analytics.enabled)
        awaitCalls(0)
    }

    @Test
    fun aSignInToAnAccountThatRefusedShowsTheMainAreaWithoutThePage() = integrationTest(
        Reply(CONSENT_PATH, REFUSED_JSON),
    ) {
        app.signIn("user-a", username = "alex")

        setGate()

        awaitText(MAIN_AREA)
        assertPageHidden()
        assertFalse(app.analytics.enabled)
        assertTrue(app.analytics.sent.isEmpty())
        awaitCalls(1)
    }

    @Test
    fun aGuestWhoAcceptedThenSignsInToAnAccountWithoutAnswerSendsTheAnswerOnce() = integrationTest(
        Reply(CONSENT_PATH, NOT_ANSWERED_JSON),
        Reply(CONSENT_PATH, ACCEPTED_JSON, method = HttpMethod.Put),
    ) {
        setGate()
        awaitText(Res.string.consent_title)
        onNodeWithTag(CONSENT_ACCEPT_TAG).performScrollTo().performClick()
        awaitText(MAIN_AREA)

        app.signIn("user-a", username = "alex")

        awaitCalls(2)
        assertEquals("""{"accepted":true}""", api.bodies[1].filterNot { it.isWhitespace() })
        awaitText(MAIN_AREA)
        assertPageHidden()
        assertTrue(app.analytics.enabled)
    }

    @Test
    fun aConsentOfTheAccountThatCannotBeReadShowsThePage() = integrationTest(
        Reply(CONSENT_PATH, status = HttpStatusCode.InternalServerError),
    ) {
        app.signIn("user-a", username = "alex")

        setGate()

        awaitText(Res.string.consent_title)
        assertMainAreaHidden()
        assertFalse(app.analytics.enabled)
        awaitCalls(1)
    }

    @Test
    fun aSignInThenAcceptIdentifiesTheAccountThenReportsTheLogin() = integrationTest(
        Reply(CONSENT_PATH, ACCEPTED_JSON, method = HttpMethod.Put),
    ) {
        app.signIn("user-a", username = "alex")
        setGate()
        awaitText(Res.string.consent_title)
        assertTrue(app.analytics.calls.isEmpty())

        onNodeWithTag(CONSENT_ACCEPT_TAG).performScrollTo().performClick()

        awaitText(MAIN_AREA)
        waitUntil { app.analytics.sent.size >= 2 }
        assertEquals(
            listOf(
                AnalyticsCall.Identify("user-a"),
                AnalyticsCall.Capture(AnalyticsEvent.LoggedIn(AuthOrigin.Welcome)),
            ),
            app.analytics.sent,
        )
        awaitCalls(1)
        assertEquals("""{"accepted":true}""", api.bodies.single().filterNot { it.isWhitespace() })
    }
}

private const val MAIN_AREA = "main area"

private const val NOT_ANSWERED_JSON = """{"status":"NOT_ANSWERED"}"""
private const val REFUSED_JSON = """{"status":"REFUSED","answeredAt":"2026-01-01T00:00:00Z"}"""
private const val ACCEPTED_JSON = """{"status":"ACCEPTED","answeredAt":"2026-01-01T00:00:00Z"}"""

private fun IntegrationTestScope.setGate() = setScreen { ConsentGate { Text(MAIN_AREA) } }

@OptIn(ExperimentalTestApi::class)
private fun IntegrationTestScope.assertPageHidden() =
    assertTrue(onAllNodesWithTag(CONSENT_ACCEPT_TAG).fetchSemanticsNodes().isEmpty())

@OptIn(ExperimentalTestApi::class)
private fun IntegrationTestScope.assertMainAreaHidden() {
    onNodeWithTag(CONSENT_ACCEPT_TAG).performScrollTo().assertIsDisplayed()
    assertTrue(onAllNodesWithText(MAIN_AREA).fetchSemanticsNodes().isEmpty())
}
