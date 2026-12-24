package org.plantaludum.mobileapp.features.favorites

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.plantaludum.mobileapp.core.network.FakeConnectionRestored
import org.plantaludum.mobileapp.features.favorites.data.FavoriteSessionSync
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalCoroutinesApi::class)
class FavoriteSessionSyncTest {

    private val profile = FakeProfileSource("user-1")
    private val connection = FakeConnectionRestored()
    private val favorites = FakeFavoriteRepository()

    private fun TestScope.sync() = FavoriteSessionSync(profile, connection, favorites, backgroundScope).also { runCurrent() }

    @Test
    fun eachRestoredConnectionStartsOneSync() = runTest {
        sync()
        favorites.syncCalls = 0

        connection.restore()
        runCurrent()
        assertEquals(1, favorites.syncCalls)

        connection.restore()
        runCurrent()
        assertEquals(2, favorites.syncCalls)
    }

    @Test
    fun eachChangeOfAccountStillStartsASync() = runTest {
        sync()
        assertEquals(1, favorites.syncCalls)

        profile.signIn("user-2")
        runCurrent()
        assertEquals(2, favorites.syncCalls)

        profile.signIn(null)
        runCurrent()
        assertEquals(3, favorites.syncCalls)
    }
}
