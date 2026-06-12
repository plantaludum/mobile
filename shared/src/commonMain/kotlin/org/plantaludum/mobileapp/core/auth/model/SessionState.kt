package org.plantaludum.mobileapp.core.auth.model

/** Observable authentication state, the single source of truth for the session. */
sealed interface SessionState {
    /** Initial state while the persisted session is being restored. */
    data object Loading : SessionState

    data object Unauthenticated : SessionState

    data class Authenticated(val tokens: TokenSet) : SessionState
}