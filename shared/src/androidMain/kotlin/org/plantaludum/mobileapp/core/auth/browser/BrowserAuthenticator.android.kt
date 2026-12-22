package org.plantaludum.mobileapp.core.auth.browser

import org.plantaludum.mobileapp.core.auth.model.AuthException
import org.plantaludum.mobileapp.core.auth.model.TokenSet

import android.content.Intent
import android.net.Uri
import androidx.activity.ComponentActivity
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import net.openid.appauth.AppAuthConfiguration
import net.openid.appauth.AuthorizationException
import net.openid.appauth.AuthorizationRequest
import net.openid.appauth.AuthorizationResponse
import net.openid.appauth.AuthorizationService
import net.openid.appauth.AuthorizationServiceConfiguration
import net.openid.appauth.ResponseTypeValues
import net.openid.appauth.TokenRequest
import net.openid.appauth.TokenResponse
import kotlinx.coroutines.suspendCancellableCoroutine
import java.util.UUID
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.time.Instant

/**
 * Android implementation backed by [AppAuth-Android](https://github.com/openid/AppAuth-Android).
 *
 * AppAuth launches the authorization request in a Chrome Custom Tab, captures the
 * redirect (declared via the `appAuthRedirectScheme` manifest placeholder) and
 * performs the PKCE token exchange.
 */
actual class BrowserAuthenticator(
    private val activityProvider: CurrentActivityProvider,
) {
    actual suspend fun authenticate(request: AuthRequest): AuthResult {
        val activity = activityProvider.current
        // DEV: allow the token exchange to reach a local Keycloak over plain HTTP.
        val appAuthConfig = AppAuthConfiguration.Builder()
            .setConnectionBuilder(DevConnectionBuilder)
            .build()
        val service = AuthorizationService(activity, appAuthConfig)
        try {
            val authResponse = performAuthorization(activity, service, request.toAuthorizationRequest())
            val tokenResponse = performTokenRequest(service, authResponse.createTokenExchangeRequest())
            return AuthResult(tokenResponse.toTokenSet(), authResponse.additionalParameters)
        } finally {
            service.dispose()
        }
    }

    private fun AuthRequest.toAuthorizationRequest(): AuthorizationRequest {
        val serviceConfig = AuthorizationServiceConfiguration(
            Uri.parse(authEndpoint),
            Uri.parse(tokenEndpoint),
        )
        return AuthorizationRequest.Builder(
            serviceConfig,
            clientId,
            ResponseTypeValues.CODE,
            Uri.parse(redirectUri),
        ).setScopes(scopes).setAdditionalParameters(additionalParameters).build()
    }

    private suspend fun performAuthorization(
        activity: ComponentActivity,
        service: AuthorizationService,
        request: AuthorizationRequest,
    ): AuthorizationResponse = suspendCancellableCoroutine { cont ->
        // The 3-arg ActivityResultRegistry#register overload is not lifecycle-bound,
        // so it can be called outside of onCreate and unregistered once we are done.
        var launcher: ActivityResultLauncher<Intent>? = null
        launcher = activity.activityResultRegistry.register(
            "appauth-" + UUID.randomUUID(),
            ActivityResultContracts.StartActivityForResult(),
        ) { result ->
            launcher?.unregister()
            val data = result.data
            val response = data?.let { AuthorizationResponse.fromIntent(it) }
            val error = data?.let { AuthorizationException.fromIntent(it) }
            when {
                response != null -> cont.resume(response)
                error != null -> cont.resumeWithException(error.toAuthException())
                else -> cont.resumeWithException(AuthException.Cancelled())
            }
        }
        cont.invokeOnCancellation { launcher.unregister() }
        launcher.launch(service.getAuthorizationRequestIntent(request))
    }

    private suspend fun performTokenRequest(
        service: AuthorizationService,
        request: TokenRequest,
    ): TokenResponse = suspendCancellableCoroutine { cont ->
        service.performTokenRequest(request) { response, error ->
            when {
                response != null -> cont.resume(response)
                else -> cont.resumeWithException(
                    error?.toAuthException() ?: AuthException.Failed("Token request failed")
                )
            }
        }
    }
}

private fun AuthorizationException.toAuthException(): AuthException =
    if (this == AuthorizationException.GeneralErrors.USER_CANCELED_AUTH_FLOW) {
        AuthException.Cancelled()
    } else {
        AuthException.Failed(errorDescription ?: error ?: "Authorization failed", this)
    }

private fun TokenResponse.toTokenSet(): TokenSet = TokenSet(
    accessToken = accessToken ?: throw AuthException.Failed("Missing access token"),
    refreshToken = refreshToken.orEmpty(),
    idToken = idToken.orEmpty(),
    expiresAt = Instant.fromEpochMilliseconds(accessTokenExpirationTime ?: 0L),
)