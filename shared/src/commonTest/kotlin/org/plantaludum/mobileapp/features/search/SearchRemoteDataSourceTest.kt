package org.plantaludum.mobileapp.features.search

import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import io.ktor.utils.io.ByteReadChannel
import kotlinx.coroutines.test.runTest
import org.plantaludum.mobileapp.core.data.ApiClient
import org.plantaludum.mobileapp.core.domain.Result
import org.plantaludum.mobileapp.features.explore.data.network.PlantaludumQuizSearchRemoteDataSource
import org.plantaludum.mobileapp.features.explore.domain.QuizFilters
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Guards the endpoint the search actually consumes (`GET /api/v1/quizzes/search` with the
 * `name` filter) and that the term reaches the query string.
 */
class SearchRemoteDataSourceTest {

    private val body = """
        {
          "items": [{
            "id": "q1",
            "name": "Les fleurs des prés",
            "type": "USER_REGISTERED",
            "visibility": "GLOBAL",
            "species": [{"taxonId": "1", "observationIds": []}],
            "createdAt": "2026-03-01T10:00:00",
            "updatedAt": "2026-03-01T10:00:00"
          }],
          "page": 0,
          "size": 20,
          "totalElements": 1,
          "totalPages": 1
        }
    """

    private fun engine() = MockEngine {
        respond(
            content = ByteReadChannel(body),
            status = HttpStatusCode.OK,
            headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
        )
    }

    @Test
    fun searchTargetsTheQuizSearchEndpointWithTheTermAsName() = runTest {
        val engine = engine()
        val client = ApiClient(engine, languageTags = { listOf("en") }) { null }

        val result = PlantaludumQuizSearchRemoteDataSource(client).searchQuizzes(
            name = "pres",
            filters = QuizFilters.SearchDefault,
            authorId = null,
            page = 0,
            size = 20,
        )

        val request = engine.requestHistory.single()
        assertEquals("/api/v1/quizzes/search", request.url.encodedPath)
        assertEquals("pres", request.url.parameters["name"])
        assertEquals("0", request.url.parameters["page"])
        assertEquals("20", request.url.parameters["size"])
        assertEquals("true", request.url.parameters["includeTaxon"])
        assertEquals("true", request.url.parameters["includeTaxonPreview"])
        assertTrue(result is Result.Success)
        assertEquals(listOf("q1"), result.data.items.map { it.id })
        client.close()
    }
}
