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
import org.plantaludum.api.sdk.PlantaludumClient
import org.plantaludum.mobileapp.core.auth.service.SessionRepository
import org.plantaludum.mobileapp.core.data.ApiClient
import kotlin.coroutines.cancellation.CancellationException

class DebugProfileViewModel(
    private val sessionRepository: SessionRepository,
    private val apiClient: ApiClient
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
        sessionRepository.profile
            .onEach { profile -> _state.update { it.copy(profile = profile) } }
            .launchIn(viewModelScope)
    }

    private fun testApiCall() {
        if (_state.value.isCallingApi) return
        viewModelScope.launch {
            _state.update { it.copy(isCallingApi = true, apiResult = null, apiError = null) }
            try {
                val response = apiClient.users.getUserInfo()
                apiClient.quizzes.searchQuizzes()
                val body = response.body()
                if (response.success) {
                    _state.update { it.copy(isCallingApi = false, apiResult = body.toString()) }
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
