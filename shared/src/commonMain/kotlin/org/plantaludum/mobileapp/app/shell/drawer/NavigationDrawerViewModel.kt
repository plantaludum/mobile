package org.plantaludum.mobileapp.app.shell.drawer

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.plantaludum.mobileapp.core.analytics.AuthOrigin
import org.plantaludum.mobileapp.core.auth.service.AuthenticationAttempt
import org.plantaludum.mobileapp.core.auth.service.ProfileSource
import org.plantaludum.mobileapp.core.auth.service.SessionRepository
import org.plantaludum.mobileapp.core.data.AccountAvatarSource
import org.plantaludum.mobileapp.features.`quiz-play`.domain.QuizGameRepository

/**
 * Navigation drawer of the shell, built from the session and from what the device keeps: it sends
 * no request itself. Only the avatar image is loaded from its address.
 */
class NavigationDrawerViewModel(
    profileSource: ProfileSource,
    games: QuizGameRepository,
    private val session: SessionRepository,
    avatars: AccountAvatarSource,
) : ViewModel() {

    private val authentication = AuthenticationAttempt()

    private val _events = Channel<NavigationDrawerEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    // Eagerly, because the drawer is opened long after the shell is shown and must then be up to date at once.
    val state: StateFlow<NavigationDrawerState> =
        combine(profileSource.profile, avatars.observe(), games.recentQuizzes, authentication.inProgress) { profile, avatarUrl, recent, loggingIn ->
            NavigationDrawerState(
                profile = profile,
                // The address follows the account a moment after the session does.
                avatarUrl = avatarUrl.takeIf { profile != null },
                recentQuizzes = recent.take(DRAWER_RECENT_QUIZ_LIMIT).map { DrawerQuiz(it.quizId, it.quizName) },
                isLoggingIn = loggingIn,
            )
        }.stateIn(viewModelScope, SharingStarted.Eagerly, NavigationDrawerState(profile = profileSource.profile.value))

    fun onAction(action: NavigationDrawerAction) {
        when (action) {
            NavigationDrawerAction.OnLogInClick -> viewModelScope.launch {
                if (authentication.run { session.login(AuthOrigin.Drawer) }) _events.send(NavigationDrawerEvent.SignedIn)
            }
            // Navigation belongs to the shell.
            NavigationDrawerAction.OnHeaderClick, NavigationDrawerAction.OnFavoritesClick,
            NavigationDrawerAction.OnMyQuizzesClick, NavigationDrawerAction.OnGameHistoryClick,
            NavigationDrawerAction.OnCreateQuizClick, is NavigationDrawerAction.OnRecentQuizClick,
            NavigationDrawerAction.OnFeedbackClick, NavigationDrawerAction.OnSettingsClick -> Unit
        }
    }
}
