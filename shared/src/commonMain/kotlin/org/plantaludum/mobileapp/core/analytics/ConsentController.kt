package org.plantaludum.mobileapp.core.analytics

import co.touchlab.kermit.Logger
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull
import org.plantaludum.mobileapp.core.auth.model.SessionState
import org.plantaludum.mobileapp.core.auth.model.UserProfile
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/** What stands in front of the main area. */
enum class ConsentGateState {
    /** The answer is not known yet: neither the consent page nor the main area may be shown. */
    Waiting,
    Ask,
    Open,
}

/**
 * Owns the consent to usage statistics. It is the only class that writes an answer of the user,
 * enables or disables the [Analytics], and ties them to an account or resets them.
 *
 * The analytics are enabled only for an accepted answer and, for a signed-in user, only once
 * [ConsentSync] knows the answer of the account, so that a refusal given on another device is
 * honoured before the first event. When a session ends, the answer of the device is forgotten:
 * it must not apply to the next person who uses the device.
 */
class ConsentController(
    private val store: ConsentStore,
    private val analytics: Analytics,
    private val sync: ConsentSync,
    private val sessionEvents: SessionEvents,
    session: StateFlow<SessionState>,
    private val guestRemembered: Flow<Boolean>,
    private val scope: CoroutineScope,
    private val accountWait: Duration = ACCOUNT_WAIT,
) {
    /** The answer stored on the device. The "Usage statistics" switch shows it. */
    val consent: StateFlow<Consent> = store.consent.stateIn(scope, SharingStarted.Eagerly, Consent.Unknown)

    private val unsaved = MutableStateFlow<Unsaved?>(null)
    private val account = MutableStateFlow<Account>(Account.Loading)

    /**
     * [ConsentGateState.Waiting] lasts while the answer of the device is read and, for a session
     * on a device without an answer, while the answer of the account is awaited, for at most
     * [accountWait]: the page would otherwise be shown to a user who already answered elsewhere.
     */
    val gate: StateFlow<ConsentGateState> = combine(consent, unsaved, account) { stored, unsaved, account ->
        val consent = effective(stored, unsaved)
        when {
            unsaved == Unsaved.Answered -> ConsentGateState.Open
            consent == Consent.Unknown || account == Account.Loading -> ConsentGateState.Waiting
            consent != Consent.NotAsked -> ConsentGateState.Open
            account is Account.Syncing && !account.waitOver -> ConsentGateState.Waiting
            else -> ConsentGateState.Ask
        }
    }.stateIn(scope, SharingStarted.Eagerly, ConsentGateState.Waiting)

    // Guards the jobs below, which the session collector and the answers of the user both replace.
    private val jobs = Mutex()
    private var syncJob: Job? = null
    private var waitJob: Job? = null
    private var sendJob: Job? = null

    // Written by the single collector of applyToAnalytics only.
    private val applied = MutableStateFlow<Mode>(Mode.Off)

    /**
     * Whether the analytics are enabled. It turns true a moment after the main area opens, so
     * the screen shown at that moment must be reported again once it does.
     */
    val sending: StateFlow<Boolean> = applied.map { it != Mode.Off }.stateIn(scope, SharingStarted.Eagerly, false)

    init {
        scope.launch { followSession(session) }
        scope.launch { applyToAnalytics() }
    }

    suspend fun accept() = answer(accepted = true)

    suspend fun refuse() = answer(accepted = false)

    /**
     * One more attempt to send an answer that the API has not received, while the token of the
     * session is still valid. Bounded, so that a sign-out without network is not held back.
     */
    suspend fun beforeSignOut() {
        val subject = account.value.subject ?: return
        withTimeoutOrNull(SIGN_OUT_WAIT) {
            jobs.withLock { sendJob }?.join()
            sync.sendPending(subject)
        }
    }

    private suspend fun answer(accepted: Boolean) = jobs.withLock {
        // The answer of the user is newer than whatever the read of the account brings back.
        syncJob?.cancelAndJoin()
        waitJob?.cancel()
        unsaved.value = try {
            store.write(accepted)
            null
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            // The user goes on, with the analytics disabled; the next launch asks again.
            Logger.w(e) { "The usage statistics consent was not saved" }
            Unsaved.Answered
        }
        val current = account.value
        if (current is Account.Syncing) {
            awaitStoredAnswer()
            account.value = Account.Decided(current.subject)
        }
        val subject = current.subject ?: return@withLock
        val previous = sendJob
        // Not in the scope of the caller: the consent page leaves the screen at once, and the
        // answer must still reach the API.
        sendJob = scope.launch {
            previous?.cancelAndJoin()
            sync.send(subject, accepted)
        }
    }

    private suspend fun followSession(session: StateFlow<SessionState>) {
        var previous: Who = Who.Loading
        session.map { it.who() }.distinctUntilChanged().collect { who ->
            jobs.withLock {
                syncJob?.cancelAndJoin()
                waitJob?.cancel()
                when (who) {
                    Who.Loading -> account.value = Account.Loading
                    is Who.User -> openSession(who.subject)
                    Who.NoOne -> {
                        // A session refused at launch never shows as open. It leaves no guest
                        // choice, which a guest always has, so this tells the two apart.
                        val ended = previous is Who.User || (previous == Who.Loading && !guestRemembered.first())
                        // A session refused at launch left no entry in this process. One that
                        // waits is the entry of a sign-in made meanwhile, and it must be kept.
                        if (ended) endSession(dropEntry = previous is Who.User)
                        account.value = Account.NoSession
                    }
                }
            }
            previous = who
        }
    }

    private fun openSession(subject: String?) {
        if (subject == null) {
            // Without the identifier of the account, nothing can be read or sent for it.
            account.value = Account.Decided(null)
            return
        }
        account.value = Account.Syncing(subject, waitOver = false)
        waitJob = scope.launch {
            delay(accountWait)
            account.update { if (it == Account.Syncing(subject, waitOver = false)) Account.Syncing(subject, waitOver = true) else it }
        }
        syncJob = scope.launch {
            sync.onSessionOpened(subject)
            awaitStoredAnswer()
            account.update { if (it is Account.Syncing && it.subject == subject) Account.Decided(subject) else it }
        }
    }

    // The decision for a session must not be published before the answer it rests on: the
    // analytics would be enabled for a moment on the answer that the account just replaced.
    private suspend fun awaitStoredAnswer() {
        val stored = store.consent.first()
        consent.first { it == stored }
    }

    private suspend fun endSession(dropEntry: Boolean) {
        if (dropEntry) sessionEvents.drop()
        unsaved.value = try {
            store.clear()
            null
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            Logger.w(e) { "The usage statistics consent was not forgotten at the end of the session" }
            Unsaved.Forgotten
        }
    }

    private suspend fun applyToAnalytics() {
        combine(consent, unsaved, account, sessionEvents.entry) { stored, unsaved, account, entry ->
            Applicable(effective(stored, unsaved), account, entry)
        }.distinctUntilChanged().collect { (consent, account, entry) ->
            val target = when {
                consent != Consent.Accepted -> Mode.Off
                account == Account.NoSession -> Mode.Anonymous
                account is Account.Decided -> account.subject?.let(Mode::Identified) ?: Mode.Anonymous
                // The session or the answer of its account is not known yet: nothing changes.
                else -> null
            }
            if (target != null && target != applied.value) {
                switchTo(target)
                applied.value = target
            }
            if (entry == null) return@collect
            val wanted = entry.subject?.let(Mode::Identified) ?: Mode.Anonymous
            when {
                // After the switch above, so that the entry of an account follows its `identify`.
                applied.value == wanted -> sessionEvents.take()?.let { analytics.capture(it.event) }
                consent == Consent.Refused -> sessionEvents.drop()
            }
        }
    }

    private fun switchTo(target: Mode) {
        val from = applied.value
        when {
            target == Mode.Off -> {
                analytics.setEnabled(false)
                analytics.reset()
            }
            from == Mode.Off -> {
                analytics.setEnabled(true)
                if (target is Mode.Identified) analytics.identify(target.subject)
            }
            else -> {
                // The events sent as a guest stay tied to the account that the guest opens.
                if (from is Mode.Identified) analytics.reset()
                if (target is Mode.Identified) analytics.identify(target.subject)
            }
        }
    }

    private fun effective(stored: Consent, unsaved: Unsaved?): Consent = when (unsaved) {
        null -> stored
        Unsaved.Answered -> Consent.Refused
        Unsaved.Forgotten -> if (stored == Consent.Unknown) Consent.Unknown else Consent.NotAsked
    }

    private fun SessionState.who(): Who = when (this) {
        SessionState.Loading -> Who.Loading
        SessionState.Unauthenticated -> Who.NoOne
        is SessionState.Authenticated -> Who.User(UserProfile.fromIdToken(tokens.idToken)?.subject)
    }

    /** A change that the storage refused, which holds until the next write or the end of the process. */
    private enum class Unsaved {
        /** The user answered: the main area opens, and nothing is sent whatever the answer was. */
        Answered,

        /** The session ended: the stored answer is the one of the person who left. */
        Forgotten,
    }

    private sealed interface Who {
        data object Loading : Who
        data object NoOne : Who
        data class User(val subject: String?) : Who
    }

    private sealed interface Account {
        val subject: String? get() = null

        data object Loading : Account
        data object NoSession : Account
        data class Syncing(override val subject: String, val waitOver: Boolean) : Account
        data class Decided(override val subject: String?) : Account
    }

    private sealed interface Mode {
        data object Off : Mode
        data object Anonymous : Mode
        data class Identified(val subject: String) : Mode
    }

    private data class Applicable(val consent: Consent, val account: Account, val entry: SessionEvents.Entry?)

    private companion object {
        val ACCOUNT_WAIT = 3.seconds
        val SIGN_OUT_WAIT = 3.seconds
    }
}
