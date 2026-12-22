package org.plantaludum.mobileapp.features.onboarding

import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.job
import kotlinx.coroutines.test.runTest
import okio.FileSystem
import okio.SYSTEM
import org.plantaludum.mobileapp.core.preferences.DataStoreUserPreferences
import org.plantaludum.mobileapp.core.preferences.createPreferencesDataStore
import org.plantaludum.mobileapp.features.onboarding.data.cache.CachedWelcomePhotos
import org.plantaludum.mobileapp.features.onboarding.data.cache.DataStoreWelcomePhotoCache
import kotlin.random.Random
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class WelcomePhotoCacheTest {

    private val path = FileSystem.SYSTEM_TEMPORARY_DIRECTORY / "welcome-${Random.nextLong()}.preferences_pb"

    @AfterTest
    fun deleteFile() {
        FileSystem.SYSTEM.delete(path, mustExist = false)
    }

    @Test
    fun theDrawSurvivesARestartBesideTheUserPreferences() = runTest {
        val photos = List(8) { welcomePhoto(it) }
        val first = CoroutineScope(Dispatchers.Default + Job())
        val store = createPreferencesDataStore(path.toString(), first)
        assertNull(DataStoreWelcomePhotoCache(store).read())
        DataStoreWelcomePhotoCache(store).write(photos, 42L)
        DataStoreUserPreferences(store).setShowSpeciesPhotos(false)
        first.coroutineContext.job.cancelAndJoin()

        val second = CoroutineScope(Dispatchers.Default + Job())
        val reopened = createPreferencesDataStore(path.toString(), second)
        assertEquals(CachedWelcomePhotos(photos, 42L), DataStoreWelcomePhotoCache(reopened).read())
        assertEquals(false, DataStoreUserPreferences(reopened).showSpeciesPhotos.first())
        second.coroutineContext.job.cancelAndJoin()
    }

    @Test
    fun anUnreadableValueCountsAsNoDraw() = runTest {
        val scope = CoroutineScope(Dispatchers.Default + Job())
        val store = createPreferencesDataStore(path.toString(), scope)
        store.edit {
            it[stringPreferencesKey("welcome_photos")] = "{not json"
            it[longPreferencesKey("welcome_photos_fetched_at")] = 42L
        }

        assertNull(DataStoreWelcomePhotoCache(store).read())
        scope.coroutineContext.job.cancelAndJoin()
    }
}
