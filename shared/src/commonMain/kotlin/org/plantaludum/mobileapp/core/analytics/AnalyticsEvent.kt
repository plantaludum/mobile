package org.plantaludum.mobileapp.core.analytics

/**
 * What the app may report besides screen views. The properties are typed so that a text typed
 * by the user, a title or a name cannot be sent: the only texts are a quiz identifier and the
 * [AuthOrigin] of an authentication.
 */
sealed interface AnalyticsEvent {
    data object GuestEntered : AnalyticsEvent
    data class SignedUp(val origin: AuthOrigin) : AnalyticsEvent
    data class LoggedIn(val origin: AuthOrigin) : AnalyticsEvent
    data object LoggedOut : AnalyticsEvent
    data class GameStarted(val quizId: String, val questionCount: Int) : AnalyticsEvent
    data class GameFinished(val quizId: String, val questionCount: Int, val correctCount: Int) : AnalyticsEvent
    data class QuizCreated(val speciesCount: Int) : AnalyticsEvent
    data class FavoriteAdded(val quizId: String) : AnalyticsEvent
    data class FavoriteRemoved(val quizId: String) : AnalyticsEvent

    /** Carries nothing: the term is a text typed by the user. */
    data object SearchPerformed : AnalyticsEvent
}

/** The screen, or the navigation drawer, where a sign-in or a sign-up started. */
enum class AuthOrigin(val value: String) {
    Welcome("welcome"),
    Profile("guest_profile"),
    Settings("settings"),
    Drawer("drawer"),
}
