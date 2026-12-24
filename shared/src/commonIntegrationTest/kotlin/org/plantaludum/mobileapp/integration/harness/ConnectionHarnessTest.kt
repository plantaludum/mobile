package org.plantaludum.mobileapp.integration.harness

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlin.time.Duration.Companion.seconds
import org.plantaludum.mobileapp.core.network.ConnectionMonitor
import org.plantaludum.mobileapp.core.network.ConnectionStatus
import org.plantaludum.mobileapp.core.network.StatusProbe
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ConnectionHarnessTest {

    // Not runTest: its virtual time would end the timeout of the status request before the
    // scripted API, which answers on its own threads, has answered.
    private fun connectionTest(replies: List<Reply> = emptyList(), body: suspend (TestApp) -> Unit) = runBlocking {
        TestApp(replies).use { app -> withTimeout(30.seconds) { body(app) } }
    }

    @Test
    fun theStatusRouteAnswersOutsideTheCalls() = connectionTest { app ->
        assertTrue(app.get<StatusProbe>().answers())
        assertTrue(app.get<StatusProbe>().answers())
        assertEquals(emptyList(), app.api.calls)
    }

    @Test
    fun aScriptedStatusReplyIsCountedLikeAnyRequest() = connectionTest(listOf(Reply(TestApp.STATUS_PATH, offline = true))) { app ->
        assertFalse(app.get<StatusProbe>().answers())
        assertEquals(1, app.api.calls.size)
    }

    @Test
    fun theMonitorFollowsTheNetworkOfTheScenario() = connectionTest { app ->
        val status = app.get<ConnectionMonitor>().status

        app.network.setOnline(false)
        status.first { it == ConnectionStatus.DeviceOffline }

        app.network.setOnline(true)
        status.first { it == ConnectionStatus.Online }
        assertEquals(emptyList(), app.api.calls)
    }

    @Test
    fun aReturnToTheForegroundChecksAnUnreachableServiceAtOnce() = connectionTest(listOf(Reply(TestApp.STATUS_PATH, offline = true))) { app ->
        val status = app.get<ConnectionMonitor>().status
        app.network.setOnline(false)
        status.first { it == ConnectionStatus.DeviceOffline }
        app.network.setOnline(true)
        status.first { it == ConnectionStatus.ServiceUnreachable }

        app.returnToForeground()

        status.first { it == ConnectionStatus.Online }
    }
}
