package org.plantaludum.mobileapp.core.network

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.plantaludum.mobileapp.core.auth.service.RenewalOutcome
import org.plantaludum.mobileapp.core.auth.service.SessionRenewal
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

private class FakeStatusProbe : StatusProbe {
    var answers = true

    /** When set, a check waits for it, as a request in flight does. */
    var gate: CompletableDeferred<Unit>? = null

    /** Virtual time of each request. */
    val calls = mutableListOf<Long>()
    lateinit var scope: TestScope

    override suspend fun answers(): Boolean {
        calls += scope.currentTime
        gate?.await()
        return answers
    }
}

private class FakeSessionRenewal : SessionRenewal {
    var outcome = RenewalOutcome.NotNeeded
    var calls = 0

    override suspend fun renewForConnectionCheck(): RenewalOutcome {
        calls++
        return outcome
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class ConnectionMonitorTest {

    private val network = FakeConnectivityObserver()
    private val outcomes = ApiOutcomes()
    private val probe = FakeStatusProbe()
    private val renewal = FakeSessionRenewal()
    private var restored = 0

    private fun TestScope.monitor(online: Boolean = true, visible: Boolean = true): ConnectionMonitor {
        probe.scope = this
        network.setOnline(online)
        val monitor = ConnectionMonitor(network, outcomes, probe, renewal, backgroundScope)
        backgroundScope.launch { monitor.restored.collect { restored++ } }
        monitor.setVisible(visible)
        runCurrent()
        return monitor
    }

    private fun TestScope.requestFails() {
        outcomes.report(ApiOutcome.Failed)
        runCurrent()
    }

    private fun TestScope.network(online: Boolean) {
        network.setOnline(online)
        runCurrent()
    }

    /** A monitor whose first check just failed, at the virtual time 0. */
    private fun TestScope.unreachableMonitor(visible: Boolean = true): ConnectionMonitor {
        val monitor = monitor(visible = visible)
        probe.answers = false
        requestFails()
        assertEquals(ConnectionStatus.ServiceUnreachable, monitor.status.value)
        return monitor
    }

    // Connection states

    @Test
    fun anAppStartedWithANetworkIsOnlineWithoutAnyCheck() = runTest {
        val monitor = monitor(online = true)

        assertEquals(ConnectionStatus.Online, monitor.status.value)
        assertEquals(emptyList(), probe.calls)
        assertEquals(0, restored)
    }

    @Test
    fun anAppStartedWithoutNetworkIsDeviceOffline() = runTest {
        val monitor = monitor(online = false)

        assertEquals(ConnectionStatus.DeviceOffline, monitor.status.value)
        assertEquals(emptyList(), probe.calls)
    }

    @Test
    fun losingTheNetworkMakesTheAppDeviceOffline() = runTest {
        val monitor = monitor()

        network(false)

        assertEquals(ConnectionStatus.DeviceOffline, monitor.status.value)
    }

    @Test
    fun aCheckWithoutAnswerWhileTheDeviceHasANetworkMakesTheServiceUnreachable() = runTest {
        val monitor = monitor()
        probe.answers = false

        requestFails()

        assertEquals(ConnectionStatus.ServiceUnreachable, monitor.status.value)
    }

    @Test
    fun offlineWinsOverServiceUnreachable() = runTest {
        val monitor = unreachableMonitor()

        network(false)

        assertEquals(ConnectionStatus.DeviceOffline, monitor.status.value)
    }

    @Test
    fun aNetworkLostDuringACheckKeepsTheAppDeviceOffline() = runTest {
        val monitor = monitor()
        probe.gate = CompletableDeferred()
        requestFails()

        network(false)
        probe.gate!!.complete(Unit)
        runCurrent()

        assertEquals(ConnectionStatus.DeviceOffline, monitor.status.value)
    }

    // Connection check

    @Test
    fun aCheckRenewsTheSessionBeforeItAsksTheStatus() = runTest {
        val monitor = monitor(online = false)

        network(true)

        assertEquals(1, renewal.calls)
        assertEquals(1, probe.calls.size)
        assertEquals(ConnectionStatus.Online, monitor.status.value)
    }

    @Test
    fun anAuthenticationServerThatDoesNotAnswerMakesTheServiceUnreachableEvenWhenTheApiAnswers() = runTest {
        val monitor = monitor()
        renewal.outcome = RenewalOutcome.Unreachable
        probe.answers = true

        requestFails()

        assertEquals(ConnectionStatus.ServiceUnreachable, monitor.status.value)
    }

    @Test
    fun aRenewedARefusedOrANeedlessRenewalLetsTheStatusDecide() = runTest {
        listOf(RenewalOutcome.NotNeeded, RenewalOutcome.Renewed, RenewalOutcome.Refused).forEach { outcome ->
            val monitor = monitor(online = false)
            renewal.outcome = outcome

            network(true)

            assertEquals(ConnectionStatus.Online, monitor.status.value, "after $outcome")
        }
    }

    // When the connection is checked

    @Test
    fun theReturnOfTheNetworkMakesTheAppOnlineOnceTheCheckPasses() = runTest {
        val monitor = monitor(online = false)

        network(true)

        assertEquals(ConnectionStatus.Online, monitor.status.value)
        assertEquals(1, restored)
    }

    @Test
    fun theReturnOfTheNetworkWithAServerDownMakesTheServiceUnreachable() = runTest {
        val monitor = monitor(online = false)
        probe.answers = false

        network(true)

        assertEquals(ConnectionStatus.ServiceUnreachable, monitor.status.value)
        assertEquals(0, restored)
    }

    @Test
    fun theFailureOfASingleEndpointLeavesTheAppOnline() = runTest {
        val monitor = monitor()
        val seen = mutableListOf<ConnectionStatus>()
        backgroundScope.launch { monitor.status.collect { seen += it } }

        requestFails()

        assertEquals(1, probe.calls.size)
        assertEquals(listOf(ConnectionStatus.Online), seen)
        assertEquals(0, restored)
    }

    @Test
    fun anAnsweredRequestWhileTheServiceIsUnreachableMakesTheAppOnline() = runTest {
        val monitor = unreachableMonitor()

        outcomes.report(ApiOutcome.Answered)
        runCurrent()

        assertEquals(ConnectionStatus.Online, monitor.status.value)
        assertEquals(1, restored)
    }

    @Test
    fun aRequestThatFailsWhileTheDeviceIsOfflineStartsNoCheck() = runTest {
        monitor(online = false)

        requestFails()
        advanceTimeBy(2.minutes)

        assertEquals(emptyList(), probe.calls)
    }

    @Test
    fun aTriggerThatArrivesDuringACheckIsDropped() = runTest {
        monitor()
        probe.gate = CompletableDeferred()

        requestFails()
        requestFails()
        probe.gate!!.complete(Unit)
        runCurrent()

        assertEquals(1, probe.calls.size)
    }

    @Test
    fun comingBackToTheForegroundWhileUnreachableChecksAtOnce() = runTest {
        val monitor = unreachableMonitor(visible = false)
        advanceTimeBy(7.seconds)
        probe.answers = true

        monitor.setVisible(true)
        runCurrent()

        assertEquals(listOf(0L, 7_000L), probe.calls)
        assertEquals(ConnectionStatus.Online, monitor.status.value)
    }

    @Test
    fun comingBackToTheForegroundWhileOnlineChecksNothing() = runTest {
        val monitor = monitor(visible = false)

        monitor.setVisible(true)
        runCurrent()

        assertEquals(emptyList(), probe.calls)
    }

    // Repeated checks while the service is unreachable

    @Test
    fun theChecksRepeatAfter5Then10Then20ThenEvery30Seconds() = runTest {
        unreachableMonitor()

        advanceTimeBy(2.minutes)

        assertEquals(listOf(0L, 5_000L, 15_000L, 35_000L, 65_000L, 95_000L), probe.calls)
    }

    @Test
    fun aServerThatComesBackIsSeenAtTheNextCheckAndTheChecksStop() = runTest {
        val monitor = unreachableMonitor()
        advanceTimeBy(6.seconds)
        probe.answers = true

        advanceTimeBy(2.minutes)

        assertEquals(ConnectionStatus.Online, monitor.status.value)
        assertEquals(listOf(0L, 5_000L, 15_000L), probe.calls)
        assertEquals(1, restored)
    }

    @Test
    fun noCheckRunsWhileTheAppIsHidden() = runTest {
        val monitor = unreachableMonitor()

        monitor.setVisible(false)
        advanceTimeBy(2.minutes)

        assertEquals(listOf(0L), probe.calls)
        assertEquals(ConnectionStatus.ServiceUnreachable, monitor.status.value)
    }

    @Test
    fun noCheckRunsWhileTheDeviceIsOfflineUntilTheNetworkReturns() = runTest {
        unreachableMonitor()

        network(false)
        advanceTimeBy(2.minutes)
        assertEquals(listOf(0L), probe.calls)

        network(true)
        assertEquals(listOf(0L, 120_000L), probe.calls)
    }

    @Test
    fun theDelaysStartAgainAt5SecondsEachTimeTheServiceBecomesUnreachable() = runTest {
        unreachableMonitor()
        advanceTimeBy(40.seconds)
        network(false)

        network(true)
        advanceTimeBy(16.seconds)

        assertEquals(listOf(0L, 5_000L, 15_000L, 35_000L, 40_000L, 45_000L, 55_000L), probe.calls)
    }

    @Test
    fun restoredFiresOncePerReturnToOnline() = runTest {
        val monitor = monitor()

        repeat(3) {
            network(false)
            network(true)
            // A second check that passes while the app is already online is not a return.
            requestFails()
        }

        assertEquals(ConnectionStatus.Online, monitor.status.value)
        assertEquals(3, restored)
    }
}
