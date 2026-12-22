package org.plantaludum.mobileapp.core.auth.service

import co.touchlab.kermit.Logger
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * The sign-out asked from one screen: the confirmation dialog, then the sign-out itself. Each
 * screen that offers it owns an instance, so that a second confirmation is ignored while the
 * first one runs.
 */
class SignOutConfirmation(private val session: SessionRepository) {

    data class State(val isDialogOpen: Boolean = false, val isSigningOut: Boolean = false)

    private val _state = MutableStateFlow(State())
    val state: StateFlow<State> = _state.asStateFlow()

    fun ask() = _state.update { if (it.isSigningOut) it else it.copy(isDialogOpen = true) }

    fun dismiss() = _state.update { it.copy(isDialogOpen = false) }

    /**
     * Closes the dialog and marks the sign-out as started. Returns false when no dialog was open,
     * as for a second tap. It does not suspend, so that the caller knows the answer before the
     * next tap is handled; the caller then calls [signOut].
     */
    fun confirm(): Boolean {
        var started = false
        _state.update {
            started = it.isDialogOpen && !it.isSigningOut
            if (started) State(isDialogOpen = false, isSigningOut = true) else it
        }
        return started
    }

    /** Ends the session. Returns false when it failed: the user is then still signed in. */
    suspend fun signOut(): Boolean = try {
        session.logout()
        true
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Logger.e(e) { "Sign-out failed" }
        _state.value = State()
        false
    }
}
