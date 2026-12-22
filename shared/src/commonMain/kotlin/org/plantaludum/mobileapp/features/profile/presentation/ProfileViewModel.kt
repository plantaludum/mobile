package org.plantaludum.mobileapp.features.profile.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.plantaludum.mobileapp.core.auth.model.UserProfile
import org.plantaludum.mobileapp.core.auth.service.AuthenticationAttempt
import org.plantaludum.mobileapp.core.auth.service.ProfileSource
import org.plantaludum.mobileapp.core.auth.service.SessionRepository
import org.plantaludum.mobileapp.core.domain.LocalTimeZone
import org.plantaludum.mobileapp.core.domain.TimeProvider
import org.plantaludum.mobileapp.features.profile.domain.GuestFigures
import org.plantaludum.mobileapp.features.profile.domain.guestFigures
import org.plantaludum.mobileapp.features.`quiz-play`.domain.QuizGameRepository

@OptIn(ExperimentalCoroutinesApi::class)
class ProfileViewModel(
    profileSource: ProfileSource,
    private val session: SessionRepository,
    private val games: QuizGameRepository,
    private val timeProvider: TimeProvider,
    private val timeZone: LocalTimeZone,
) : ViewModel() {

    private val authentication = AuthenticationAttempt()
    private val now = MutableStateFlow(timeProvider.nowMillis())

    private val _events = Channel<ProfileEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    val state: StateFlow<ProfileState> = profileSource.profile
        .flatMapLatest { profile ->
            // The games are read for a guest only: the device holds part of the games of an account.
            if (profile != null) flowOf(profile.toAccount()) else guestState()
        }
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000L),
            profileSource.profile.value?.toAccount() ?: ProfileState.Guest(),
        )

    fun onAction(action: ProfileAction) {
        when (action) {
            ProfileAction.OnCreateAccountClick -> authenticate { session.register() }
            ProfileAction.OnLogInClick -> authenticate { session.login() }
            ProfileAction.OnResume -> now.value = timeProvider.nowMillis()
            // Navigation, handled by the screen root.
            ProfileAction.OnBackClick, ProfileAction.OnSettingsClick, ProfileAction.OnEditProfileClick -> Unit
        }
    }

    private fun authenticate(attempt: suspend () -> Result<Unit>) {
        viewModelScope.launch {
            if (authentication.run(attempt)) _events.send(ProfileEvent.SignedIn)
        }
    }

    private fun guestState(): Flow<ProfileState> {
        val figures: Flow<GuestFigures?> = combine(games.observeFinishedGames(), now) { finished, nowMillis ->
            guestFigures(finished, nowMillis, timeZone)
        }
        return combine(figures.onStart { emit(null) }, authentication.inProgress) { loaded, authenticating ->
            ProfileState.Guest(figures = loaded, isAuthenticating = authenticating)
        }
    }

    private fun UserProfile.toAccount() = ProfileState.Account(
        username = preferredUsername ?: name.orEmpty(),
        initials = initials(),
    )
}
