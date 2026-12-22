package org.plantaludum.mobileapp.core.auth.service

import org.plantaludum.mobileapp.core.auth.model.AccountAction
import org.plantaludum.mobileapp.core.auth.model.AccountActionResult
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
     * Opens the page of [action] in the browser and returns the tokens the server issued when it
     * came back, without storing them: the caller first checks whose tokens they are. Throws as
     * [login] does when the browser is closed or the server sends no code.
     */
    suspend fun accountAction(action: AccountAction): AccountActionResult

    /** Replaces the stored tokens. */
    suspend fun store(tokens: TokenSet)

    /**
     * Exchanges [refreshToken] for a new persisted [TokenSet]. Throws
     * [org.plantaludum.mobileapp.core.auth.model.AuthException.Rejected] when the server refuses
     * the refresh token; any other failure means the server could not answer the request.
     */
    suspend fun refresh(refreshToken: String, idToken: String = ""): TokenSet
}
