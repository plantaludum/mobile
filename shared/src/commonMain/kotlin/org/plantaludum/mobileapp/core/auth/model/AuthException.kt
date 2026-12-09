package org.plantaludum.mobileapp.core.auth.model

/** Base type for failures raised while running the OpenID Connect flow. */
sealed class AuthException(message: String, cause: Throwable? = null) :
    Exception(message, cause) {

    /** The user dismissed the browser before completing authentication. */
    class Cancelled : AuthException("Authentication was cancelled by the user")

    /** The authorization or token request failed. */
    class Failed(message: String, cause: Throwable? = null) :
        AuthException(message, cause)

    /**
     * The token endpoint explicitly refused the refresh token (HTTP 400/401, typically
     * `invalid_grant`: expired, revoked or SSO session ended). Only this failure ends the session;
     * an unreachable server or a 5xx/429 leaves it in place.
     */
    class Rejected(message: String) : AuthException(message)
}
