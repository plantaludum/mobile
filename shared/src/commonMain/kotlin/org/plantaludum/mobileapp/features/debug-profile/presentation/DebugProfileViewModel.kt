package org.plantaludum.mobileapp.features.`debug-profile`.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import co.touchlab.kermit.Logger
import io.ktor.client.statement.bodyAsText
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.plantaludum.mobileapp.core.auth.service.ProfileSource
import org.plantaludum.mobileapp.core.data.ApiClient
import kotlin.coroutines.cancellation.CancellationException

class DebugProfileViewModel(
    private val profileSource: ProfileSource,
    private val apiClient: ApiClient,
    private val logoutAction: suspend () -> Unit,
) : ViewModel() {

    private val _state = MutableStateFlow(DebugProfileState())
    val state = _state.asStateFlow()

    init {
        observeSessionProfile()
    }

    fun onAction(action: DebugProfileAction) {
        when (action) {
            DebugProfileAction.LogoutAction -> logout()
            DebugProfileAction.TestApiCall -> testApiCall()
        }
    }

    private fun observeSessionProfile() {
        profileSource.profile
            .onEach { profile -> _state.update { it.copy(profile = profile) } }
            .launchIn(viewModelScope)
    }

    /**
     * Calls `GET /api/user/info` and reports what actually came back.
     *
     * A non-2xx response (401 without a valid token, 404 from a wrong host/port, …) is
     * reported as an HTTP error with the server body; it is never handed to the
     * `AuthenticatedUser` deserializer, which would otherwise surface a misleading
     * "fields ... are missing" serialization error.
     */
    private fun testApiCall() {
        if (_state.value.isCallingApi) return
        viewModelScope.launch {
            _state.update { it.copy(isCallingApi = true, apiResult = null, apiError = null) }
            try {
                val response = apiClient.users.getUserInfo()
                val http = response.response
                val url = http.call.request.url
                if (response.success) {
                    val body = response.body()
                    _state.update {
                        it.copy(
                            isCallingApi = false,
                            apiResult = "${response.status} $url\n$body",
                        )
                    }
                } else {
                    val body = runCatching { http.bodyAsText() }
                        .getOrDefault("")
                        .take(MAX_ERROR_BODY)
                    Logger.w { "GET $url -> ${response.status}" }
                    _state.update {
                        it.copy(
                            isCallingApi = false,
                            // Spring's resource server rejects a missing/expired token with an
                            // empty 401: say so instead of showing a blank body.
                            apiError = "HTTP ${response.status} sur $url\n" +
                                body.ifBlank { EMPTY_BODY_HINT },
                        )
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
        logoutAction()
    }

    private companion object {
        const val MAX_ERROR_BODY = 400
        const val EMPTY_BODY_HINT =
            "(corps vide — jeton absent/expiré ou mauvais hôte : voir l'URL ci-dessus)"
    }
}
