package org.plantaludum.mobileapp.core.auth.service

/** What a connection check needs from the session. */
interface SessionRenewal {
    /**
     * Renews the session when its access token has expired. Unlike an ordinary request, it does
     * not wait for the delay that follows a failed renewal: the check runs because something
     * says that the server may answer again.
     */
    suspend fun renewForConnectionCheck(): RenewalOutcome
}

enum class RenewalOutcome {
    /** No session, or an access token that has not expired. */
    NotNeeded,
    Renewed,

    /** The authentication server gave no usable answer. The session is kept. */
    Unreachable,

    /** The authentication server refused the session, which is over. */
    Refused,
}
