package org.plantaludum.mobileapp.features.explore

import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import io.ktor.utils.io.ByteReadChannel
import kotlinx.coroutines.test.runTest
import org.plantaludum.mobileapp.core.data.ApiClient
import org.plantaludum.mobileapp.core.domain.DataError
import org.plantaludum.mobileapp.core.domain.Result
import org.plantaludum.mobileapp.features.explore.data.network.PlantaludumQuizRemoteDataSource
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private const val QUIZ_JSON = """
    {
      "id": "q1",
      "name": "Flore du printemps",
      "type": "USER_REGISTERED",
      "visibility": "GLOBAL",
      "species": [{"taxonId": "1", "observationIds": []}],
      "createdAt": "2026-03-01T10:00:00",
      "updatedAt": "2026-03-01T10:00:00"
    }
"""

/**
 * Guards the endpoint the Explorer actually consumes: the dedicated feed
 * (`GET /api/v1/feed`), not the quiz search without a filter. A regression here is invisible
 * to the ViewModel/cache tests because they fake the data source.
 */
class FeedRemoteDataSourceTest {

    private fun engine(
        body: String,
        status: HttpStatusCode = HttpStatusCode.OK,
    ) = MockEngine {
        respond(
            content = ByteReadChannel(body),
            status = status,
            headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
        )
    }

    @Test
    fun getFeedTargetsTheDedicatedFeedEndpoint() = runTest {
        val body =
            """{"items":[{"type":"QUIZ","quiz":$QUIZ_JSON}],"page":0,"size":20,"totalElements":1,"totalPages":1}"""
        val engine = engine(body)
        val client = ApiClient(engine, languageTags = { listOf("en") }) { null }

        val result = PlantaludumQuizRemoteDataSource(client).getFeed(page = 0, size = 20)

        val request = engine.requestHistory.single()
        assertEquals("/api/v1/feed", request.url.encodedPath)
        assertEquals("0", request.url.parameters["page"])
        assertEquals("20", request.url.parameters["size"])
        assertEquals("true", request.url.parameters["includeTaxon"])
        assertEquals("true", request.url.parameters["includeTaxonPreview"])
        assertEquals("true", request.url.parameters["includeAuthor"])
        assertTrue(result is Result.Success)
        assertEquals(listOf("q1"), result.data.items.map { it.id })
        client.close()
    }

    @Test
    fun nonQuizFeedItemsAreIgnored() = runTest {
        val body = """
            {"items":[
              {"type":"QUIZ","quiz":$QUIZ_JSON},
              {"type":"SPECIES"}
            ],"page":0,"size":20,"totalElements":2,"totalPages":1}
        """
        val engine = engine(body)
        val client = ApiClient(engine, languageTags = { listOf("en") }) { null }

        val page = (PlantaludumQuizRemoteDataSource(client).getFeed(0, 20) as Result.Success).data

        assertEquals(listOf("q1"), page.items.map { it.id }, "only quiz items are mapped")
        assertEquals(2, page.totalElements, "the server envelope is relayed as-is")
        assertEquals(1, page.totalPages)
        client.close()
    }

    @Test
    fun aServerFailureIsReturnedAsAnError() = runTest {
        val engine = engine("""{"error":"boom"}""", HttpStatusCode.InternalServerError)
        val client = ApiClient(engine, languageTags = { listOf("en") }) { null }

        val result = PlantaludumQuizRemoteDataSource(client).getFeed(0, 20)

        assertTrue(result is Result.Error)
        assertEquals(DataError.Remote.SERVER, result.error)
        client.close()
    }
}
