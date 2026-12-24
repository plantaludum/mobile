package org.plantaludum.mobileapp.core.analytics

/**
 * Every event name and property name sent to the analytics service. The figures already
 * collected are read by these names, so renaming one splits its history in two.
 */
enum class EventName(val value: String) {
    GuestEntered("guest_entered"),
    SignedUp("signed_up"),
    LoggedIn("logged_in"),
    LoggedOut("logged_out"),
    GameStarted("game_started"),
    GameFinished("game_finished"),
    QuizCreated("quiz_created"),
    FavoriteAdded("favorite_added"),
    FavoriteRemoved("favorite_removed"),
    SearchPerformed("search_performed"),
}

object PropertyName {
    const val ORIGIN = "origin"
    const val QUIZ_ID = "quiz_id"
    const val QUESTION_COUNT = "question_count"
    const val CORRECT_COUNT = "correct_count"
    const val SPECIES_COUNT = "species_count"

    /** On every event, also those that the SDK sends by itself: `dev` or `prod`, from the build. */
    const val ENVIRONMENT = "environment"
}

val AnalyticsEvent.eventName: EventName
    get() = when (this) {
        AnalyticsEvent.GuestEntered -> EventName.GuestEntered
        is AnalyticsEvent.SignedUp -> EventName.SignedUp
        is AnalyticsEvent.LoggedIn -> EventName.LoggedIn
        AnalyticsEvent.LoggedOut -> EventName.LoggedOut
        is AnalyticsEvent.GameStarted -> EventName.GameStarted
        is AnalyticsEvent.GameFinished -> EventName.GameFinished
        is AnalyticsEvent.QuizCreated -> EventName.QuizCreated
        is AnalyticsEvent.FavoriteAdded -> EventName.FavoriteAdded
        is AnalyticsEvent.FavoriteRemoved -> EventName.FavoriteRemoved
        AnalyticsEvent.SearchPerformed -> EventName.SearchPerformed
    }

val AnalyticsEvent.properties: Map<String, Any>
    get() = when (this) {
        AnalyticsEvent.GuestEntered, AnalyticsEvent.LoggedOut, AnalyticsEvent.SearchPerformed -> emptyMap()
        is AnalyticsEvent.SignedUp -> mapOf(PropertyName.ORIGIN to origin.value)
        is AnalyticsEvent.LoggedIn -> mapOf(PropertyName.ORIGIN to origin.value)
        is AnalyticsEvent.GameStarted ->
            mapOf(PropertyName.QUIZ_ID to quizId, PropertyName.QUESTION_COUNT to questionCount)
        is AnalyticsEvent.GameFinished -> mapOf(
            PropertyName.QUIZ_ID to quizId,
            PropertyName.QUESTION_COUNT to questionCount,
            PropertyName.CORRECT_COUNT to correctCount,
        )
        is AnalyticsEvent.QuizCreated -> mapOf(PropertyName.SPECIES_COUNT to speciesCount)
        is AnalyticsEvent.FavoriteAdded -> mapOf(PropertyName.QUIZ_ID to quizId)
        is AnalyticsEvent.FavoriteRemoved -> mapOf(PropertyName.QUIZ_ID to quizId)
    }
