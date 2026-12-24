package org.plantaludum.mobileapp.features.onboarding.presentation.welcome

import org.plantaludum.mobileapp.core.analytics.AuthOrigin
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import co.touchlab.kermit.Logger
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.plantaludum.mobileapp.core.auth.model.SessionState
import org.plantaludum.mobileapp.core.auth.service.AuthenticationAttempt
import org.plantaludum.mobileapp.core.auth.service.SessionRepository
import org.plantaludum.mobileapp.core.domain.onError
import org.plantaludum.mobileapp.core.domain.onSuccess
import org.plantaludum.mobileapp.features.onboarding.domain.WELCOME_PHOTO_COUNT
import org.plantaludum.mobileapp.features.onboarding.domain.WelcomePhotoRepository

class WelcomeViewModel(
    private val welcomePhotoRepository: WelcomePhotoRepository,
    private val sessionRepository: SessionRepository,
) : ViewModel() {

    private val authentication = AuthenticationAttempt()
    private var guestEntryStarted = false

    private val _state = MutableStateFlow(WelcomeState())
    val state = _state
        .onStart {
            loadBackgroundPhotos()
            observeSession()
            observeAuthentication()
        }
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000L),
            _state.value
        )

    fun onAction(action: WelcomeAction) {
        when (action) {
            // The session state opens the main area after a success, in observeSession().
            WelcomeAction.OnLoginClick -> viewModelScope.launch { authentication.run { sessionRepository.login(AuthOrigin.Welcome) } }
            WelcomeAction.OnSignUpClick -> viewModelScope.launch { authentication.run { sessionRepository.register(AuthOrigin.Welcome) } }
            WelcomeAction.OnContinueWithoutAccountClick -> continueAsGuest()
        }
    }

    private fun continueAsGuest() {
        if (guestEntryStarted) return
        guestEntryStarted = true
        viewModelScope.launch {
            // The choice is stored before the navigation, which removes this screen and its scope.
            sessionRepository.continueAsGuest()
            _state.update { it.copy(enterAsGuest = true) }
        }
    }

    private fun observeAuthentication() {
        authentication.inProgress
            .onEach { inProgress -> _state.update { it.copy(isAuthenticating = inProgress) } }
            .launchIn(viewModelScope)
    }

    private fun observeSession() {
        sessionRepository.state
            .onEach { session ->
                _state.update { it.copy(isLoggedIn = session is SessionState.Authenticated) }
            }
            .launchIn(viewModelScope)
    }

    // The photos are decorative: a failure leaves the grid empty and shows no message.
    private fun loadBackgroundPhotos() = viewModelScope.launch {
        welcomePhotoRepository
            .getPhotos()
            .onSuccess { photos ->
                _state.update { it.copy(backgroundPhotos = photos.take(WELCOME_PHOTO_COUNT)) }
            }
            .onError { error ->
                Logger.w { "Welcome photos not loaded: $error" }
            }
    }

}
