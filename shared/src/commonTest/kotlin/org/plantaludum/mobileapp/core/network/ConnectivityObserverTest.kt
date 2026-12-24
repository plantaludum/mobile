package org.plantaludum.mobileapp.core.network

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalCoroutinesApi::class)
class ConnectivityObserverTest {

    @Test
    fun theFakeEmitsTheValuesItIsGivenRepeatsIncluded() = runTest {
        val network = FakeConnectivityObserver()
        val seen = mutableListOf<Boolean>()
        backgroundScope.launch { network.isOnline.collect { seen += it } }
        runCurrent()

        listOf(true, true, false, true).forEach(network::setOnline)
        runCurrent()

        assertEquals(listOf(true, true, false, true), seen)
    }

    @Test
    fun aCollectorFirstGetsTheStateSetBeforeItStarted() = runTest {
        val network = FakeConnectivityObserver(online = false)
        val seen = mutableListOf<Boolean>()
        backgroundScope.launch { network.isOnline.collect { seen += it } }
        runCurrent()

        assertEquals(listOf(false), seen)
    }
}
