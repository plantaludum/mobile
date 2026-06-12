package org.plantaludum.mobileapp.core.auth.browser

import org.plantaludum.mobileapp.core.auth.model.TokenSet

/**
 * Platform-specific driver of the OpenID Connect authorization-code + PKCE flow.
 *
 * Backed by AppAuth-Android and AppAuth-iOS, which open the system browser
 * (Custom Tab / `ASWebAuthenticationSession`), handle PKCE and perform the token
 * exchange, returning the resulting [TokenSet].
 */
expect class BrowserAuthenticator {
    suspend fun authenticate(request: AuthRequest): TokenSet
}

data class AuthRequest(
    val authEndpoint: String,
    val tokenEndpoint: String,
    val clientId: String,
    val redirectUri: String,
    val scopes: List<String>,
)