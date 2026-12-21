package org.plantaludum.mobileapp.core.network

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalCoroutinesApi::class)
class ConnectivityObserverTest {

    private val network = FakeConnectivityObserver()
    private var events = 0

    private fun TestScope.observe() {
        backgroundScope.launch { network.networkBack.collect { events++ } }
        runCurrent()
    }

    private fun TestScope.set(vararg states: Boolean) {
        states.forEach { network.setOnline(it) }
        runCurrent()
    }

    @Test
    fun turningTheNetworkOffThenOnEmitsOneEvent() = runTest {
        observe()

        set(true, false, true)

        assertEquals(1, events)
    }

    @Test
    fun aNetworkThatIsThereFromTheStartEmitsNothing() = runTest {
        observe()

        set(true)

        assertEquals(0, events)
    }

    @Test
    fun anAppStartedWithoutNetworkEmitsOneEventWhenItArrives() = runTest {
        observe()

        set(false, true)

        assertEquals(1, events)
    }

    @Test
    fun aStateReportedSeveralTimesCountsOnce() = runTest {
        observe()

        set(true, true, false, false, true, true, true)

        assertEquals(1, events)
    }

    @Test
    fun eachReturnOfTheNetworkEmitsItsOwnEvent() = runTest {
        observe()

        set(true, false, true, false, false, true)

        assertEquals(2, events)
    }

    @Test
    fun losingTheNetworkEmitsNothing() = runTest {
        observe()

        set(true, false)

        assertEquals(0, events)
    }

    @Test
    fun theRuleAppliesToAnyFlowOfStates() = runTest {
        assertEquals(listOf(Unit, Unit), flowOf(false, true, true, false, true).networkBack().toList())
    }
}
