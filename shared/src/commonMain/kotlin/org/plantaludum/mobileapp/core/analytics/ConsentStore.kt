package org.plantaludum.mobileapp.core.analytics

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import co.touchlab.kermit.Logger
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import okio.IOException

/** The answer of the person who uses this device to the consent to usage statistics. */
enum class Consent {
    /** The stored answer is not read yet: neither the consent page nor the main area may be shown. */
    Unknown,
    NotAsked,
    Accepted,
    Refused,
}

/**
 * The answer kept on the device, written by [ConsentController] and [ConsentSync] only. It
 * also keeps the answer of a signed-in user that the API has not received yet, with the
 * account it belongs to.
 */
interface ConsentStore {
    /** Never [Consent.Unknown]: the first value is the stored one. */
    val consent: Flow<Consent>

    /** Throws when the storage cannot be written. */
    suspend fun write(accepted: Boolean)

    /** Forgets the answer and the answer to send. Throws when the storage cannot be written. */
    suspend fun clear()

    /**
     * The answer that [subject] gave and that the API has not received, or null. An answer kept
     * for another account is dropped: it must never be sent with the token of this one.
     */
    suspend fun pending(subject: String): Boolean?

    /** Throws when the storage cannot be written. */
    suspend fun setPending(subject: String, accepted: Boolean)

    /** Throws when the storage cannot be written. */
    suspend fun clearPending()
}

/**
 * Keeps the answer in the preferences file, which a device wipe empties and a reinstall loses,
 * as the answer must be.
 */
class DataStoreConsentStore(private val dataStore: DataStore<Preferences>) : ConsentStore {

    // An unreadable file counts as no answer, so that the launch still reaches a decision and
    // nothing is sent on the strength of an answer that cannot be read.
    override val consent: Flow<Consent> = dataStore.data
        .map { it.consent() }
        .catch {
            if (it !is IOException) throw it
            Logger.w(it) { "The usage statistics consent could not be read" }
            emit(Consent.NotAsked)
        }
        .distinctUntilChanged()

    override suspend fun write(accepted: Boolean) {
        dataStore.edit { it[ACCEPTED] = accepted }
    }

    override suspend fun clear() {
        dataStore.edit {
            it.remove(ACCEPTED)
            it.remove(PENDING)
            it.remove(PENDING_SUBJECT)
        }
    }

    override suspend fun pending(subject: String): Boolean? {
        val preferences = try {
            dataStore.data.first()
        } catch (e: IOException) {
            Logger.w(e) { "The usage statistics consent to send could not be read" }
            return null
        }
        val pending = preferences[PENDING] ?: return null
        if (preferences[PENDING_SUBJECT] == subject) return pending
        try {
            clearPending()
        } catch (e: IOException) {
            Logger.w(e) { "The usage statistics consent of another account was not cleared" }
        }
        return null
    }

    override suspend fun setPending(subject: String, accepted: Boolean) {
        dataStore.edit {
            it[PENDING] = accepted
            it[PENDING_SUBJECT] = subject
        }
    }

    override suspend fun clearPending() {
        dataStore.edit {
            it.remove(PENDING)
            it.remove(PENDING_SUBJECT)
        }
    }

    private fun Preferences.consent(): Consent = when (this[ACCEPTED]) {
        true -> Consent.Accepted
        false -> Consent.Refused
        null -> Consent.NotAsked
    }

    private companion object {
        val ACCEPTED = booleanPreferencesKey("usage_statistics_consent")
        val PENDING = booleanPreferencesKey("usage_statistics_consent_pending")
        val PENDING_SUBJECT = stringPreferencesKey("usage_statistics_consent_pending_subject")
    }
}
