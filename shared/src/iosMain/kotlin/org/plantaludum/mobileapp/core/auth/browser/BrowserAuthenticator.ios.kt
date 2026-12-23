@file:OptIn(ExperimentalForeignApi::class)

package org.plantaludum.mobileapp.core.auth.browser

import org.plantaludum.mobileapp.core.auth.model.AuthException
import org.plantaludum.mobileapp.core.auth.model.TokenSet

import swiftPMImport.Plantaludum.shared.OIDAuthState
import swiftPMImport.Plantaludum.shared.OIDAuthorizationRequest
import swiftPMImport.Plantaludum.shared.OIDExternalUserAgentIOS
import swiftPMImport.Plantaludum.shared.OIDExternalUserAgentSessionProtocol
import swiftPMImport.Plantaludum.shared.OIDResponseTypeCode
import swiftPMImport.Plantaludum.shared.OIDServiceConfiguration
import swiftPMImport.Plantaludum.shared.OIDTokenResponse
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.suspendCancellableCoroutine
import platform.Foundation.NSError
import platform.Foundation.NSURL
import platform.Foundation.timeIntervalSince1970
import platform.UIKit.UIViewController
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.time.Instant

/**
 * iOS implementation backed by [AppAuth-iOS](https://github.com/openid/AppAuth-iOS).
 *
 * AppAuth presents the authorization request through `ASWebAuthenticationSession`,
 * which transparently captures the custom-scheme redirect, then performs the PKCE
 * token exchange. The in-flight session is retained for the duration of the flow so
 * it is not deallocated while the browser is open.
 */
actual class BrowserAuthenticator(
    private val presentingViewController: () -> UIViewController,
) {
    private var currentSession: OIDExternalUserAgentSessionProtocol? = null

    actual suspend fun authenticate(request: AuthRequest): AuthResult =
        suspendCancellableCoroutine { cont ->
            cont.invokeOnCancellation { currentSession?.cancel() }

            val userAgent = OIDExternalUserAgentIOS(
                presentingViewController = presentingViewController(),
            )

            currentSession = OIDAuthState.authStateByPresentingAuthorizationRequest(
                request.toAuthorizationRequest(),
                userAgent,
            ) { authState, error ->
                currentSession = null
                val tokenResponse = authState?.lastTokenResponse
                when {
                    tokenResponse != null ->
                        runCatching {
                            AuthResult(
                                tokens = tokenResponse.toTokenSet(),
                                responseParameters = authState.lastAuthorizationResponse.additionalParameters.toStringMap(),
                            )
                        }
                            .onSuccess(cont::resume)
                            .onFailure(cont::resumeWithException)

                    else -> cont.resumeWithException(error.toAuthException())
                }
            }
        }

    private fun AuthRequest.toAuthorizationRequest(): OIDAuthorizationRequest {
        val configuration = OIDServiceConfiguration(
            authorizationEndpoint = NSURL(string = authEndpoint),
            tokenEndpoint = NSURL(string = tokenEndpoint),
        )
        return OIDAuthorizationRequest(
            configuration = configuration,
            clientId = clientId,
            scopes = scopes,
            redirectURL = NSURL(string = redirectUri),
            responseType = OIDResponseTypeCode ?: "code",
            additionalParameters = additionalParameters.ifEmpty { null }?.toMap<Any?, Any?>(),
        )
    }
}

private fun Map<Any?, *>?.toStringMap(): Map<String, String> =
    orEmpty().mapNotNull { (key, value) -> (key as? String)?.let { name -> (value as? String)?.let { name to it } } }.toMap()

private fun NSError?.toAuthException(): AuthException =
    // AppAuth domain code -3 == OIDErrorCodeUserCanceledAuthorizationFlow.
    if (this != null && this.code == -3L) {
        AuthException.Cancelled()
    } else {
        AuthException.Failed(this?.localizedDescription ?: "Authentication failed")
    }

private fun OIDTokenResponse.toTokenSet(): TokenSet = TokenSet(
    accessToken = accessToken ?: throw AuthException.Failed("Missing access token"),
    refreshToken = refreshToken.orEmpty(),
    idToken = idToken.orEmpty(),
    expiresAt = Instant.fromEpochMilliseconds(
        ((accessTokenExpirationDate?.timeIntervalSince1970 ?: 0.0) * 1000).toLong()
    ),
)