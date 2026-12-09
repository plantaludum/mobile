package org.plantaludum.mobileapp.core.auth.service

import org.plantaludum.mobileapp.core.auth.model.TokenSet

/**
 * What [SessionRepository] needs from the OpenID Connect layer. [AuthService] is the only
 * production implementation; the interface exists so that the session rules can be tested
 * without the platform browser and secure storage.
 */
interface SessionAuthenticator {
    suspend fun login(): TokenSet
    suspend fun register(): TokenSet
    suspend fun currentTokens(): TokenSet?
    suspend fun logout()

    /**
     * Exchanges [refreshToken] for a new persisted [TokenSet]. Throws
     * [org.plantaludum.mobileapp.core.auth.model.AuthException.Rejected] when the server refuses
     * the refresh token; any other failure means the server could not answer the request.
     */
    suspend fun refresh(refreshToken: String, idToken: String = ""): TokenSet
}
