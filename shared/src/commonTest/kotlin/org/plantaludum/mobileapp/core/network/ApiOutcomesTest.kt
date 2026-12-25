package org.plantaludum.mobileapp.core.network

import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.yield
import org.plantaludum.mobileapp.core.data.ApiClient
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

@OptIn(ExperimentalCoroutinesApi::class)
class ApiOutcomesTest {

    private val outcomes = ApiOutcomes()
    private val reported = mutableListOf<ApiOutcome>()

    private fun TestScope.observe() {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { outcomes.outcomes.collect { reported += it } }
    }

    private fun client(engine: MockEngine) = ApiClient(engine, languageTags = { listOf("en") }, apiOutcomes = outcomes) { null }

    private fun answering(status: HttpStatusCode) = MockEngine { respond("", status) }

    @Test
    fun anAnswerBelow500IsReportedAsAnswered() = runTest {
        observe()

        client(answering(HttpStatusCode.OK)).feed.getFeed()
        client(answering(HttpStatusCode.NotFound)).feed.getFeed()

        assertEquals(listOf(ApiOutcome.Answered, ApiOutcome.Answered), reported)
    }

    @Test
    fun a5xxAnswerIsReportedAsFailed() = runTest {
        observe()

        client(answering(HttpStatusCode.ServiceUnavailable)).feed.getFeed()

        assertEquals(listOf(ApiOutcome.Failed), reported)
    }

    @Test
    fun aRequestThatThrowsIsReportedAsFailedAndStillThrows() = runTest {
        observe()

        assertFailsWith<IllegalStateException> { client(MockEngine { throw IllegalStateException("no route to host") }).feed.getFeed() }

        assertEquals(listOf(ApiOutcome.Failed), reported)
    }

    @Test
    fun aCancelledRequestReportsNothing() = runTest {
        observe()
        val client = client(MockEngine { awaitCancellation() })

        val request = launch(UnconfinedTestDispatcher(testScheduler)) { client.feed.getFeed() }
        yield()
        request.cancelAndJoin()

        assertEquals(emptyList(), reported)
    }

    @Test
    fun theStatusRouteReportsNothing() = runTest {
        observe()

        client(answering(HttpStatusCode.NoContent)).status.getStatus()
        client(answering(HttpStatusCode.ServiceUnavailable)).status.getStatus()

        assertEquals(emptyList(), reported)
    }
}
