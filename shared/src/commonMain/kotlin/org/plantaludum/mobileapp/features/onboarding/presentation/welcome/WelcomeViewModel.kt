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
import org.plantaludum.mobileapp.features.onboarding.domain.PlantRepository

class WelcomeViewModel(
    private val plantRepository: PlantRepository,
    private val sessionRepository: SessionRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(WelcomeState())
    val state = _state
        .onStart {
            loadBackgroundPlants()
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

    private fun loadBackgroundPlants() = viewModelScope.launch {
        plantRepository
            .getRandomPlants(20)
            .onSuccess { plants ->
                Logger.i { plants.toString() }
                _state.update {
                    it.copy(
                        backgroundPlants = plants
                    )
                }
            }
            .onError {
                Logger.e { it.toString() }
            }
    }

}