package org.plantaludum.mobileapp.core.auth.service

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.job
import kotlinx.coroutines.test.runTest
import okio.FileSystem
import okio.IOException
import okio.SYSTEM
import org.plantaludum.mobileapp.core.preferences.createPreferencesDataStore
import kotlin.random.Random
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals

private object UnreadablePreferences : DataStore<Preferences> {
    override val data: Flow<Preferences> = flow { throw IOException("unreadable file") }
    override suspend fun updateData(transform: suspend (t: Preferences) -> Preferences): Preferences =
        throw IOException("unreadable file")
}

class AccountDeletionStoreTest {

    private val path = FileSystem.SYSTEM_TEMPORARY_DIRECTORY / "deletion-${Random.nextLong()}.preferences_pb"

    @AfterTest
    fun deleteFile() {
        FileSystem.SYSTEM.delete(path, mustExist = false)
    }

    @Test
    fun theFlagIsAbsentAtFirstAndSurvivesARestartOnceSet() = runTest {
        val first = CoroutineScope(Dispatchers.Default + Job())
        val store = DataStoreAccountDeletionStore(createPreferencesDataStore(path.toString(), first))
        assertEquals(false, store.isStarted())
        store.markStarted()
        assertEquals(true, store.isStarted())
        // The file accepts a new instance only after the first one is closed.
        first.coroutineContext.job.cancelAndJoin()

        val second = CoroutineScope(Dispatchers.Default + Job())
        val reopened = DataStoreAccountDeletionStore(createPreferencesDataStore(path.toString(), second))
        assertEquals(true, reopened.isStarted())
        second.coroutineContext.job.cancelAndJoin()
    }

    @Test
    fun aClearedFlagIsAbsentAgainAfterARestart() = runTest {
        val first = CoroutineScope(Dispatchers.Default + Job())
        val store = DataStoreAccountDeletionStore(createPreferencesDataStore(path.toString(), first))
        store.markStarted()
        store.clear()
        assertEquals(false, store.isStarted())
        first.coroutineContext.job.cancelAndJoin()

        val second = CoroutineScope(Dispatchers.Default + Job())
        val reopened = DataStoreAccountDeletionStore(createPreferencesDataStore(path.toString(), second))
        assertEquals(false, reopened.isStarted())
        second.coroutineContext.job.cancelAndJoin()
    }

    @Test
    fun aReadErrorCountsAsNoDeletionStarted() = runTest {
        assertEquals(false, DataStoreAccountDeletionStore(UnreadablePreferences).isStarted())
    }
}
