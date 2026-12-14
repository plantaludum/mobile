package org.plantaludum.mobileapp.core.preferences

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import co.touchlab.kermit.Logger
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import okio.IOException
import okio.Path.Companion.toPath

/** File of the preferences store. The name must end in `.preferences_pb`. */
expect fun dataStorePath(): String

/** DataStore allows one active instance per file, so the app creates this once. */
fun createPreferencesDataStore(
    path: String,
    scope: CoroutineScope = CoroutineScope(Dispatchers.IO + SupervisorJob()),
): DataStore<Preferences> = PreferenceDataStoreFactory.createWithPath(scope = scope) { path.toPath() }

class DataStoreUserPreferences(private val dataStore: DataStore<Preferences>) : UserPreferences {

    override val showSpeciesPhotos: Flow<Boolean> = dataStore.data
        // An unreadable file must not break the screen, so the default applies.
        .catch { if (it is IOException) emit(emptyPreferences()) else throw it }
        .map { it[SHOW_SPECIES_PHOTOS] ?: true }
        .distinctUntilChanged()

    override suspend fun setShowSpeciesPhotos(show: Boolean) {
        try {
            dataStore.edit { it[SHOW_SPECIES_PHOTOS] = show }
        } catch (e: IOException) {
            Logger.w(e) { "The photo preference was not saved" }
        }
    }

    private companion object {
        val SHOW_SPECIES_PHOTOS = booleanPreferencesKey("show_species_photos")
    }
}
