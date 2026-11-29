package org.plantaludum.mobileapp.core.auth.service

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

/**
 * Single source of truth for the authentication session.
 *
 * Exposes a [state] flow for the UI, restores the persisted session on creation,
 * and hands out a always-valid access token via [validAccessToken], transparently
 * refreshing it when it has (almost) expired.
 */
@OptIn(ExperimentalTime::class)
class SessionRepository(
    private val authService: AuthService,
    private val cacheMaintenanceDao: CacheMaintenanceDao,
    scope: CoroutineScope,
) : ProfileSource {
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

    init {
        scope.launch { _state.value = resolve(authService.currentTokens()) }
    }

    suspend fun login(): Result<Unit> = authenticate { authService.login() }
    suspend fun register(): Result<Unit> = authenticate { authService.register() }

    suspend fun logout() {
        authService.logout()
        cacheMaintenanceDao.clearCache()
        _state.value = SessionState.Unauthenticated
    }

    /**
     * Returns a non-expired access token, refreshing it if necessary, or null when
     * the user is not authenticated or the refresh failed (in which case the
     * session transitions to [SessionState.Unauthenticated]).
     */
    suspend fun validAccessToken(): String? = refreshMutex.withLock {
        val tokens = authService.currentTokens()
        if (tokens == null) {
            _state.value = SessionState.Unauthenticated
            return null
        }
        if (tokens.isFresh()) return tokens.accessToken
        (refresh(tokens) as? SessionState.Authenticated)?.tokens?.accessToken
    }

    private suspend fun authenticate(block: suspend () -> TokenSet): Result<Unit> =
        try {
            _state.value = SessionState.Authenticated(block())
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            Result.failure(e)
        }

    /** Maps persisted tokens to a session state, refreshing if already expired. */
    private suspend fun resolve(tokens: TokenSet?): SessionState = when {
        tokens == null -> SessionState.Unauthenticated
        tokens.isFresh() -> SessionState.Authenticated(tokens)
        else -> refresh(tokens)
    }

    private suspend fun refresh(tokens: TokenSet): SessionState {
        val next = try {
            SessionState.Authenticated(authService.refresh(tokens.refreshToken, tokens.idToken))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            Logger.e(e) { "Token refresh failed, logging out" }
            authService.logout()
            SessionState.Unauthenticated
        }
        _state.value = next
        return next
    }

    private fun TokenSet.isFresh(): Boolean = expiresAt > Clock.System.now() + LEEWAY

    private companion object {
        val LEEWAY = 30.seconds
    }
}