package org.plantaludum.mobileapp.integration.harness

import org.plantaludum.mobileapp.core.data.AccountAvatarSource
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.flow.first
import org.plantaludum.gbif.sdk.GbifClient
import org.plantaludum.mobileapp.core.domain.DataError
import org.plantaludum.mobileapp.core.domain.Result
import org.plantaludum.mobileapp.features.profile.domain.AccountProfileRepository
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
    fun anOfflineReplyIsAMissingConnectionForTheDataLayer() = runTest {
        TestApp(accountProfileReplies("user-a", completedGameCount = 4) + accountProfileOffline()).use { app ->
            app.signIn("user-a")
            val profiles = app.get<AccountProfileRepository>()

            assertIs<Result.Success<Unit>>(profiles.refresh())
            assertEquals(Result.Error(DataError.Remote.NO_INTERNET), profiles.refresh())

            assertEquals(4, profiles.observe().first()?.completedGameCount)
            assertEquals(4, app.api.calls.size)
        }
    }

    @Test
    fun aProfileReplyWithAnAvatarPathGivesTheAppTheAddressToLookForInTheImageRequests() = runTest {
        TestApp(accountProfileReplies("user-a", avatarPath = avatarPath("user-a", revision = 2))).use { app ->
            app.signIn("user-a")

            assertIs<Result.Success<Unit>>(app.get<AccountProfileRepository>().refresh())

            assertEquals(avatarUrl("/api/v1/user-profiles/user-a/avatar?v=2"), app.get<AccountAvatarSource>().observe().first())
            assertEquals(emptyList(), app.imageRequests)
        }
    }

    @Test
    fun aProfileReplyWithoutAnAvatarPathGivesNoAddress() = runTest {
        TestApp(accountProfileReplies("user-a")).use { app ->
            app.signIn("user-a")

            assertIs<Result.Success<Unit>>(app.get<AccountProfileRepository>().refresh())

            assertNull(app.get<AccountAvatarSource>().observe().first())
        }
    }

    @Test
    fun unusedReplyFailsOnClose() {
        val failure = assertFailsWith<IllegalStateException> {
            TestApp(listOf(notFound("q1"))).use { }
        }
        assertTrue(failure.message.orEmpty().contains("Unused"))
    }
}
