package org.plantaludum.mobileapp.app.shell.drawer

import org.plantaludum.mobileapp.core.auth.model.UserProfile

/** Recent quizzes listed in the drawer. The Games screen lists more of them. */
const val DRAWER_RECENT_QUIZ_LIMIT = 3

/**
 * What the navigation drawer shows. [profile] is null for a guest. [recentQuizzes] are the quizzes
 * finished most recently on this device, the latest first.
 */
data class NavigationDrawerState(
    val profile: UserProfile? = null,
    /** The avatar of the account; null for a guest and until an address is kept for the account. */
    val avatarUrl: String? = null,
    val recentQuizzes: List<DrawerQuiz> = emptyList(),
    val isLoggingIn: Boolean = false,
)

/** A recent quiz reduced to what the drawer shows, so that neither a photo nor its credit can reach the drawer. */
data class DrawerQuiz(val quizId: String, val title: String)
