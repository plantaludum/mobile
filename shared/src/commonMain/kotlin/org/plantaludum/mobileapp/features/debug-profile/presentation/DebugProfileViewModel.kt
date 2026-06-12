package org.plantaludum.mobileapp.features.`debug-profile`.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.plantaludum.mobileapp.core.auth.service.SessionRepository
import org.plantaludum.mobileapp.core.auth.model.SessionState
import org.plantaludum.mobileapp.core.auth.model.UserProfile

class DebugProfileViewModel(
    private val sessionRepository: SessionRepository,
) : ViewModel() {

    val state = sessionRepository.state
        .map { session ->
            DebugProfileState(
                profile = (session as? SessionState.Authenticated)
                    ?.let { UserProfile.fromIdToken(it.tokens.idToken) },
            )
        }
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000L),
            DebugProfileState(),
        )

    fun onLogout() = viewModelScope.launch {
        sessionRepository.logout()
    }
}