package org.plantaludum.mobileapp.core.auth.service

import co.touchlab.kermit.Logger
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.plantaludum.mobileapp.core.auth.model.AuthException

/**
 * The sign-in and sign-up attempts started from one screen. Each screen that offers them owns
 * an instance, so that a second tap is ignored while the browser of the first one is open.
 */
class AuthenticationAttempt {
    private val _inProgress = MutableStateFlow(false)
    val inProgress: StateFlow<Boolean> = _inProgress.asStateFlow()

    /**
     * Runs [authenticate] unless an attempt is already in progress. Returns true when it opened
     * a session. A cancelled or failed attempt is only logged: the screen shows no message.
     */
    suspend fun run(authenticate: suspend () -> Result<Unit>): Boolean {
        if (!_inProgress.compareAndSet(expect = false, update = true)) return false
        try {
            val error = authenticate().exceptionOrNull() ?: return true
            when (error) {
                is AuthException.Cancelled -> Logger.i { "Authentication cancelled by user" }
                else -> Logger.e(error) { "Authentication failed" }
            }
            return false
        } finally {
            _inProgress.value = false
        }
    }
}
