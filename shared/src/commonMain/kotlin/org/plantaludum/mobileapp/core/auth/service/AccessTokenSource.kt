package org.plantaludum.mobileapp.core.auth.service

/** Where a feature asks whether a request can be sent with the identity of the user. */
interface AccessTokenSource {
    /**
     * A non-expired access token, or null for a guest and when no fresh token can be obtained,
     * as when the authentication server cannot be reached. A request then goes out without the
     * identity of the user, and the API answers as it would to a guest.
     */
    suspend fun validAccessToken(): String?
}
