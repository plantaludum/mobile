package org.plantaludum.mobileapp.integration.harness

import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.test.runTest
import org.plantaludum.gbif.sdk.GbifClient
import org.plantaludum.mobileapp.features.`quiz-detail`.domain.QuizDetailRepository
import org.plantaludum.mobileapp.features.`quiz-detail`.domain.QuizDetailResult
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ScriptedApiTest {
    private fun path(quizId: String) = "/api/v1/quizzes/$quizId/detail"
    private fun notFound(quizId: String, gate: CompletableDeferred<Unit>? = null) =
        Reply(path(quizId), status = HttpStatusCode.NotFound, gate = gate)

    @Test
    fun responseWaitsForRelease() = runTest {
        val gate = CompletableDeferred<Unit>()
        TestApp(listOf(notFound("q1", gate))).use { app ->
            assertNull(app.koin.getOrNull<GbifClient>())
            val result = async { app.get<QuizDetailRepository>().load("q1") }
            app.api.awaitCalls(1)
            assertFalse(result.isCompleted)
            gate.complete(Unit)
            assertEquals(QuizDetailResult.NotFound, result.await())
        }
    }

    @Test
    fun routesAreServedInAnyOrder() = runTest {
        TestApp(listOf(notFound("q1"), Reply(path("q2"), status = HttpStatusCode.InternalServerError))).use { app ->
            val repository = app.get<QuizDetailRepository>()
            assertIs<QuizDetailResult.Error>(repository.load("q2"))
            assertEquals(QuizDetailResult.NotFound, repository.load("q1"))
            assertEquals(2, app.api.calls.size)
        }
    }

    @Test
    fun repliesOfOneRouteAreServedInOrder() = runTest {
        TestApp(listOf(Reply(path("q1"), status = HttpStatusCode.InternalServerError), notFound("q1"))).use { app ->
            val repository = app.get<QuizDetailRepository>()
            assertIs<QuizDetailResult.Error>(repository.load("q1"))
            assertEquals(QuizDetailResult.NotFound, repository.load("q1"))
        }
    }

    @Test
    fun unexpectedRequestSurvivesErrorMapping() = runTest {
        val failure = assertFailsWith<IllegalStateException> {
            TestApp().use { app ->
                assertIs<QuizDetailResult.Error>(app.get<QuizDetailRepository>().load("q1"))
            }
        }
        assertTrue(failure.message.orEmpty().contains("Unexpected"))
    }

    @Test
    fun unusedReplyFailsOnClose() {
        val failure = assertFailsWith<IllegalStateException> {
            TestApp(listOf(notFound("q1"))).use { }
        }
        assertTrue(failure.message.orEmpty().contains("Unused"))
    }
}
