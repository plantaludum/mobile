package org.plantaludum.mobileapp.features.favorites

import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import org.plantaludum.mobileapp.core.data.ApiClient
import org.plantaludum.mobileapp.core.domain.Result
import org.plantaludum.mobileapp.features.favorites.data.network.LikeOutcome
import org.plantaludum.mobileapp.features.favorites.data.network.PlantaludumFavoriteRemoteDataSource
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class FavoriteRemoteDataSourceTest {

    private val likeBody = """{"id":"l1","userId":"u1","quizId":"q1","likedAt":"2026-01-01T00:00:00"}"""
    private val pageBody = """{"items":[],"page":0,"size":20,"totalElements":0,"totalPages":0}"""

    private fun engine(status: HttpStatusCode, body: String = "{}") = MockEngine {
        respond(body, status, headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()))
    }

    private fun source(engine: MockEngine) = PlantaludumFavoriteRemoteDataSource(ApiClient(engine, languageTags = { listOf("en") }) { "token" })

    @Test
    fun likeStatusesMapToQueueOutcomes() = runTest {
        val expected = mapOf(
            HttpStatusCode.Created to LikeOutcome.DONE,
            HttpStatusCode.Conflict to LikeOutcome.DONE,
            HttpStatusCode.NotFound to LikeOutcome.GONE,
            HttpStatusCode.BadRequest to LikeOutcome.REJECTED,
            HttpStatusCode.Unauthorized to LikeOutcome.RETRY,
            HttpStatusCode.Forbidden to LikeOutcome.RETRY,
            HttpStatusCode.TooManyRequests to LikeOutcome.RETRY,
            HttpStatusCode.ServiceUnavailable to LikeOutcome.RETRY,
        )
        expected.forEach { (status, outcome) ->
            assertEquals(outcome, source(engine(status, likeBody)).like("q1"), "like $status")
        }
    }

    @Test
    fun unlikeTreatsANotFoundLikeAsDone() = runTest {
        assertEquals(LikeOutcome.DONE, source(engine(HttpStatusCode.NoContent, "")).unlike("q1"))
        assertEquals(LikeOutcome.DONE, source(engine(HttpStatusCode.NotFound)).unlike("q1"))
        assertEquals(LikeOutcome.RETRY, source(engine(HttpStatusCode.InternalServerError)).unlike("q1"))
        assertEquals(LikeOutcome.RETRY, source(engine(HttpStatusCode.Forbidden)).unlike("q1"))
    }

    @Test
    fun aNetworkFailureIsRetried() = runTest {
        val offline = MockEngine { throw IllegalStateException("offline") }
        assertEquals(LikeOutcome.RETRY, source(offline).like("q1"))
    }

    @Test
    fun writesHitTheLikeEndpoints() = runTest {
        val engine = engine(HttpStatusCode.Created, likeBody)
        source(engine).like("q1")
        source(engine).unlike("q1")
        val (post, delete) = engine.requestHistory
        assertEquals(HttpMethod.Post, post.method)
        assertEquals("/api/v1/quiz-likes", post.url.encodedPath)
        assertEquals(HttpMethod.Delete, delete.method)
        assertEquals("/api/v1/quiz-likes/q1", delete.url.encodedPath)
    }

    @Test
    fun theLikedListAsksTheSearchForLikedQuizzesByLikeTime() = runTest {
        val engine = engine(HttpStatusCode.OK, pageBody)
        assertIs<Result.Success<*>>(source(engine).likedQuizzes(page = 1, size = 20))

        val url = engine.requestHistory.single().url
        assertEquals("/api/v1/quizzes/search", url.encodedPath)
        assertEquals("true", url.parameters["liked"])
        assertEquals("LIKED_AT", url.parameters["sort"])
        assertEquals("DESC", url.parameters["direction"])
        assertEquals("1", url.parameters["page"])
        listOf("includeTaxon", "includeTaxonPreview", "includeAuthor").forEach { assertEquals("true", url.parameters[it]) }
    }

    @Test
    fun theRawLikesListIsDecoded() = runTest {
        val result = source(engine(HttpStatusCode.OK, "[$likeBody]")).likes()
        assertEquals(listOf("q1"), (result as Result.Success).data.map { it.quizId })
    }
}
