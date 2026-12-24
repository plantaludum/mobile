package org.plantaludum.mobileapp.core.analytics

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
import kotlin.test.assertNull

private object UnreadableDataStore : DataStore<Preferences> {
    override val data: Flow<Preferences> = flow { throw IOException("unreadable file") }
    override suspend fun updateData(transform: suspend (t: Preferences) -> Preferences): Preferences =
        throw IOException("unreadable file")
}

class ConsentStoreTest {

    private val path = FileSystem.SYSTEM_TEMPORARY_DIRECTORY / "consent-${Random.nextLong()}.preferences_pb"

    @AfterTest
    fun deleteFile() {
        FileSystem.SYSTEM.delete(path, mustExist = false)
    }

    // The file accepts a new instance only after the scope of the previous one is closed.
    private suspend fun <T> withStore(use: suspend (DataStoreConsentStore) -> T): T {
        val scope = CoroutineScope(Dispatchers.Default + Job())
        return try {
            use(DataStoreConsentStore(createPreferencesDataStore(path.toString(), scope)))
        } finally {
            scope.coroutineContext.job.cancelAndJoin()
        }
    }

    @Test
    fun theConsentWasNeverAskedAtFirst() = runTest {
        assertEquals(Consent.NotAsked, withStore { it.consent.first() })
    }

    @Test
    fun eachAnswerIsReadBackAfterARestart() = runTest {
        withStore { it.write(accepted = true) }
        assertEquals(Consent.Accepted, withStore { it.consent.first() })

        withStore { it.write(accepted = false) }
        assertEquals(Consent.Refused, withStore { it.consent.first() })
    }

    @Test
    fun anUnreadableFileCountsAsNeverAsked() = runTest {
        val store = DataStoreConsentStore(UnreadableDataStore)

        assertEquals(Consent.NotAsked, store.consent.first())
        assertNull(store.pending("user-a"))
    }

    @Test
    fun theAnswerToSendIsStoredReadBackAndCleared() = runTest {
        withStore { it.setPending("user-a", accepted = false) }
        assertEquals(false, withStore { it.pending("user-a") })

        withStore { it.setPending("user-a", accepted = true) }
        assertEquals(true, withStore { it.pending("user-a") })

        withStore { it.clearPending() }
        assertNull(withStore { it.pending("user-a") })
    }

    @Test
    fun theAnswerToSendOfAnotherAccountIsDroppedWhenRead() = runTest {
        withStore { it.setPending("user-a", accepted = true) }

        assertNull(withStore { it.pending("user-b") })
        // Dropped for good: its own account does not get it back either.
        assertNull(withStore { it.pending("user-a") })
    }

    @Test
    fun clearingForgetsTheAnswerAndTheAnswerToSend() = runTest {
        withStore {
            it.write(accepted = true)
            it.setPending("user-a", accepted = true)
            it.clear()
        }

        assertEquals(Consent.NotAsked, withStore { it.consent.first() })
        assertNull(withStore { it.pending("user-a") })
    }

    @Test
    fun theAnswerToSendDoesNotChangeTheAnswerOfTheDevice() = runTest {
        withStore {
            it.write(accepted = true)
            it.setPending("user-a", accepted = false)
            it.clearPending()
        }

        assertEquals(Consent.Accepted, withStore { it.consent.first() })
    }
}
