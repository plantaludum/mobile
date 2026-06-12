package org.plantaludum.mobileapp.core.auth.model

/** Base type for failures raised while running the OpenID Connect flow. */
sealed class AuthException(message: String, cause: Throwable? = null) :
    Exception(message, cause) {

    /** The user dismissed the browser before completing authentication. */
    class Cancelled : AuthException("Authentication was cancelled by the user")

    /** The authorization or token request failed. */
    class Failed(message: String, cause: Throwable? = null) :
        AuthException(message, cause)
}
