package org.plantaludum.mobileapp.features.`quiz-play`

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.plantaludum.mobileapp.core.network.FakeConnectionRestored
import org.plantaludum.mobileapp.features.favorites.FakeProfileSource
import org.plantaludum.mobileapp.features.`quiz-play`.data.GameSyncTriggers
import org.plantaludum.mobileapp.features.`quiz-play`.domain.GameSync
import kotlin.test.Test
import kotlin.test.assertEquals

private class CountingGameSync : GameSync {
    var requests = 0
    override val gamesSent = emptyFlow<Unit>()
    override suspend fun sync() = error("a trigger must not wait for the sync")
    override fun requestSync() {
        requests++
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class GameSyncTriggersTest {

    private val profile = FakeProfileSource()
    private val connection = FakeConnectionRestored()
    private val gameSync = CountingGameSync()

    private fun TestScope.triggers() = GameSyncTriggers(profile, connection, gameSync, backgroundScope).also { runCurrent() }

    @Test
    fun theAccountFoundAtTheStartAsksForASync() = runTest {
        profile.signIn("user-1")

        triggers()

        assertEquals(1, gameSync.requests)
    }

    @Test
    fun eachChangeOfAccountAsksForASync() = runTest {
        triggers()
        gameSync.requests = 0

        profile.signIn("user-1")
        runCurrent()
        assertEquals(1, gameSync.requests)

        profile.signIn("user-2")
        runCurrent()
        assertEquals(2, gameSync.requests)

        profile.signIn(null)
        runCurrent()
        assertEquals(3, gameSync.requests)
    }

    @Test
    fun eachRestoredConnectionAsksForOneSync() = runTest {
        triggers()
        gameSync.requests = 0

        connection.restore()
        runCurrent()
        assertEquals(1, gameSync.requests)

        connection.restore()
        runCurrent()
        assertEquals(2, gameSync.requests)
    }
}
