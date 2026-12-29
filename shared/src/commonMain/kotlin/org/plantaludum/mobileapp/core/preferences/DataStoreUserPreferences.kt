package org.plantaludum.mobileapp.core.preferences

import androidx.datastore.core.DataStore
import androidx.datastore.core.IOException as DataStoreIOException
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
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

    // An unreadable file must not break the screen, so the default applies.
    private val preferences: Flow<Preferences> = dataStore.data
        .catch { if (it.isStorageFailure()) emit(emptyPreferences()) else throw it }

    override val showSpeciesPhotos: Flow<Boolean> = preferences
        .map { it[SHOW_SPECIES_PHOTOS] ?: true }
        .distinctUntilChanged()

    override val lastGameSettings: Flow<String?> = preferences
        .map { it[LAST_GAME_SETTINGS] }
        .distinctUntilChanged()

    override val appearance: Flow<Appearance> = preferences
        .map { it[APPEARANCE].toAppearance() }
        .distinctUntilChanged()

    override val plantNameDisplay: Flow<PlantNameDisplay> = preferences
        .map { it[PLANT_NAME_DISPLAY].toPlantNameDisplay() }
        .distinctUntilChanged()

    override suspend fun setShowSpeciesPhotos(show: Boolean) {
        save("The photo preference was not saved") { it[SHOW_SPECIES_PHOTOS] = show }
    }

    override suspend fun setLastGameSettings(settings: String) {
        save("The game settings were not saved") { it[LAST_GAME_SETTINGS] = settings }
    }

    override suspend fun setAppearance(appearance: Appearance) {
        save("The appearance was not saved") { it[APPEARANCE] = appearance.toText() }
    }

    override suspend fun setPlantNameDisplay(display: PlantNameDisplay) {
        save("The choice of the species names was not saved") { it[PLANT_NAME_DISPLAY] = display.toText() }
    }

    private suspend fun save(failure: String, change: (MutablePreferences) -> Unit) {
        try {
            dataStore.edit { change(it) }
        } catch (e: Exception) {
            if (!e.isStorageFailure()) throw e
            Logger.w(e) { failure }
        }
    }

    // DataStore has its own exception type for a corrupted file. It is the type of Okio on
    // Android, but a different one on iOS.
    private fun Throwable.isStorageFailure() = this is IOException || this is DataStoreIOException

    // The stored texts are written out, so that renaming a value of the enum cannot change what
    // a stored file means.
    private fun Appearance.toText(): String = when (this) {
        Appearance.System -> "system"
        Appearance.Light -> "light"
        Appearance.Dark -> "dark"
    }

    // A text written by a later version is unknown here, and must not give a wrong theme.
    private fun String?.toAppearance(): Appearance =
        Appearance.entries.firstOrNull { it.toText() == this } ?: Appearance.System

    private fun PlantNameDisplay.toText(): String = when (this) {
        PlantNameDisplay.BOTH -> "BOTH"
        PlantNameDisplay.COMMON -> "COMMON"
        PlantNameDisplay.SCIENTIFIC -> "SCIENTIFIC"
    }

    // A text written by a later version is unknown here, and must not hide a name.
    private fun String?.toPlantNameDisplay(): PlantNameDisplay =
        PlantNameDisplay.entries.firstOrNull { it.toText() == this } ?: PlantNameDisplay.BOTH

    private companion object {
        val SHOW_SPECIES_PHOTOS = booleanPreferencesKey("show_species_photos")
        val LAST_GAME_SETTINGS = stringPreferencesKey("last_game_settings")
        val APPEARANCE = stringPreferencesKey("appearance")
        val PLANT_NAME_DISPLAY = stringPreferencesKey("plant_name_display")
    }
}
