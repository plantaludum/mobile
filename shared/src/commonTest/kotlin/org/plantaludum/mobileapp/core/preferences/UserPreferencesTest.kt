package org.plantaludum.mobileapp.core.preferences

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.job
import kotlinx.coroutines.test.runTest
import okio.FileSystem
import okio.SYSTEM
import kotlin.random.Random
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals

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
}
