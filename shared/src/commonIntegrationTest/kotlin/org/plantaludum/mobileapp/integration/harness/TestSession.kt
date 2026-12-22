package org.plantaludum.mobileapp.integration.harness

import org.plantaludum.mobileapp.core.auth.model.AccountAction
import org.plantaludum.mobileapp.core.auth.model.AccountActionResult
import org.plantaludum.mobileapp.core.auth.model.AuthException
import org.plantaludum.mobileapp.core.auth.model.TokenSet
import org.plantaludum.mobileapp.core.auth.service.SessionAuthenticator
import org.plantaludum.mobileapp.core.auth.service.testIdToken
import kotlin.time.Instant

/**
 * The authentication server and the browser of the harness. It starts signed out. The browser
 * is out of reach of a scenario, so each property says what it would bring back: [signsInAs]
 * for the login page, [accountAction] for an account page, [refusesRenewal] for the token
 * endpoint. Scenarios sign in with `app.signIn`, which goes through the production session.
 */
internal class TestSession : SessionAuthenticator {
    /** The stored tokens, as the secure storage of the device holds them. */
    var tokens: TokenSet? = null

    /** The account that the login and registration pages open, or null when they are closed without signing in. */
    var signsInAs: TokenSet? = null

    /** The token endpoint refuses the session, as it does for a deleted account or a revoked session. */
    var refusesRenewal = false

    /** What an account page brings back. The default is a browser closed without an answer of the server. */
    var accountAction: suspend (AccountAction) -> AccountActionResult = { throw AuthException.Cancelled() }

    val openedActions = mutableListOf<AccountAction>()
    var serverLogouts = 0

    /** The access token never expires, so that no scenario refreshes it by accident. */
    fun account(subject: String, username: String, email: String? = null, emailVerified: Boolean? = null) = TokenSet(
        accessToken = "access-$subject",
        refreshToken = "refresh-$subject",
        idToken = testIdToken(subject, username, email, emailVerified),
        expiresAt = Instant.DISTANT_FUTURE,
    )

    override suspend fun login(): TokenSet = signsInAs?.also { tokens = it } ?: throw AuthException.Cancelled()
    override suspend fun register(): TokenSet = login()
    override suspend fun currentTokens(): TokenSet? = tokens

    override suspend fun logout() {
        serverLogouts++
        tokens = null
    }

    override suspend fun accountAction(action: AccountAction): AccountActionResult {
        openedActions += action
        return accountAction.invoke(action)
    }

    override suspend fun store(tokens: TokenSet) {
        this.tokens = tokens
    }

    override suspend fun refresh(refreshToken: String, idToken: String): TokenSet {
        if (refusesRenewal) throw AuthException.Rejected("The harness refuses the session")
        return checkNotNull(tokens) { "No token to refresh" }.copy(accessToken = "renewed").also { tokens = it }
    }
}
