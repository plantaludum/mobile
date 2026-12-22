package org.plantaludum.mobileapp.core.auth.service

import org.plantaludum.mobileapp.core.auth.model.AuthException
import org.plantaludum.mobileapp.core.auth.model.SessionState
import org.plantaludum.mobileapp.core.auth.model.TokenSet
import org.plantaludum.mobileapp.core.auth.model.UserProfile
import org.plantaludum.mobileapp.core.database.maintenance.CacheMaintenanceDao

import co.touchlab.kermit.Logger
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.coroutines.cancellation.CancellationException
import kotlin.time.Clock
import kotlin.time.Duration.Companion.seconds
import kotlin.time.ExperimentalTime
import kotlin.time.Instant

/**
 * Single source of truth for the authentication session.
 *
 * Exposes a [state] flow for the UI, restores the persisted session on creation,
 * and hands out a valid access token via [validAccessToken], transparently
 * refreshing it when it has (almost) expired.
 *
 * Only an explicit refusal of the refresh token ([AuthException.Rejected]) ends the session.
 * When the token endpoint cannot be reached (offline, timeout, 5xx, 429), the session and its
 * stored tokens are kept, so that a user who relaunches the app offline stays signed in; the
 * next online API call refreshes the token.
 */
@OptIn(ExperimentalTime::class)
class SessionRepository(
    private val authService: SessionAuthenticator,
    private val cacheMaintenanceDao: CacheMaintenanceDao,
    private val guestChoice: GuestChoiceStore,
    scope: CoroutineScope,
    private val clock: Clock = Clock.System,
) : ProfileSource, AccessTokenSource {
    private val _state = MutableStateFlow<SessionState>(SessionState.Loading)
    val state: StateFlow<SessionState> = _state.asStateFlow()

    /** Profile of the signed-in user, null while loading or unauthenticated. */
    override val profile: StateFlow<UserProfile?> = state
        .map { session ->
            (session as? SessionState.Authenticated)?.let { UserProfile.fromIdToken(it.tokens.idToken) }
        }
        .stateIn(scope, SharingStarted.Eagerly, null)

    // Serializes refreshes so concurrent callers don't trigger several at once.
    private val refreshMutex = Mutex()

    // Without this brake, every API call made offline would wait for the token request to time out.
    private var noRefreshBefore: Instant? = null

    init {
        scope.launch {
            val restored = refreshMutex.withLock { resolve(authService.currentTokens()) }
            _state.value = restored
        }
    }

    suspend fun login(): Result<Unit> = authenticate { authService.login() }
    suspend fun register(): Result<Unit> = authenticate { authService.register() }

    /**
     * Remembers that the user uses the app without an account. A storage failure does not keep
     * the guest out: the Welcome screen only comes back at the next launch.
     */
    suspend fun continueAsGuest() {
        try {
            guestChoice.remember()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            Logger.w(e) { "The guest choice was not saved" }
        }
    }

    suspend fun logout() {
        authService.logout()
        cacheMaintenanceDao.clearCache()
        _state.value = SessionState.Unauthenticated
    }

    /**
     * Returns a non-expired access token, refreshing it if necessary, or null when the user is
     * not authenticated or no fresh token can be obtained. An expired token is never returned:
     * while the server is unreachable, requests go out without a token and the session stays
     * [SessionState.Authenticated]. A rejected refresh token signs the user out.
     */
    override suspend fun validAccessToken(): String? = refreshMutex.withLock {
        val tokens = authService.currentTokens()
        if (tokens == null) {
            _state.value = SessionState.Unauthenticated
            return null
        }
        if (tokens.isFresh()) return tokens.accessToken
        when (val outcome = refresh(tokens)) {
            is RefreshOutcome.Refreshed -> outcome.tokens.accessToken
            RefreshOutcome.Rejected, RefreshOutcome.Unreachable -> null
        }
    }

    private suspend fun authenticate(block: suspend () -> TokenSet): Result<Unit> =
        try {
            val tokens = block()
            // Awaited before the state changes: a collector of the state could be killed between
            // the sign-in and its write, and the choice would then let a later sign-out or
            // refused session enter as a guest instead of showing the Welcome screen.
            forgetGuestChoice()
            _state.value = SessionState.Authenticated(tokens)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            Result.failure(e)
        }

    private suspend fun forgetGuestChoice() {
        try {
            guestChoice.forget()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            Logger.w(e) { "The guest choice was not cleared at sign-in" }
        }
    }

    /**
     * Maps persisted tokens to a session state, refreshing if already expired. An unreachable
     * server keeps the expired tokens: the profile is read from the ID token, which is enough
     * to show the signed-in state offline.
     */
    private suspend fun resolve(tokens: TokenSet?): SessionState = when {
        tokens == null -> SessionState.Unauthenticated
        tokens.isFresh() -> SessionState.Authenticated(tokens)
        else -> when (val outcome = refresh(tokens)) {
            is RefreshOutcome.Refreshed -> SessionState.Authenticated(outcome.tokens)
            RefreshOutcome.Rejected -> SessionState.Unauthenticated
            RefreshOutcome.Unreachable -> SessionState.Authenticated(tokens)
        }
    }

    private suspend fun refresh(tokens: TokenSet): RefreshOutcome {
        val now = clock.now()
        noRefreshBefore?.let { if (now < it) return RefreshOutcome.Unreachable }
        return try {
            val refreshed = authService.refresh(tokens.refreshToken, tokens.idToken)
            noRefreshBefore = null
            _state.value = SessionState.Authenticated(refreshed)
            RefreshOutcome.Refreshed(refreshed)
        } catch (e: CancellationException) {
            throw e
        } catch (e: AuthException.Rejected) {
            Logger.e(e) { "Refresh token rejected, logging out" }
            authService.logout()
            _state.value = SessionState.Unauthenticated
            RefreshOutcome.Rejected
        } catch (e: Throwable) {
            // The tokens stay stored and the state is not touched: the session survives offline.
            Logger.w(e) { "Token refresh could not reach the server, keeping the session" }
            noRefreshBefore = now + UNREACHABLE_BRAKE
            RefreshOutcome.Unreachable
        }
    }

    private fun TokenSet.isFresh(): Boolean = expiresAt > clock.now() + LEEWAY

    private sealed interface RefreshOutcome {
        data class Refreshed(val tokens: TokenSet) : RefreshOutcome
        data object Rejected : RefreshOutcome
        data object Unreachable : RefreshOutcome
    }

    private companion object {
        val LEEWAY = 30.seconds
        val UNREACHABLE_BRAKE = 30.seconds
    }
}
