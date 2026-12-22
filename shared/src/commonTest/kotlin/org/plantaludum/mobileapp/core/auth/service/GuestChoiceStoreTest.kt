package org.plantaludum.mobileapp.core.auth.service

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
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

private object UnreadableDataStore : DataStore<Preferences> {
    override val data: Flow<Preferences> = flow { throw IOException("unreadable file") }
    override suspend fun updateData(transform: suspend (t: Preferences) -> Preferences): Preferences =
        throw IOException("unreadable file")
}

class GuestChoiceStoreTest {

    private val path = FileSystem.SYSTEM_TEMPORARY_DIRECTORY / "guest-${Random.nextLong()}.preferences_pb"

    @AfterTest
    fun deleteFile() {
        FileSystem.SYSTEM.delete(path, mustExist = false)
    }

    @Test
    fun theChoiceIsAbsentAtFirstAndSurvivesARestartOnceRemembered() = runTest {
        val first = CoroutineScope(Dispatchers.Default + Job())
        val store = DataStoreGuestChoiceStore(createPreferencesDataStore(path.toString(), first))
        assertEquals(false, store.remembered.first())
        store.remember()
        assertEquals(true, store.remembered.first())
        // The file accepts a new instance only after the first one is closed.
        first.coroutineContext.job.cancelAndJoin()

        val second = CoroutineScope(Dispatchers.Default + Job())
        val reopened = DataStoreGuestChoiceStore(createPreferencesDataStore(path.toString(), second))
        assertEquals(true, reopened.remembered.first())
        second.coroutineContext.job.cancelAndJoin()
    }

    @Test
    fun aForgottenChoiceIsAbsentAgain() = runTest {
        val scope = CoroutineScope(Dispatchers.Default + Job())
        val store = DataStoreGuestChoiceStore(createPreferencesDataStore(path.toString(), scope))
        store.remember()
        store.forget()
        assertEquals(false, store.remembered.first())
        scope.coroutineContext.job.cancelAndJoin()
    }

    @Test
    fun aReadErrorCountsAsNoChoice() = runTest {
        assertEquals(false, DataStoreGuestChoiceStore(UnreadableDataStore).remembered.first())
    }
}
