package org.plantaludum.mobileapp.core.auth.service

import io.ktor.client.engine.mock.MockEngine
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.CancellationException
import org.plantaludum.mobileapp.core.auth.model.TokenSet
import org.plantaludum.mobileapp.core.database.maintenance.CacheMaintenanceDao
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi

@OptIn(ExperimentalEncodingApi::class)
internal fun testIdToken(subject: String, username: String = "jane"): String {
    val payload = Base64.UrlSafe.withPadding(Base64.PaddingOption.ABSENT)
        .encode("""{"sub":"$subject","preferred_username":"$username"}""".encodeToByteArray())
    return "e30.$payload.signature"
}

internal object NoCacheMaintenance : CacheMaintenanceDao {
    override suspend fun clearQuizzes() = Unit
    override suspend fun clearTaxons() = Unit
}

/**
 * In-memory stand-in for [AuthService]: token storage lives in [stored], and [refresh] runs the
 * real HTTP refresh request against [engine], so that the status classification under test is
 * the production one. [login] and [register] stand for the browser: they return the tokens of
 * the account or throw as a cancelled or failed attempt does.
 */
internal class TestAuthenticator(
    var stored: TokenSet? = null,
    var engine: MockEngine = tokenEndpoint(HttpStatusCode.OK),
    var login: suspend () -> TokenSet = { error("unused") },
    var register: suspend () -> TokenSet = { error("unused") },
    private val currentTokens: (suspend () -> TokenSet?)? = null,
) : SessionAuthenticator {
    var loginCalls = 0
    var refreshCalls = 0
    var logoutCalls = 0
    var cancelRefresh = false

    override suspend fun login(): TokenSet {
        loginCalls++
        return login.invoke().also { stored = it }
    }

    override suspend fun register(): TokenSet = register.invoke().also { stored = it }
    override suspend fun currentTokens(): TokenSet? = currentTokens?.invoke() ?: stored
    override suspend fun logout() { logoutCalls++; stored = null }
    override suspend fun refresh(refreshToken: String, idToken: String): TokenSet {
        refreshCalls++
        if (cancelRefresh) throw CancellationException("cancelled")
        return testHttpClient(engine)
            .requestTokenRefresh("http://keycloak.test/token", "client", refreshToken, idToken)
            .also { stored = it }
    }
}
