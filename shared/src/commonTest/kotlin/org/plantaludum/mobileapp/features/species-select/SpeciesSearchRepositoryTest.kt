package org.plantaludum.mobileapp.features.`species-select`

import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.HttpRequestData
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import org.plantaludum.mobileapp.core.data.ApiClient
import org.plantaludum.mobileapp.core.domain.Result
import org.plantaludum.mobileapp.features.`species-select`.data.DefaultSpeciesSearchRepository
import org.plantaludum.mobileapp.features.`species-select`.domain.MediaUi
import org.plantaludum.mobileapp.features.`species-select`.domain.SpeciesPage
import org.plantaludum.mobileapp.features.`species-select`.domain.SpeciesSearchError
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

private fun media(n: Int) = """{"url":"https://example.org/$n.jpg","type":"StillImage","attributionText":"Alex $n — CC_BY","licenseType":"CC_BY","allowsReuse":true}"""

private const val NO_CLASSIFICATION = """{"kingdom":null,"phylum":null,"clazz":null,"order":null,"family":null,"genus":null}"""

private val PAGE_BODY = """{
  "items": [
    {"id": 1, "scientificName": "Papaver dubium", "scientificNameFull": "Papaver dubium L.", "vernacularName": "Petit coquelicot",
     "classification": $NO_CLASSIFICATION, "previewMedia": ${media(1)}},
    {"id": 2, "scientificName": "Alcea rosea", "scientificNameFull": "", "vernacularName": null,
     "classification": $NO_CLASSIFICATION, "previewMedia": null}
  ],
  "page": 0, "size": 5, "totalElements": 7, "totalPages": 2
}"""

class SpeciesSearchRepositoryTest {

    private fun engine(status: HttpStatusCode, body: String = PAGE_BODY, onRequest: (HttpRequestData) -> Unit = {}) = MockEngine { request ->
        onRequest(request)
        respond(body, status, headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()))
    }

    private fun repository(engine: MockEngine) = DefaultSpeciesSearchRepository(ApiClient(engine) { "token-1" })

    @Test
    fun theRequestCarriesTheTermThePageSizeAndTheExcludedIds() = runTest {
        var request: HttpRequestData? = null
        repository(engine(HttpStatusCode.OK) { request = it }).search("  coquelicot ", listOf(30L, 10L, 20L), page = 1)

        val sent = request!!
        assertEquals(HttpMethod.Get, sent.method)
        assertEquals("/api/v1/taxons/search", sent.url.encodedPath)
        assertEquals("Bearer token-1", sent.headers[HttpHeaders.Authorization])
        assertEquals("coquelicot", sent.url.parameters["q"])
        assertEquals("5", sent.url.parameters["size"])
        assertEquals("1", sent.url.parameters["page"])
        // The generator may repeat the parameter or join it with commas: only the decoded set matters.
        val excluded = sent.url.parameters.getAll("excludeTaxonIds").orEmpty().flatMap { it.split(',') }.map { it.toLong() }.toSet()
        assertEquals(setOf(10L, 20L, 30L), excluded)
    }

    @Test
    fun noExclusionSendsNoExcludeParameter() = runTest {
        var request: HttpRequestData? = null
        repository(engine(HttpStatusCode.OK) { request = it }).search("coquelicot", emptyList(), page = 0)

        assertFalse(request!!.url.parameters.contains("excludeTaxonIds"))
    }

    @Test
    fun aPageMapsNamesThePhotoAndHasMore() = runTest {
        val page = (repository(engine(HttpStatusCode.OK)).search("pa", emptyList(), 0) as Result.Success<SpeciesPage>).data

        assertEquals(7L, page.totalElements)
        assertTrue(page.hasMore)
        val first = page.items[0]
        assertEquals("Papaver dubium L.", first.scientificNameFull)
        assertEquals("Petit coquelicot", first.displayName)
        assertEquals(MediaUi("https://example.org/1.jpg", "Alex 1 — CC_BY", "CC_BY"), first.photo)
        val second = page.items[1]
        assertNull(second.vernacularName)
        assertEquals("Alcea rosea", second.scientificNameFull)
        assertEquals("Alcea rosea", second.displayName)
        assertNull(second.photo)
    }

    @Test
    fun aResultWithoutThePreviewFieldHasNoPhoto() = runTest {
        val body = """{"items": [{"id": 3, "scientificName": "Bellis perennis", "scientificNameFull": "Bellis perennis L.",
            "classification": $NO_CLASSIFICATION}], "page": 0, "size": 5, "totalElements": 1, "totalPages": 1}"""
        val page = (repository(engine(HttpStatusCode.OK, body)).search("be", emptyList(), 0) as Result.Success<SpeciesPage>).data

        assertNull(page.items.single().photo)
    }

    @Test
    fun theLastPageHasNoMore() = runTest {
        val body = """{"items": [], "page": 1, "size": 5, "totalElements": 7, "totalPages": 2}"""
        val page = (repository(engine(HttpStatusCode.OK, body)).search("pa", emptyList(), 1) as Result.Success<SpeciesPage>).data

        assertFalse(page.hasMore)
    }

    @Test
    fun statusesMapToTypedErrors() = runTest {
        suspend fun errorFor(status: HttpStatusCode) =
            (repository(engine(status, "{}")).search("pa", emptyList(), 0) as Result.Error).error

        assertEquals(SpeciesSearchError.Validation, errorFor(HttpStatusCode.BadRequest))
        assertEquals(SpeciesSearchError.Auth, errorFor(HttpStatusCode.Unauthorized))
        assertEquals(SpeciesSearchError.Auth, errorFor(HttpStatusCode.Forbidden))
        assertEquals(SpeciesSearchError.Server, errorFor(HttpStatusCode.InternalServerError))
    }

    @Test
    fun aNetworkFailureIsNetwork() = runTest {
        val failing = MockEngine { throw IllegalStateException("offline") }

        val result = repository(failing).search("pa", emptyList(), 0)

        assertEquals(Result.Error(SpeciesSearchError.Network), result)
    }

    @Test
    fun aCancellationIsRethrown() = runTest {
        val cancelling = MockEngine { throw CancellationException("cancelled") }

        assertFailsWith<CancellationException> { repository(cancelling).search("pa", emptyList(), 0) }
    }
}
