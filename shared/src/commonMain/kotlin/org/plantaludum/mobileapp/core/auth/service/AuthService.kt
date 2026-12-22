package org.plantaludum.mobileapp.core.auth.service

import org.plantaludum.mobileapp.core.auth.config.AuthConfig
import org.plantaludum.mobileapp.core.auth.browser.AuthRequest
import org.plantaludum.mobileapp.core.auth.browser.BrowserAuthenticator
import org.plantaludum.mobileapp.core.auth.model.AccountAction
import org.plantaludum.mobileapp.core.auth.model.AccountActionResult
import org.plantaludum.mobileapp.core.auth.model.AccountActionStatus
import org.plantaludum.mobileapp.core.auth.model.AuthException
import org.plantaludum.mobileapp.core.auth.model.TokenSet
import org.plantaludum.mobileapp.core.auth.token.SecureTokenStore
import org.plantaludum.mobileapp.core.auth.token.TokenResponse
import org.plantaludum.mobileapp.core.auth.token.toTokenSet

import co.touchlab.kermit.Logger
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.forms.FormDataContent
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.http.Parameters
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import kotlin.coroutines.cancellation.CancellationException

/**
 * Entry point for authentication.
 *
 * [login] and [register] run the authorization-code + PKCE flow via
 * [BrowserAuthenticator] / AppAuth; [refresh] exchanges a refresh token for a new
 * [TokenSet] directly against the token endpoint. Both persist the resulting tokens through
 * [SecureTokenStore]. [accountAction] runs the same browser flow and persists nothing.
 */
class AuthService(
    private val config: AuthConfig,
    private val browser: BrowserAuthenticator,
    private val tokenStore: SecureTokenStore,
    private val httpClient: HttpClient,
) : SessionAuthenticator {
    override suspend fun login(): TokenSet = authenticate(config.authEndpoint)
    override suspend fun register(): TokenSet = authenticate(config.registrationEndpoint)

    override suspend fun currentTokens(): TokenSet? = tokenStore.load()

    override suspend fun accountAction(action: AccountAction): AccountActionResult {
        val result = browser.authenticate(
            authRequest(config.authEndpoint, mapOf(ACTION_PARAMETER to action.parameter)),
        )
        return AccountActionResult(
            tokens = result.tokens,
            status = AccountActionStatus.fromParameter(result.responseParameters[ACTION_STATUS_PARAMETER]),
        )
    }

    override suspend fun store(tokens: TokenSet) = tokenStore.save(tokens)

    /**
     * Ends the session server-side (RP-initiated logout, revoking the refresh
     * token / Keycloak session) and then clears the local tokens. The server call
     * is best-effort: local tokens are always cleared.
     */
    override suspend fun logout() {
        tokenStore.load()?.let { tokens ->
            try {
                endSession(tokens.refreshToken)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                Logger.w(e) { "Server-side logout failed; clearing local session anyway" }
            }
        }
        tokenStore.clear()
    }

    private suspend fun endSession(refreshToken: String) {
        val response = httpClient.post(config.endSessionEndpoint) {
            contentType(ContentType.Application.FormUrlEncoded)
            setBody(
                FormDataContent(
                    Parameters.build {
                        append("client_id", config.clientId)
                        append("refresh_token", refreshToken)
                    }
                )
            )
        }
        if (!response.status.isSuccess()) {
            throw AuthException.Failed("Logout failed: ${response.status}")
        }
    }

    /** Exchanges [refreshToken] for a fresh [TokenSet] and persists it. */
    override suspend fun refresh(refreshToken: String, idToken: String): TokenSet =
        httpClient.requestTokenRefresh(config.tokenEndpoint, config.clientId, refreshToken, idToken)
            .also { tokenStore.save(it) }

    private suspend fun authenticate(authEndpoint: String): TokenSet {
        val tokens = browser.authenticate(authRequest(authEndpoint)).tokens
        tokenStore.save(tokens)
        return tokens
    }

    private fun authRequest(authEndpoint: String, additionalParameters: Map<String, String> = emptyMap()) = AuthRequest(
        authEndpoint = authEndpoint,
        tokenEndpoint = config.tokenEndpoint,
        clientId = config.clientId,
        redirectUri = config.redirectUri,
        scopes = config.scopes.split(' ').filter { it.isNotBlank() },
        additionalParameters = additionalParameters,
    )

    private companion object {
        const val ACTION_PARAMETER = "kc_action"
        const val ACTION_STATUS_PARAMETER = "kc_action_status"
    }
}

/**
 * Runs the `refresh_token` grant against [tokenEndpoint]. A 400 or 401 answer is an explicit
 * refusal ([AuthException.Rejected]); any other non-2xx status is [AuthException.Failed]; network
 * and timeout exceptions propagate unchanged.
 */
internal suspend fun HttpClient.requestTokenRefresh(
    tokenEndpoint: String,
    clientId: String,
    refreshToken: String,
    idToken: String,
): TokenSet {
    val response = post(tokenEndpoint) {
        // Override the client's default JSON content type: the token endpoint
        // expects application/x-www-form-urlencoded.
        contentType(ContentType.Application.FormUrlEncoded)
        setBody(
            FormDataContent(
                Parameters.build {
                    append("grant_type", "refresh_token")
                    append("client_id", clientId)
                    append("refresh_token", refreshToken)
                }
            )
        )
    }
    when {
        response.status == HttpStatusCode.BadRequest || response.status == HttpStatusCode.Unauthorized ->
            throw AuthException.Rejected("Token refresh rejected: ${response.status}")
        !response.status.isSuccess() ->
            throw AuthException.Failed("Token refresh failed: ${response.status}")
    }
    return response.body<TokenResponse>().toTokenSet(
        previousRefreshToken = refreshToken,
        previousIdToken = idToken,
    )
}
