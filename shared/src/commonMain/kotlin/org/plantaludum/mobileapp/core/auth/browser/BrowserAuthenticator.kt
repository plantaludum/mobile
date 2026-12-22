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
    suspend fun authenticate(request: AuthRequest): AuthResult
}

/**
 * What the browser flow brought back. [responseParameters] holds the parameters of the
 * authorization response that OAuth does not define, such as `kc_action_status`.
 */
data class AuthResult(
    val tokens: TokenSet,
    val responseParameters: Map<String, String> = emptyMap(),
)

data class AuthRequest(
    val authEndpoint: String,
    val tokenEndpoint: String,
    val clientId: String,
    val redirectUri: String,
    val scopes: List<String>,
    /** Parameters added to the authorization request, such as `kc_action`. */
    val additionalParameters: Map<String, String> = emptyMap(),
)