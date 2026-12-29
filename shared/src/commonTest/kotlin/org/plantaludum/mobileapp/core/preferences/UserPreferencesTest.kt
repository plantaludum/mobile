package org.plantaludum.mobileapp.core.preferences

import androidx.datastore.core.CorruptionException
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.job
import kotlinx.coroutines.test.runTest
import okio.FileSystem
import okio.IOException
import okio.SYSTEM
import kotlin.random.Random
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class UserPreferencesTest {

    private val path = FileSystem.SYSTEM_TEMPORARY_DIRECTORY / "user-${Random.nextLong()}.preferences_pb"

    @AfterTest
    fun deleteFile() {
        FileSystem.SYSTEM.delete(path, mustExist = false)
    }

    @Test
    fun photosAreShownByDefaultAndTheChoiceSurvivesARestart() = runTest {
        val first = CoroutineScope(Dispatchers.Default + Job())
        val preferences = DataStoreUserPreferences(createPreferencesDataStore(path.toString(), first))
        assertEquals(true, preferences.showSpeciesPhotos.first())
        preferences.setShowSpeciesPhotos(false)
        // The file accepts a new instance only after the first one is closed.
        first.coroutineContext.job.cancelAndJoin()

        val second = CoroutineScope(Dispatchers.Default + Job())
        val reopened = DataStoreUserPreferences(createPreferencesDataStore(path.toString(), second))
        assertEquals(false, reopened.showSpeciesPhotos.first())
        second.coroutineContext.job.cancelAndJoin()
    }

    @Test
    fun noGameSettingsAreStoredAtFirstAndTheLastOnesSurviveARestart() = runTest {
        val first = CoroutineScope(Dispatchers.Default + Job())
        val preferences = DataStoreUserPreferences(createPreferencesDataStore(path.toString(), first))
        assertEquals(null, preferences.lastGameSettings.first())
        preferences.setLastGameSettings("level:EXPERT")
        preferences.setLastGameSettings("custom:7:2:COMMON:true")
        first.coroutineContext.job.cancelAndJoin()

        val second = CoroutineScope(Dispatchers.Default + Job())
        val reopened = DataStoreUserPreferences(createPreferencesDataStore(path.toString(), second))
        assertEquals("custom:7:2:COMMON:true", reopened.lastGameSettings.first())
        second.coroutineContext.job.cancelAndJoin()
    }

    @Test
    fun theAppearanceIsTheOneOfThePhoneAtFirstAndEachChoiceSurvivesARestart() = runTest {
        onStore { assertEquals(Appearance.System, DataStoreUserPreferences(it).appearance.first()) }
        listOf(Appearance.Dark, Appearance.Light, Appearance.System).forEach { choice ->
            onStore { DataStoreUserPreferences(it).setAppearance(choice) }
            onStore { assertEquals(choice, DataStoreUserPreferences(it).appearance.first()) }
        }
    }

    @Test
    fun anUnknownAppearanceReadsAsTheOneOfThePhone() = runTest {
        onStore { store ->
            store.edit { it[stringPreferencesKey("appearance")] = "sepia" }
            assertEquals(Appearance.System, DataStoreUserPreferences(store).appearance.first())
        }
    }

    @Test
    fun anUnreadableFileReadsAsTheAppearanceOfThePhone() = runTest {
        FileSystem.SYSTEM.write(path) { writeUtf8("not a preferences file") }
        onStore { store ->
            // The type is not the same on Android and on iOS, see DataStoreUserPreferences.
            assertFailsWith<CorruptionException> { store.data.first() }
            val preferences = DataStoreUserPreferences(store)
            assertEquals(Appearance.System, preferences.appearance.first())

            preferences.setAppearance(Appearance.Dark)

            assertEquals(Appearance.System, preferences.appearance.first())
        }
    }

    @Test
    fun anAppearanceThatCannotBeWrittenLeavesTheStoredOne() = runTest {
        onStore { store ->
            DataStoreUserPreferences(store).setAppearance(Appearance.Light)
            val full = object : DataStore<Preferences> {
                override val data = store.data
                override suspend fun updateData(transform: suspend (t: Preferences) -> Preferences) = throw IOException("storage full")
            }
            val preferences = DataStoreUserPreferences(full)

            preferences.setAppearance(Appearance.Dark)

            assertEquals(Appearance.Light, preferences.appearance.first())
        }
    }

    @Test
    fun bothNamesAreShownAtFirstAndEachChoiceOfTheSpeciesNamesSurvivesARestart() = runTest {
        onStore { assertEquals(PlantNameDisplay.BOTH, DataStoreUserPreferences(it).plantNameDisplay.first()) }
        listOf(PlantNameDisplay.SCIENTIFIC, PlantNameDisplay.COMMON, PlantNameDisplay.BOTH).forEach { choice ->
            onStore { DataStoreUserPreferences(it).setPlantNameDisplay(choice) }
            onStore { assertEquals(choice, DataStoreUserPreferences(it).plantNameDisplay.first()) }
        }
    }

    @Test
    fun theChoiceOfTheSpeciesNamesIsStoredAsTheNameOfTheValue() = runTest {
        onStore { store ->
            DataStoreUserPreferences(store).setPlantNameDisplay(PlantNameDisplay.SCIENTIFIC)
            assertEquals("SCIENTIFIC", store.data.first()[stringPreferencesKey("plant_name_display")])
        }
    }

    @Test
    fun anUnknownChoiceOfTheSpeciesNamesReadsAsBoth() = runTest {
        onStore { store ->
            store.edit { it[stringPreferencesKey("plant_name_display")] = "LATIN" }
            assertEquals(PlantNameDisplay.BOTH, DataStoreUserPreferences(store).plantNameDisplay.first())
        }
    }

    @Test
    fun aChoiceOfTheSpeciesNamesThatCannotBeWrittenLeavesTheStoredOne() = runTest {
        onStore { store ->
            DataStoreUserPreferences(store).setPlantNameDisplay(PlantNameDisplay.COMMON)
            val full = object : DataStore<Preferences> {
                override val data = store.data
                override suspend fun updateData(transform: suspend (t: Preferences) -> Preferences) = throw IOException("storage full")
            }
            val preferences = DataStoreUserPreferences(full)

            preferences.setPlantNameDisplay(PlantNameDisplay.SCIENTIFIC)

            assertEquals(PlantNameDisplay.COMMON, preferences.plantNameDisplay.first())
        }
    }

    /** Opens the file, then closes it, because it accepts a new instance only after that. */
    private suspend fun onStore(use: suspend (DataStore<Preferences>) -> Unit) {
        val scope = CoroutineScope(Dispatchers.Default + Job())
        try {
            use(createPreferencesDataStore(path.toString(), scope))
        } finally {
            scope.coroutineContext.job.cancelAndJoin()
        }
    }
}
