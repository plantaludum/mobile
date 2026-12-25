package org.plantaludum.mobileapp.features.credits

import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.respondError
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import io.ktor.utils.io.ByteReadChannel
import kotlinx.coroutines.test.runTest
import kotlinx.io.IOException
import org.plantaludum.mobileapp.core.data.ApiClient
import org.plantaludum.mobileapp.core.domain.DataError
import org.plantaludum.mobileapp.core.domain.Result
import org.plantaludum.mobileapp.features.credits.data.DefaultPhotoSourcesRepository
import org.plantaludum.mobileapp.features.credits.data.PlantaludumPhotoSourcesRemoteDataSource
import org.plantaludum.mobileapp.features.credits.domain.PhotoSource
import org.plantaludum.mobileapp.features.credits.domain.PhotoSourcePage
import kotlin.test.Test
import kotlin.test.assertEquals

/** The repository over the generated client: the request it sends and what it makes of each answer. */
class PhotoSourcesRepositoryTest {

    private val json = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString())

    private val page = """
        {
          "items": [
            {
              "datasetKey": "$INATURALIST_KEY",
              "title": "iNaturalist Research-grade Observations",
              "publisher": "iNaturalist.org",
              "doi": "10.15468/ab3s5x",
              "licenseType": "CC_BY_NC",
              "citation": "iNaturalist contributors (2026). Accessed via GBIF.org on 2026-12-25.",
              "url": "$INATURALIST_URL"
            },
            {"datasetKey": "never-read", "url": "https://www.gbif.org/dataset/never-read"}
          ],
          "page": 1,
          "size": 50,
          "totalElements": 52,
          "totalPages": 2
        }
    """

    private suspend fun pageFrom(engine: MockEngine, page: Int = 0): Result<PhotoSourcePage, DataError.Remote> {
        val client = ApiClient(engine, languageTags = { listOf("en") }) { null }
        return DefaultPhotoSourcesRepository(PlantaludumPhotoSourcesRemoteDataSource(client)).page(page).also { client.close() }
    }

    @Test
    fun aPageIsAskedBy50WithoutATokenAndGivesItsSourcesAndTheNumberOfPages() = runTest {
        val engine = MockEngine { respond(ByteReadChannel(page), HttpStatusCode.OK, json) }

        val result = pageFrom(engine, page = 1)

        val request = engine.requestHistory.single()
        assertEquals("/api/v1/observations/photo-sources", request.url.encodedPath)
        assertEquals("1" to "50", request.url.parameters["page"] to request.url.parameters["size"])
        assertEquals(null, request.headers[HttpHeaders.Authorization])
        assertEquals(
            Result.Success(PhotoSourcePage(listOf(inaturalist, unreadSource("never-read")), totalPages = 2)),
            result,
        )
    }

    @Test
    fun aSourceWithItsKeyOnlyHasNoTitleNoPublisherAndNoLicence() = runTest {
        val engine = MockEngine {
            respond(
                ByteReadChannel("""{"items":[{"datasetKey":"k","title":" ","publisher":"","licenseType":"","url":"https://www.gbif.org/dataset/k"}],"page":0,"size":50,"totalElements":1,"totalPages":1}"""),
                HttpStatusCode.OK,
                json,
            )
        }

        val result = pageFrom(engine)

        assertEquals(Result.Success(PhotoSourcePage(listOf(PhotoSource("k", null, null, null, "https://www.gbif.org/dataset/k")), 1)), result)
    }

    @Test
    fun aRequestWithoutAnswerIsAMissingConnection() = runTest {
        val result = pageFrom(MockEngine { throw IOException("unreachable") })

        assertEquals(Result.Error(DataError.Remote.NO_INTERNET), result)
    }

    @Test
    fun tooManyRequestsAndAServerFailureAreErrorsOfTheServer() = runTest {
        val refused = pageFrom(MockEngine { respondError(HttpStatusCode.TooManyRequests, headers = headersOf(HttpHeaders.RetryAfter, "12")) })
        val failed = pageFrom(MockEngine { respondError(HttpStatusCode.InternalServerError) })

        assertEquals(Result.Error(DataError.Remote.TOO_MANY_REQUESTS), refused)
        assertEquals(Result.Error(DataError.Remote.SERVER), failed)
    }
}
