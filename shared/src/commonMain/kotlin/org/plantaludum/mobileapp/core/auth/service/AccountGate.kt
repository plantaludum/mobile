package org.plantaludum.mobileapp.core.auth.service

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * The single place that notices a change of the signed-in account (sign-in, sign-out, switch) and
 * then drops the bearer token cached by the HTTP client. Every feature that sends account data
 * asks [currentSubject] before it sends, so that no request carries the token of another account.
 *
 * The features share one instance. With one detection each, the second feature to notice a change
 * would drop the token again while the first one is sending with the new one.
 */
class AccountGate(
    private val profileSource: ProfileSource,
    private val clearToken: () -> Unit,
) {
    private val mutex = Mutex()
    private var knownAccount: Any? = NO_ACCOUNT_YET

    /**
     * The account signed in now, or null for a guest. When it is not the account of the previous
     * call, the cached token is dropped before this returns. The first call drops it too, because
     * the client may hold a token from before this gate existed.
     */
    suspend fun currentSubject(): String? = mutex.withLock {
        val subject = profileSource.profile.value?.subject
        if (subject != knownAccount) {
            knownAccount = subject
            clearToken()
        }
        subject
    }

    private companion object {
        val NO_ACCOUNT_YET = Any()
    }
}
