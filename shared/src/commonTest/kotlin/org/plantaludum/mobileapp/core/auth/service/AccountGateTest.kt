package org.plantaludum.mobileapp.core.auth.service

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import org.plantaludum.mobileapp.features.favorites.FakeProfileSource
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

@OptIn(ExperimentalCoroutinesApi::class)
class AccountGateTest {

    private val profile = FakeProfileSource()
    private val events = mutableListOf<String>()
    private val gate = AccountGate(profile) { events += "clear for ${profile.profile.value?.subject}" }

    @Test
    fun theTokenIsDroppedAtTheFirstCallAndThenOnlyWhenTheAccountChanges() = runTest {
        assertNull(gate.currentSubject())
        assertNull(gate.currentSubject())
        profile.signIn("a")
        assertEquals("a", gate.currentSubject())
        assertEquals("a", gate.currentSubject())
        profile.signIn("b")
        assertEquals("b", gate.currentSubject())
        profile.signIn(null)
        assertNull(gate.currentSubject())

        assertEquals(listOf("clear for null", "clear for a", "clear for b", "clear for null"), events)
    }

    @Test
    fun twoCallersSeeTheSameChangeAndTheTokenIsDroppedOnceBeforeEitherSends() = runTest {
        profile.signIn("a")
        gate.currentSubject()
        events.clear()
        profile.signIn("b")

        val favorites = launch { events += "favorites send as ${gate.currentSubject()}" }
        val games = launch { events += "games send as ${gate.currentSubject()}" }
        joinAll(favorites, games)

        assertEquals(listOf("clear for b", "favorites send as b", "games send as b"), events)
    }

    @Test
    fun aSecondCallerDoesNotDropTheTokenWhileTheFirstOneIsSending() = runTest {
        profile.signIn("a")
        gate.currentSubject()
        events.clear()
        profile.signIn("b")
        val serverAnswer = CompletableDeferred<Unit>()

        val favorites = launch {
            events += "favorites send as ${gate.currentSubject()}"
            serverAnswer.await()
            events += "favorites sent"
        }
        runCurrent()
        events += "games send as ${gate.currentSubject()}"
        serverAnswer.complete(Unit)
        favorites.join()

        assertEquals(listOf("clear for b", "favorites send as b", "games send as b", "favorites sent"), events)
    }

    @Test
    fun callersOnSeveralThreadsDropTheTokenOnce() = runTest {
        var clears = 0
        val gate = AccountGate(FakeProfileSource("a")) { clears++ }

        val subjects = withContext(Dispatchers.Default) {
            List(50) { async { gate.currentSubject() } }.awaitAll()
        }

        assertEquals(1, clears)
        assertEquals(List(50) { "a" }, subjects)
    }
}
