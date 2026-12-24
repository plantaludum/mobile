package org.plantaludum.mobileapp.core.analytics

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import okio.IOException
import org.plantaludum.mobileapp.core.domain.DataError
import org.plantaludum.mobileapp.core.domain.Result

/** In-memory answer. [failing] makes every write throw, as a full or broken storage does. */
class FakeConsentStore(initial: Consent = Consent.NotAsked) : ConsentStore {
    val stored = MutableStateFlow(initial)
    override val consent: Flow<Consent> = stored

    /** The answer to send and its account. */
    var pendingAnswer: Pair<String, Boolean>? = null
    var failing = false

    private fun write() {
        if (failing) throw IOException("storage full")
    }

    override suspend fun write(accepted: Boolean) {
        write()
        stored.value = if (accepted) Consent.Accepted else Consent.Refused
    }

    override suspend fun clear() {
        write()
        stored.value = Consent.NotAsked
        pendingAnswer = null
    }

    override suspend fun pending(subject: String): Boolean? {
        val (owner, accepted) = pendingAnswer ?: return null
        if (owner == subject) return accepted
        pendingAnswer = null
        return null
    }

    override suspend fun setPending(subject: String, accepted: Boolean) {
        write()
        pendingAnswer = subject to accepted
    }

    override suspend fun clearPending() {
        write()
        pendingAnswer = null
    }
}

/** The API of one account. [failing] stands for a missing network or a server error. */
class FakeConsentRepository(var account: AccountConsent = AccountConsent.NotAnswered) : ConsentRepository {
    var failing = false
    var reads = 0

    /** Every answer that reached the API, in order. */
    val recorded = mutableListOf<Boolean>()
    var recordAttempts = 0

    /** When set, [read] waits for it, as a slow network does. */
    var readGate: CompletableDeferred<Unit>? = null

    override suspend fun read(): Result<AccountConsent, DataError.Remote> {
        reads++
        readGate?.await()
        return if (failing) Result.Error(DataError.Remote.NO_INTERNET) else Result.Success(account)
    }

    override suspend fun record(accepted: Boolean): Result<AccountConsent, DataError.Remote> {
        recordAttempts++
        if (failing) return Result.Error(DataError.Remote.NO_INTERNET)
        recorded += accepted
        account = if (accepted) AccountConsent.Accepted else AccountConsent.Refused
        return Result.Success(account)
    }
}
