package org.plantaludum.mobileapp.core.auth.service

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import co.touchlab.kermit.Logger
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import okio.IOException

/**
 * Whether the user chose to use the app without an account. It is session state, written by
 * [SessionRepository] only, and not a preference of the device: it does not survive a sign-in.
 */
interface GuestChoiceStore {
    val remembered: Flow<Boolean>

    /** Throws when the storage cannot be written. */
    suspend fun remember()

    /** Throws when the storage cannot be written. */
    suspend fun forget()
}

/**
 * Keeps the choice in the preferences file and not in the secure storage: the value is not a
 * secret, and the iOS Keychain survives a reinstall, after which the choice must be lost.
 */
class DataStoreGuestChoiceStore(private val dataStore: DataStore<Preferences>) : GuestChoiceStore {

    // An unreadable file counts as no choice, so that the launch still reaches a decision.
    override val remembered: Flow<Boolean> = dataStore.data
        .map { it[REMEMBERED] ?: false }
        .catch {
            if (it !is IOException) throw it
            Logger.w(it) { "The guest choice could not be read" }
            emit(false)
        }
        .distinctUntilChanged()

    override suspend fun remember() {
        dataStore.edit { it[REMEMBERED] = true }
    }

    override suspend fun forget() {
        dataStore.edit { it.remove(REMEMBERED) }
    }

    private companion object {
        val REMEMBERED = booleanPreferencesKey("guest_choice_remembered")
    }
}
