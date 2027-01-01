package org.plantaludum.mobileapp.core.auth.service

import io.ktor.client.engine.mock.MockEngine
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import okio.IOException
import org.plantaludum.mobileapp.core.auth.model.AccountAction
import org.plantaludum.mobileapp.core.auth.model.AccountActionResult
import org.plantaludum.mobileapp.core.auth.model.TokenSet
import org.plantaludum.mobileapp.core.database.maintenance.CacheMaintenanceDao
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi
import kotlin.time.Clock
import kotlin.time.ExperimentalTime

/** An ID token with the claims the app reads. [email] and [emailVerified] are left out when null. */
@OptIn(ExperimentalEncodingApi::class)
internal fun testIdToken(
    subject: String,
    username: String = "jane",
    email: String? = null,
    emailVerified: Boolean? = null,
): String {
    val claims = buildList {
        add(""""sub":"$subject"""")
        add(""""preferred_username":"$username"""")
        email?.let { add(""""email":"$it"""") }
        emailVerified?.let { add(""""email_verified":$it""") }
    }
    val payload = Base64.UrlSafe.withPadding(Base64.PaddingOption.ABSENT)
        .encode(claims.joinToString(",", "{", "}").encodeToByteArray())
    return "e30.$payload.signature"
}

internal object NoCacheMaintenance : CacheMaintenanceDao {
    override suspend fun clearQuizzes() = Unit
    override suspend fun clearTaxons() = Unit
    override suspend fun clearAccountProfiles() = Unit
    override suspend fun clearAccountProfileSections() = Unit
    override suspend fun clearSpeciesDetails() = Unit
}

/** In-memory flag. [failing] makes every write throw, as a full or broken storage does. */
internal class FakeAccountDeletionStore(var started: Boolean = false) : AccountDeletionStore {
    var failing = false
    var writes = 0

    override suspend fun isStarted(): Boolean = started
    override suspend fun markStarted() {
        if (failing) throw IOException("storage full")
        writes++
        started = true
    }

    override suspend fun clear() {
        if (failing) throw IOException("storage full")
        writes++
        started = false
    }
}

/** Counts the wipes. [onWipe] stands for what the real one erases, such as the stored tokens. */
internal class FakeDeviceWipe(var onWipe: suspend () -> Unit = {}) : DeviceWipe {
    var wipes = 0
    override suspend fun wipe() {
        wipes++
        onWipe()
    }
}

/** A session over fakes, for the tests that do not look at the deletion flag or at the wipe. */
@OptIn(ExperimentalTime::class)
internal fun testSessionRepository(
    auth: SessionAuthenticator,
    scope: CoroutineScope,
    dao: CacheMaintenanceDao = NoCacheMaintenance,
    choice: GuestChoiceStore = FakeGuestChoiceStore(),
    deletion: AccountDeletionStore = FakeAccountDeletionStore(),
    wipe: DeviceWipe = FakeDeviceWipe(),
    clock: Clock = Clock.System,
) = SessionRepository(auth, dao, choice, deletion, wipe, scope, clock)

/**
 * In-memory stand-in for [AuthService]: token storage lives in [stored], and [refresh] runs the
 * real HTTP refresh request against [engine], so that the status classification under test is
 * the production one. [login] and [register] stand for the browser: they return the tokens of
 * the account or throw as a cancelled or failed attempt does. [accountAction] stands for the
 * browser too, and stores nothing, as the production one.
 */
internal class TestAuthenticator(
    var stored: TokenSet? = null,
    var engine: MockEngine = tokenEndpoint(HttpStatusCode.OK),
    var login: suspend () -> TokenSet = { error("unused") },
    var register: suspend () -> TokenSet = { error("unused") },
    var accountAction: suspend (AccountAction) -> AccountActionResult = { error("unused") },
    private val currentTokens: (suspend () -> TokenSet?)? = null,
) : SessionAuthenticator {
    var loginCalls = 0
    var refreshCalls = 0
    var logoutCalls = 0
    var cancelRefresh = false
    val accountActions = mutableListOf<AccountAction>()

    override suspend fun login(): TokenSet {
        loginCalls++
        return login.invoke().also { stored = it }
    }

    override suspend fun register(): TokenSet = register.invoke().also { stored = it }
    override suspend fun currentTokens(): TokenSet? = currentTokens?.invoke() ?: stored
    override suspend fun logout() { logoutCalls++; stored = null }
    override suspend fun accountAction(action: AccountAction): AccountActionResult {
        accountActions += action
        return accountAction.invoke(action)
    }

    override suspend fun store(tokens: TokenSet) { stored = tokens }
    override suspend fun refresh(refreshToken: String, idToken: String): TokenSet {
        refreshCalls++
        if (cancelRefresh) throw CancellationException("cancelled")
        return testHttpClient(engine)
            .requestTokenRefresh("http://keycloak.test/token", "client", refreshToken, idToken)
            .also { stored = it }
    }
}
