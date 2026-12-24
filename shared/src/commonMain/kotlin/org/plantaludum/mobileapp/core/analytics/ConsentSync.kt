package org.plantaludum.mobileapp.core.analytics

import co.touchlab.kermit.Logger
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import org.plantaludum.mobileapp.core.domain.Result

/**
 * Keeps the answer of the device and the answer of the account in step. The account wins, except
 * over an answer that its user gave on this device and that the API has not received yet. A
 * failure is logged and never shown: the device then keeps its own answer.
 */
class ConsentSync(
    private val store: ConsentStore,
    private val repository: ConsentRepository,
) {
    /**
     * Returns once the answer that applies to the session of [subject] is on the device, or is
     * known to be missing.
     */
    suspend fun onSessionOpened(subject: String) {
        val pending = store.pending(subject)
        if (pending != null) {
            // The answer to send is the last one of this user. Without it the read below would
            // bring back the answer it replaces.
            writeOnDevice(pending)
            send(subject, pending)
            return
        }
        when (val account = repository.read()) {
            is Result.Error -> Logger.w { "The usage statistics consent of the account could not be read: ${account.error}" }
            is Result.Success -> when (account.data) {
                AccountConsent.Accepted -> writeOnDevice(true)
                AccountConsent.Refused -> writeOnDevice(false)
                AccountConsent.NotAnswered -> when (store.consent.first()) {
                    Consent.Accepted -> send(subject, true)
                    Consent.Refused -> send(subject, false)
                    Consent.NotAsked, Consent.Unknown -> Unit
                }
            }
        }
    }

    /** Sends an answer of [subject], and keeps it for the next launch when the API is not reached. */
    suspend fun send(subject: String, accepted: Boolean) {
        when (val sent = repository.record(accepted)) {
            is Result.Success -> guarded("cleared after it was sent") { store.clearPending() }
            is Result.Error -> {
                Logger.w { "The usage statistics consent was not sent, it is kept for later: ${sent.error}" }
                guarded("kept for later") { store.setPending(subject, accepted) }
            }
        }
    }

    /** One more attempt for an answer of [subject] that is still to send, before its session ends. */
    suspend fun sendPending(subject: String) {
        val pending = store.pending(subject) ?: return
        send(subject, pending)
    }

    private suspend fun writeOnDevice(accepted: Boolean) {
        val wanted = if (accepted) Consent.Accepted else Consent.Refused
        if (store.consent.first() == wanted) return
        guarded("written on the device") { store.write(accepted) }
    }

    private suspend fun guarded(what: String, write: suspend () -> Unit) {
        try {
            write()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            Logger.w(e) { "The usage statistics consent was not $what" }
        }
    }
}
