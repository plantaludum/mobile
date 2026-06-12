package org.plantaludum.mobileapp.features.`debug-profile`.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import co.touchlab.kermit.Logger
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText
import io.ktor.http.isSuccess
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.plantaludum.mobileapp.core.auth.model.SessionState
import org.plantaludum.mobileapp.core.auth.model.UserProfile
import org.plantaludum.mobileapp.core.auth.service.SessionRepository
import kotlin.coroutines.cancellation.CancellationException

class DebugProfileViewModel(
    private val sessionRepository: SessionRepository,
    private val apiClient: HttpClient,
    private val userInfoUrl: String,
) : ViewModel() {

    private val _state = MutableStateFlow(DebugProfileState())
    val state = _state
        .onStart { observeSessionProfile() }
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000L),
            DebugProfileState(),
        )

    fun onAction(action: DebugProfileAction) {
        when (action) {
            DebugProfileAction.LogoutAction -> logout()
            DebugProfileAction.TestApiCall -> testApiCall()
        }
    }

    private fun observeSessionProfile() {
        sessionRepository.state
            .onEach { session ->
                val profile = (session as? SessionState.Authenticated)
                    ?.let { UserProfile.fromIdToken(it.tokens.idToken) }
                _state.update { it.copy(profile = profile) }
            }
            .launchIn(viewModelScope)
    }

    private fun testApiCall() {
        if (_state.value.isCallingApi) return
        viewModelScope.launch {
            _state.update { it.copy(isCallingApi = true, apiResult = null, apiError = null) }
            try {
                val response = apiClient.get(userInfoUrl)
                val body = response.bodyAsText()
                if (response.status.isSuccess()) {
                    _state.update { it.copy(isCallingApi = false, apiResult = body) }
                } else {
                    _state.update {
                        it.copy(isCallingApi = false, apiError = "HTTP ${response.status}: $body")
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Logger.e(e) { "API call failed" }
                _state.update { it.copy(isCallingApi = false, apiError = e.message ?: "Erreur réseau") }
            }
        }
    }

    private fun logout() = viewModelScope.launch {
        sessionRepository.logout()
    }
}
