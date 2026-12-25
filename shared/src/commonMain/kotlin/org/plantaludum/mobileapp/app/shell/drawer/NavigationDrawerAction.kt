package org.plantaludum.mobileapp.app.shell.drawer

sealed interface NavigationDrawerAction {
    data object OnHeaderClick : NavigationDrawerAction
    data object OnFavoritesClick : NavigationDrawerAction
    data object OnMyQuizzesClick : NavigationDrawerAction
    data object OnGameHistoryClick : NavigationDrawerAction
    data object OnCreateQuizClick : NavigationDrawerAction
    data class OnRecentQuizClick(val quizId: String) : NavigationDrawerAction
    data object OnFeedbackClick : NavigationDrawerAction
    data object OnSettingsClick : NavigationDrawerAction
    data object OnLogInClick : NavigationDrawerAction
}

sealed interface NavigationDrawerEvent {
    /** A login started from the drawer opened a session. */
    data object SignedIn : NavigationDrawerEvent
}
