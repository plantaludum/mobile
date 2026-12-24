package org.plantaludum.mobileapp.core.analytics

import co.touchlab.kermit.LogWriter
import co.touchlab.kermit.Logger
import co.touchlab.kermit.Severity
import co.touchlab.kermit.StaticConfig
import com.posthog.kmp.PostHogEvent
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PostHogAnalyticsTest {

    private class FakeSdk(private val failing: Boolean = false, var failingSetUp: Boolean = false) : PostHogSdk {
        val calls = mutableListOf<String>()

        private fun call(name: String) {
            calls += name
            if (failing) throw IllegalStateException("The SDK failed in $name")
        }

        override fun setUp() {
            calls += "setUp"
            if (failing || failingSetUp) throw IllegalStateException("The SDK failed in setUp")
        }
        override fun screen(name: String) = call("screen $name")
        override fun capture(event: String, properties: Map<String, Any>) = call("capture $event $properties")
        override fun identify(subject: String) = call("identify $subject")
        override fun reset() = call("reset")
        override fun optIn() = call("optIn")
        override fun optOut() = call("optOut")
    }

    private val logged = mutableListOf<Pair<Severity, Throwable?>>()
    private val logger = Logger(
        StaticConfig(logWriterList = listOf(object : LogWriter() {
            override fun log(severity: Severity, message: String, tag: String, throwable: Throwable?) {
                logged += severity to throwable
            }
        })),
        "test",
    )

    @Test
    fun theSdkIsNotSetUpAndNothingReachesItWithoutAnAgreement() {
        val sdk = FakeSdk()
        val analytics = PostHogAnalytics(sdk, logger)

        analytics.setEnabled(false)
        analytics.reset()
        analytics.identify("subject-1")
        analytics.screen("search")
        analytics.capture(AnalyticsEvent.SearchPerformed)

        assertTrue(sdk.calls.isEmpty())
        assertTrue(logged.isEmpty())
    }

    @Test
    fun theSdkIsSetUpAtTheFirstAgreementOnlyAndStaysAfterAWithdrawal() {
        val sdk = FakeSdk()
        val analytics = PostHogAnalytics(sdk, logger)

        analytics.setEnabled(true)
        analytics.setEnabled(false)
        analytics.reset()
        analytics.setEnabled(true)

        assertEquals(listOf("setUp", "optIn", "optOut", "reset", "optIn"), sdk.calls)
    }

    @Test
    fun aSetUpThatFailsIsTriedAgainAtTheNextAgreementAndNothingElseReachesTheSdkMeanwhile() {
        val sdk = FakeSdk(failingSetUp = true)
        val analytics = PostHogAnalytics(sdk, logger)

        analytics.setEnabled(true)
        analytics.screen("search")
        sdk.failingSetUp = false
        analytics.setEnabled(true)
        analytics.screen("explore")

        assertEquals(listOf("setUp", "setUp", "optIn", "screen explore"), sdk.calls)
        assertEquals(1, logged.size)
    }

    @Test
    fun theSdkIsSetUpOnceAndEachCallReachesIt() {
        val sdk = FakeSdk()
        val analytics = PostHogAnalytics(sdk, logger)

        analytics.setEnabled(true)
        analytics.identify("subject-1")
        analytics.screen("search")
        analytics.capture(AnalyticsEvent.GameStarted("quiz-1", 10))
        analytics.capture(AnalyticsEvent.SearchPerformed)
        analytics.setEnabled(false)
        analytics.reset()

        assertEquals(
            listOf(
                "setUp",
                "optIn",
                "identify subject-1",
                "screen search",
                "capture game_started {quiz_id=quiz-1, question_count=10}",
                "capture search_performed {}",
                "optOut",
                "reset",
            ),
            sdk.calls,
        )
        assertTrue(logged.isEmpty())
    }

    @Test
    fun aFailureOfTheSdkIsLoggedAndNeverThrown() {
        val sdk = FakeSdk(failing = true)
        val analytics = PostHogAnalytics(sdk, logger)

        analytics.setEnabled(true)
        analytics.identify("subject-1")

        // The set-up failed, so nothing else was asked of the SDK.
        assertEquals(listOf("setUp"), sdk.calls)
        assertEquals(1, logged.size)
        assertTrue(logged.all { (severity, throwable) -> severity == Severity.Warn && throwable is IllegalStateException })
    }

    @Test
    fun aFailureOfACallAfterTheSetUpIsLoggedAndNeverThrown() {
        val sdk = object : PostHogSdk {
            var calls = 0
            private fun fail(): Nothing { calls++; throw IllegalStateException("The SDK failed") }
            override fun setUp() = Unit
            override fun screen(name: String) = fail()
            override fun capture(event: String, properties: Map<String, Any>) = fail()
            override fun identify(subject: String) = fail()
            override fun reset() = fail()
            override fun optIn() = fail()
            override fun optOut() = fail()
        }
        val analytics = PostHogAnalytics(sdk, logger)

        analytics.setEnabled(true)
        analytics.identify("subject-1")
        analytics.screen("search")
        analytics.capture(AnalyticsEvent.LoggedOut)
        analytics.setEnabled(false)
        analytics.reset()

        assertEquals(6, sdk.calls)
        assertEquals(6, logged.size)
        assertTrue(logged.all { (severity, throwable) -> severity == Severity.Warn && throwable is IllegalStateException })
    }

    @Test
    fun anEventGetsTheEnvironmentOfTheBuildAndKeepsEverythingElse() {
        val options = mapOf<String, Any?>("\$process_person_profile" to false)
        val event = PostHogEvent("game_started", "device-1", mapOf("quiz_id" to "quiz-1", "question_count" to 10), options)

        val sent = event.inEnvironment("dev")

        assertEquals(mapOf<String, Any?>("quiz_id" to "quiz-1", "question_count" to 10, "environment" to "dev"), sent.properties)
        assertEquals("game_started", sent.event)
        assertEquals("device-1", sent.distinctId)
        assertEquals(options, sent.options)
    }

    @Test
    fun anEventOfTheSdkWithoutPropertiesGetsTheEnvironmentAndAValueAlreadyThereIsReplaced() {
        assertEquals(
            mapOf<String, Any?>("environment" to "prod"),
            PostHogEvent("Application Opened", "device-1", emptyMap()).inEnvironment("prod").properties,
        )
        assertEquals(
            mapOf<String, Any?>("environment" to "prod"),
            PostHogEvent("\$screen", "device-1", mapOf("environment" to "dev")).inEnvironment("prod").properties,
        )
    }
}
