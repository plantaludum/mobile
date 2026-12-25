package org.plantaludum.mobileapp.core.data

import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import io.ktor.utils.io.ByteReadChannel
import kotlinx.coroutines.test.runTest
import org.plantaludum.mobileapp.config.BuildKonfig
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * Guards the two things that broke a manual validation and looked like a
 * client bug: the request URL actually built by the SDK, and whether the bearer
 * token is attached on the first attempt (no 401 round-trip).
 */
class ApiClientTest {

    private val searchEnvelope =
        """{"items":[],"page":0,"size":20,"totalElements":0,"totalPages":0}"""

    private fun engine(body: String = searchEnvelope, status: HttpStatusCode = HttpStatusCode.OK) =
        MockEngine {
            respond(
                content = ByteReadChannel(body),
                status = status,
                headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
            )
        }

    @Test
    fun searchTargetsOneApiV1PrefixUnderTheConfiguredBaseUrl() = runTest {
        val engine = engine()
        val client = ApiClient(engine, languageTags = { listOf("en") }) { "test-token" }

        val response = client.quizzes.searchQuizzes(
            page = 0,
            size = 20,
            includeTaxonPreview = true,
            includeTaxon = true,
        )

        val request = engine.requestHistory.single()
        assertEquals(
            "${BuildKonfig.API_BASE_URL.trimEnd('/')}/api/v1/quizzes/search",
            request.url.toString().substringBefore('?'),
        )
        // A doubled prefix (`/api/v1/api/v1/...`) or a missing one both land here.
        assertEquals("/api/v1/quizzes/search", request.url.encodedPath)
        assertEquals("0", request.url.parameters["page"])
        assertEquals("20", request.url.parameters["size"])
        assertEquals("true", request.url.parameters["includeTaxon"])
        assertTrue(response.success)
        assertEquals(0, response.body().totalPages)
        client.close()
    }

    @Test
    fun bearerTokenIsSentOnTheFirstRequest() = runTest {
        val engine = engine()
        val client = ApiClient(engine, languageTags = { listOf("en") }) { "test-token" }

        client.users.getUserInfo()

        assertEquals(
            "Bearer test-token",
            engine.requestHistory.single().headers[HttpHeaders.Authorization],
        )
        client.close()
    }

    @Test
    fun noTokenMeansNoAuthorizationHeader() = runTest {
        val engine = engine()
        val client = ApiClient(engine, languageTags = { listOf("en") }) { null }

        client.quizzes.searchQuizzes()

        assertNull(engine.requestHistory.single().headers[HttpHeaders.Authorization])
        client.close()
    }

    @Test
    fun aRoutingErrorIsReportedAsAnHttpFailureWithoutParsingIt() = runTest {
        // Body returned by the local process that answers on 127.0.0.1:8080 when the API
        // is not the one listening there (see phase3-validation-fixes.md).
        val engine = engine(
            body = """{"error":{"type":"routing_unknown","message":"no route for GET /api/v1/quizzes/search"}}""",
            status = HttpStatusCode.NotFound,
        )
        val client = ApiClient(engine, languageTags = { listOf("en") }) { null }

        val response = client.users.getUserInfo()

        assertEquals(404, response.status)
        assertEquals(false, response.success)
        client.close()
    }
}
