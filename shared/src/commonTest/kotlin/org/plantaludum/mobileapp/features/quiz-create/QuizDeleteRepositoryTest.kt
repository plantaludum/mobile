package org.plantaludum.mobileapp.features.`quiz-create`

import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.plantaludum.mobileapp.core.data.ApiClient
import org.plantaludum.mobileapp.core.domain.Result
import org.plantaludum.mobileapp.features.favorites.FakeFavoriteRepository
import org.plantaludum.mobileapp.features.`my-quizzes`.FakeMyQuizzesRepository
import org.plantaludum.mobileapp.features.`quiz-create`.data.DefaultQuizDeleteRepository
import org.plantaludum.mobileapp.features.`quiz-create`.domain.QuizDeleteError
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class QuizDeleteRepositoryTest {

    private val favorites = FakeFavoriteRepository(initial = setOf("q1", "q2"))
    private val myQuizzes = FakeMyQuizzesRepository()
    private val requests = mutableListOf<String>()

    private fun TestScope.repository(engine: MockEngine) = DefaultQuizDeleteRepository(
        ApiClient(engine, languageTags = { listOf("en") }) { "token-1" },
        favorites,
        myQuizzes,
        appScope = this,
    )

    private fun answering(status: HttpStatusCode) = MockEngine { request ->
        requests += "${request.method.value} ${request.url.encodedPath}"
        respond("", status)
    }

    @Test
    fun aDeletedQuizAndAQuizAlreadyGoneLeaveTheFavoritesAndRefreshTheProfileSection() = runTest {
        for (status in listOf(HttpStatusCode.NoContent, HttpStatusCode.NotFound)) {
            requests.clear()
            favorites.forgotten.clear()
            myQuizzes.refreshCalls = 0

            assertEquals(Result.Success(Unit), repository(answering(status)).delete("q1"))
            advanceUntilIdle()

            assertEquals(listOf("DELETE /api/v1/quizzes/q1"), requests)
            assertEquals(listOf("q1"), favorites.forgotten)
            assertEquals(1, myQuizzes.refreshCalls)
        }
    }

    @Test
    fun theDeletionDoesNotWaitForTheProfileSection() = runTest {
        val gate = CompletableDeferred<Unit>()
        myQuizzes.onRefresh = { gate.await(); Result.Success(Unit) }

        assertEquals(Result.Success(Unit), repository(answering(HttpStatusCode.NoContent)).delete("q1"))

        gate.complete(Unit)
    }

    @Test
    fun aFailureChangesNothingAndTellsAMissingConnectionApart() = runTest {
        val offline = MockEngine { throw IllegalStateException("offline") }

        assertEquals(Result.Error(QuizDeleteError.NO_CONNECTION), repository(offline).delete("q1"))
        for (status in listOf(HttpStatusCode.Unauthorized, HttpStatusCode.Forbidden, HttpStatusCode.InternalServerError)) {
            assertEquals(Result.Error(QuizDeleteError.OTHER), repository(answering(status)).delete("q1"))
        }
        advanceUntilIdle()

        assertEquals(emptyList(), favorites.forgotten)
        assertEquals(0, myQuizzes.refreshCalls)
    }

    @Test
    fun aCancellationIsNotSwallowed() = runTest {
        val cancelled = MockEngine { throw CancellationException("left the screen") }

        assertFailsWith<CancellationException> { repository(cancelled).delete("q1") }
    }
}
