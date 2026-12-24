package org.plantaludum.mobileapp.core.analytics

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame

class AnalyticsEventTest {

    // One event of each type. `eventName` is exhaustive over the types, so a new type needs a
    // new EventName, and the first test then fails until the type is added here.
    private val samples: List<AnalyticsEvent> = listOf(
        AnalyticsEvent.GuestEntered,
        AnalyticsEvent.SignedUp(AuthOrigin.Welcome),
        AnalyticsEvent.LoggedIn(AuthOrigin.Profile),
        AnalyticsEvent.LoggedOut,
        AnalyticsEvent.GameStarted(quizId = "quiz-1", questionCount = 10),
        AnalyticsEvent.GameFinished(quizId = "quiz-1", questionCount = 10, correctCount = 7),
        AnalyticsEvent.QuizCreated(speciesCount = 12),
        AnalyticsEvent.FavoriteAdded(quizId = "quiz-1"),
        AnalyticsEvent.FavoriteRemoved(quizId = "quiz-1"),
        AnalyticsEvent.SearchPerformed,
    )

    @Test
    fun theSamplesCoverEveryEventName() {
        assertEquals(EventName.entries.toSet(), samples.map { it.eventName }.toSet())
        assertEquals(EventName.entries.size, samples.size)
    }

    @Test
    fun eachEventHasTheNameAndThePropertiesOfTheSpecAndNothingElse() {
        val expected = listOf(
            "guest_entered" to emptyMap(),
            "signed_up" to mapOf("origin" to "welcome"),
            "logged_in" to mapOf("origin" to "guest_profile"),
            "logged_out" to emptyMap(),
            "game_started" to mapOf("quiz_id" to "quiz-1", "question_count" to 10),
            "game_finished" to mapOf("quiz_id" to "quiz-1", "question_count" to 10, "correct_count" to 7),
            "quiz_created" to mapOf("species_count" to 12),
            "favorite_added" to mapOf("quiz_id" to "quiz-1"),
            "favorite_removed" to mapOf("quiz_id" to "quiz-1"),
            "search_performed" to emptyMap<String, Any>(),
        )

        assertEquals(expected, samples.map { it.eventName.value to it.properties })
    }

    @Test
    fun theOriginsHaveFixedValues() {
        assertEquals(listOf("welcome", "guest_profile", "settings", "drawer"), AuthOrigin.entries.map { it.value })
    }

    @Test
    fun theOnlyTextsOfAnEventAreAQuizIdentifierAndAnOrigin() {
        val allowed = setOf(PropertyName.QUIZ_ID, PropertyName.ORIGIN)

        samples.forEach { event ->
            val texts = event.properties.filterValues { it !is Int }.keys
            assertEquals(emptySet(), texts - allowed, "${event.eventName.value} carries a text that could be typed by the user")
        }
    }

    @Test
    fun aBuildWithoutAKeyGetsTheAnalyticsThatDoNothing() {
        var created = 0
        val create = { _: String -> created++; RecordingAnalytics() }

        assertSame(NoOpAnalytics, analyticsFor("", create))
        assertSame(NoOpAnalytics, analyticsFor("  ", create))
        assertEquals(0, created)
    }

    @Test
    fun aBuildWithAKeyGetsTheAnalyticsOfThatKey() {
        val withKey = RecordingAnalytics()

        assertSame(withKey, analyticsFor("phc_key") { key -> withKey.also { assertEquals("phc_key", key) } })
    }
}
