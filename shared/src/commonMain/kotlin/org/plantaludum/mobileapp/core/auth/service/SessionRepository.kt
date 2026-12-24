package org.plantaludum.mobileapp.core.auth.service

import org.plantaludum.mobileapp.core.analytics.AnalyticsEvent
import org.plantaludum.mobileapp.core.analytics.AuthOrigin
import org.plantaludum.mobileapp.core.analytics.NoOpAnalytics
import org.plantaludum.mobileapp.core.analytics.SessionEvents
import org.plantaludum.mobileapp.core.auth.model.AccountAction
import org.plantaludum.mobileapp.core.auth.model.AccountActionOutcome
import org.plantaludum.mobileapp.core.auth.model.AccountActionResult
import org.plantaludum.mobileapp.core.auth.model.AccountActionStatus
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
 * next connection check or online API call refreshes the token.
 *
 * A refused session keeps the cache, unless the user opened the account deletion page and
 * nothing proved since that the account still exists ([accountDeletion]): the account is then
 * gone and [deviceWipe] erases the device. This class is the only one that ends a session,
 * erases data or writes that flag.
 *
 * It reports to [sessionEvents] who entered and who signed out, because it is where a sign-in
 * is known to have succeeded: a cancelled or failed authentication and a restored session
 * report nothing. [beforeSignOut] runs while the session of a sign-out is still open.
 */
@OptIn(ExperimentalTime::class)
class SessionRepository(
    private val authService: SessionAuthenticator,
    private val cacheMaintenanceDao: CacheMaintenanceDao,
    private val guestChoice: GuestChoiceStore,
    private val accountDeletion: AccountDeletionStore,
    private val deviceWipe: DeviceWipe,
    scope: CoroutineScope,
    private val clock: Clock = Clock.System,
    private val sessionEvents: SessionEvents = SessionEvents(NoOpAnalytics),
    private val beforeSignOut: suspend () -> Unit = {},
) : ProfileSource, AccessTokenSource, SessionRenewal {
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

    /** [origin] is the screen where the user started the authentication. */
    suspend fun login(origin: AuthOrigin): Result<Unit> =
        authenticate(AnalyticsEvent.LoggedIn(origin)) { authService.login() }

    suspend fun register(origin: AuthOrigin): Result<Unit> =
        authenticate(AnalyticsEvent.SignedUp(origin)) { authService.register() }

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
        sessionEvents.entered(AnalyticsEvent.GuestEntered, subject = null)
    }

    suspend fun logout() {
        try {
            beforeSignOut()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            Logger.w(e) { "The step before the sign-out failed" }
        }
        // Before the state changes: the event must still belong to the account.
        sessionEvents.signedOut()
        authService.logout()
        cacheMaintenanceDao.clearCache()
        // The flag belongs to the session that ends: the next account of this device must not
        // inherit a deletion it never started.
        clearDeletionStarted()
        _state.value = SessionState.Unauthenticated
    }

    /**
     * Opens the page of [action] in the browser and applies what came back.
     *
     * The server returns a code after a success and after a cancellation alike. The tokens
     * exchanged for it replace the stored ones, which is how a new username reaches the profile,
     * but only when they belong to the account already signed in: the user can sign in with
     * other credentials in the browser, and that must not switch the account of the app.
     *
     * The server returns nothing after a confirmed deletion, and the user closes the browser.
     * A deletion that comes back without a code is therefore followed by a refresh: a refusal
     * means that the account is gone.
     */
    suspend fun accountAction(action: AccountAction): AccountActionOutcome {
        if (authService.currentTokens() == null) return AccountActionOutcome.SignedIn
        val isDeletion = action == AccountAction.DeleteAccount
        // Written before the browser opens: the process can be killed while the page is shown,
        // and the next launch must still know that a refused session may be a deletion.
        if (isDeletion) markDeletionStarted()
        val result = try {
            authService.accountAction(action)
        } catch (e: CancellationException) {
            throw e
        } catch (e: AuthException.Cancelled) {
            Logger.i { "Account action closed without an answer of the server" }
            null
        } catch (e: Throwable) {
            Logger.w(e) { "Account action failed" }
            null
        }
        return refreshMutex.withLock {
            when {
                result != null -> accept(result, isDeletion)
                isDeletion -> checkDeletion()
                else -> AccountActionOutcome.SignedIn
            }
        }
    }

    private suspend fun accept(result: AccountActionResult, isDeletion: Boolean): AccountActionOutcome {
        // The server answered for an account that exists, so no deletion is pending.
        clearDeletionStarted()
        val stored = authService.currentTokens()
        val subject = stored?.subject()
        if (subject != null && subject == result.tokens.subject()) {
            authService.store(result.tokens)
            _state.value = SessionState.Authenticated(result.tokens)
        } else {
            Logger.w { "Account action returned the session of another account, which is dropped" }
        }
        return if (isDeletion && result.status == AccountActionStatus.Error) {
            AccountActionOutcome.DeletionUnavailable
        } else {
            AccountActionOutcome.SignedIn
        }
    }

    private suspend fun checkDeletion(): AccountActionOutcome {
        val tokens = authService.currentTokens() ?: return AccountActionOutcome.AccountDeleted
        return when (refresh(tokens, afterDeletionPage = true)) {
            RefreshOutcome.Rejected -> AccountActionOutcome.AccountDeleted
            is RefreshOutcome.Refreshed, RefreshOutcome.Unreachable -> AccountActionOutcome.SignedIn
        }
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

    override suspend fun renewForConnectionCheck(): RenewalOutcome = refreshMutex.withLock {
        val tokens = authService.currentTokens() ?: return RenewalOutcome.NotNeeded
        if (tokens.isFresh()) return RenewalOutcome.NotNeeded
        when (refresh(tokens, ignoreBrake = true)) {
            is RefreshOutcome.Refreshed -> RenewalOutcome.Renewed
            RefreshOutcome.Rejected -> RenewalOutcome.Refused
            RefreshOutcome.Unreachable -> RenewalOutcome.Unreachable
        }
    }

    private suspend fun authenticate(entry: AnalyticsEvent, block: suspend () -> TokenSet): Result<Unit> =
        try {
            val tokens = block()
            // Awaited before the state changes: a collector of the state could be killed between
            // the sign-in and its write, and the choice would then let a later sign-out or
            // refused session enter as a guest instead of showing the Welcome screen.
            forgetGuestChoice()
            clearDeletionStarted()
            _state.value = SessionState.Authenticated(tokens)
            sessionEvents.entered(entry, tokens.subject())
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

    /**
     * [ignoreBrake] is set by a caller that needs the answer now. [afterDeletionPage] is set for
     * the refresh that follows the account deletion page: it ignores the brake too, and a refusal
     * then erases the device even when the flag could not be written.
     */
    private suspend fun refresh(
        tokens: TokenSet,
        ignoreBrake: Boolean = false,
        afterDeletionPage: Boolean = false,
    ): RefreshOutcome {
        val now = clock.now()
        if (!ignoreBrake && !afterDeletionPage) noRefreshBefore?.let { if (now < it) return RefreshOutcome.Unreachable }
        return try {
            val refreshed = authService.refresh(tokens.refreshToken, tokens.idToken)
            noRefreshBefore = null
            clearDeletionStarted()
            _state.value = SessionState.Authenticated(refreshed)
            RefreshOutcome.Refreshed(refreshed)
        } catch (e: CancellationException) {
            throw e
        } catch (e: AuthException.Rejected) {
            if (afterDeletionPage || accountDeletion.isStarted()) {
                Logger.i { "Session refused after an account deletion, erasing the device" }
                // No server logout: the account and its sessions no longer exist.
                deviceWipe.wipe()
            } else {
                Logger.e(e) { "Refresh token rejected, logging out" }
                authService.logout()
            }
            _state.value = SessionState.Unauthenticated
            RefreshOutcome.Rejected
        } catch (e: Throwable) {
            // The tokens stay stored and the state is not touched: the session survives offline.
            Logger.w(e) { "Token refresh could not reach the server, keeping the session" }
            noRefreshBefore = now + UNREACHABLE_BRAKE
            RefreshOutcome.Unreachable
        }
    }

    private suspend fun markDeletionStarted() {
        try {
            accountDeletion.markStarted()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            Logger.w(e) { "The account deletion flag was not saved" }
        }
    }

    private suspend fun clearDeletionStarted() {
        try {
            // Read first, so that an ordinary refresh does not write the preferences file.
            if (accountDeletion.isStarted()) accountDeletion.clear()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            Logger.w(e) { "The account deletion flag was not cleared" }
        }
    }

    private fun TokenSet.subject(): String? = UserProfile.fromIdToken(idToken)?.subject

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
