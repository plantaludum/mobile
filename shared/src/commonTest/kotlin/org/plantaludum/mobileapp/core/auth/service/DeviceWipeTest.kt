package org.plantaludum.mobileapp.core.auth.service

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
import org.plantaludum.mobileapp.core.analytics.Consent
import org.plantaludum.mobileapp.core.analytics.DataStoreConsentStore
import org.plantaludum.mobileapp.core.database.maintenance.DeviceMaintenanceDao
import org.plantaludum.mobileapp.core.preferences.createPreferencesDataStore
import kotlin.random.Random
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

private class FakeDeviceMaintenanceDao(private val failing: Boolean = false) : DeviceMaintenanceDao {
    var cleared = 0
    override suspend fun clearQuizTaxonCrossRefs() = Unit
    override suspend fun clearQuizzes() = Unit
    override suspend fun clearTaxons() = Unit
    override suspend fun clearFavorites() = Unit
    override suspend fun clearFavoritePendingOps() = Unit
    override suspend fun clearGames() = Unit
    override suspend fun clearSeenPhotos() = Unit
    override suspend fun clearAccountProfiles() = Unit
    override suspend fun clearAccountProfileSections() = Unit
    override suspend fun clearSpeciesDetails() = Unit
    override suspend fun clearEverything() {
        if (failing) throw IOException("database locked")
        cleared++
    }
}

class DeviceWipeTest {

    private val path = FileSystem.SYSTEM_TEMPORARY_DIRECTORY / "wipe-${Random.nextLong()}.preferences_pb"
    private val scope = CoroutineScope(Dispatchers.Default + Job())
    private val preferences = createPreferencesDataStore(path.toString(), scope)

    @AfterTest
    fun deleteFile() {
        FileSystem.SYSTEM.delete(path, mustExist = false)
    }

    @Test
    fun theWipeErasesTheTokensTheDatabaseTheWholePreferencesFileAndTheImages() = runTest {
        // Four writers share the file: the session, the preferences of the device, a feature
        // and the consent to usage statistics.
        DataStoreGuestChoiceStore(preferences).remember()
        val deletion = DataStoreAccountDeletionStore(preferences).apply { markStarted() }
        preferences.edit { it[stringPreferencesKey("last_game_settings")] = "level=EASY" }
        val consent = DataStoreConsentStore(preferences).apply {
            write(accepted = true)
            setPending("user-a", accepted = true)
        }
        var tokensCleared = 0
        var imagesCleared = 0
        val database = FakeDeviceMaintenanceDao()

        DefaultDeviceWipe({ tokensCleared++ }, database, preferences, { imagesCleared++ }).wipe()

        assertEquals(1, tokensCleared)
        assertEquals(1, database.cleared)
        assertEquals(1, imagesCleared)
        assertTrue(preferences.data.first().asMap().isEmpty())
        assertEquals(false, deletion.isStarted())
        assertEquals(Consent.NotAsked, consent.consent.first())
        assertNull(consent.pending("user-a"))
        scope.coroutineContext.job.cancelAndJoin()
    }

    @Test
    fun aStoreThatFailsDoesNotKeepTheOthers() = runTest {
        DataStoreGuestChoiceStore(preferences).remember()
        var tokensCleared = 0
        var imagesCleared = 0

        DefaultDeviceWipe(
            clearTokens = { tokensCleared++ },
            database = FakeDeviceMaintenanceDao(failing = true),
            preferences = preferences,
            images = { imagesCleared++ },
        ).wipe()

        assertEquals(1, tokensCleared)
        assertEquals(1, imagesCleared)
        assertTrue(preferences.data.first().asMap().isEmpty())
        scope.coroutineContext.job.cancelAndJoin()
    }
}
