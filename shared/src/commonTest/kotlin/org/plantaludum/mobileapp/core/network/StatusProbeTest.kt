package org.plantaludum.mobileapp.core.network

import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runTest
import org.plantaludum.mobileapp.core.data.ApiClient
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class StatusProbeTest {

    private val outcomes = ApiOutcomes()

    // The engine answers on the test dispatcher: on its own threads, the virtual clock would run
    // past the timeout of the probe before any answer.
    private fun TestScope.probe(handler: suspend () -> HttpStatusCode): StatusProbe {
        val engine = MockEngine.create {
            dispatcher = StandardTestDispatcher(testScheduler)
            addHandler { respond("", handler()) }
        }
        return ApiStatusProbe(ApiClient(engine, languageTags = { listOf("en") }, apiOutcomes = outcomes) { null }.status)
    }

    @Test
    fun a204Passes() = runTest {
        assertTrue(probe { HttpStatusCode.NoContent }.answers())
    }

    @Test
    fun a404PassesSoThatAnApiWithoutTheRouteStaysOnline() = runTest {
        assertTrue(probe { HttpStatusCode.NotFound }.answers())
    }

    @Test
    fun a503Fails() = runTest {
        assertFalse(probe { HttpStatusCode.ServiceUnavailable }.answers())
    }

    @Test
    fun anExceptionFails() = runTest {
        assertFalse(probe { throw IllegalStateException("no route to host") }.answers())
    }

    @Test
    fun anAnswerThatNeverComesFailsAfterFiveSeconds() = runTest {
        assertFalse(probe { awaitCancellation() }.answers())

        assertEquals(5_000, currentTime)
    }

    @Test
    fun theProbeReportsNothingToTheOutcomes() = runTest {
        probe { HttpStatusCode.ServiceUnavailable }.answers()

        assertEquals(emptyList(), outcomes.outcomes.replayCache)
    }
}
