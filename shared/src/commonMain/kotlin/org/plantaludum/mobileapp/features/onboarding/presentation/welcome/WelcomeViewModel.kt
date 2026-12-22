package org.plantaludum.mobileapp.features.onboarding.presentation.welcome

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
import org.plantaludum.mobileapp.core.auth.model.AuthException
import org.plantaludum.mobileapp.core.auth.service.SessionRepository
import org.plantaludum.mobileapp.core.auth.model.SessionState
import org.plantaludum.mobileapp.core.domain.onError
import org.plantaludum.mobileapp.core.domain.onSuccess
import org.plantaludum.mobileapp.features.onboarding.domain.WELCOME_PHOTO_COUNT
import org.plantaludum.mobileapp.features.onboarding.domain.WelcomePhotoRepository

class WelcomeViewModel(
    private val welcomePhotoRepository: WelcomePhotoRepository,
    private val sessionRepository: SessionRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(WelcomeState())
    val state = _state
        .onStart {
            loadBackgroundPhotos()
            observeSession()
        }
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000L),
            _state.value
        )

    fun onAction(action: WelcomeAction) {
        when (action) {
            WelcomeAction.OnLoginClick -> authenticate { sessionRepository.login() }
            WelcomeAction.OnSignUpClick -> authenticate { sessionRepository.register() }
            // Guest entry is pure navigation, owned by WelcomeScreenRoot: no token, no
            // session change (the API's public endpoints accept anonymous callers).
            WelcomeAction.OnContinueWithoutAccountClick -> Unit
        }
    }

    private fun authenticate(flow: suspend () -> Result<Unit>) {
        if (_state.value.isAuthenticating) return
        viewModelScope.launch {
            _state.update { it.copy(isAuthenticating = true, errorMessage = null) }
            flow()
                .onSuccess {
                    // isLoggedIn is driven by the session state in observeSession().
                    _state.update { it.copy(isAuthenticating = false) }
                }
                .onFailure { error ->
                    when (error) {
                        is AuthException.Cancelled -> {
                            Logger.i { "Authentication cancelled by user" }
                            _state.update { it.copy(isAuthenticating = false) }
                        }

                        else -> {
                            Logger.e(error) { "Authentication failed" }
                            _state.update { it.copy(isAuthenticating = false, errorMessage = error.message) }
                        }
                    }
                }
        }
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