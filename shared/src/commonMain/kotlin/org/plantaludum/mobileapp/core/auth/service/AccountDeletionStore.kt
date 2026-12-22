package org.plantaludum.mobileapp.core.auth.service

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import co.touchlab.kermit.Logger
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import okio.IOException

/**
 * Whether the user opened the account deletion page and the app does not know yet how it ended.
 * The authentication server never returns to the app after a confirmed deletion, so a refused
 * session is the only proof: while this is set, a refused session means the account is gone.
 * It is session state, written by [SessionRepository] only.
 */
interface AccountDeletionStore {
    suspend fun isStarted(): Boolean

    /** Throws when the storage cannot be written. */
    suspend fun markStarted()

    /** Throws when the storage cannot be written. */
    suspend fun clear()
}

/**
 * Kept in the preferences file, next to the guest choice, and not in the secure storage: the
 * iOS Keychain survives a reinstall, after which a deletion started by the previous installation
 * must not erase the new one.
 */
class DataStoreAccountDeletionStore(private val dataStore: DataStore<Preferences>) : AccountDeletionStore {

    // An unreadable file counts as no deletion started: erasing the device on a doubt would
    // destroy the data of an account that still exists.
    override suspend fun isStarted(): Boolean = dataStore.data
        .map { it[STARTED] ?: false }
        .catch {
            if (it !is IOException) throw it
            Logger.w(it) { "The account deletion flag could not be read" }
            emit(false)
        }
        .first()

    override suspend fun markStarted() {
        dataStore.edit { it[STARTED] = true }
    }

    override suspend fun clear() {
        dataStore.edit { it.remove(STARTED) }
    }

    private companion object {
        val STARTED = booleanPreferencesKey("account_deletion_started")
    }
}
