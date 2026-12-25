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
import org.plantaludum.mobileapp.features.`species-select`.domain.PreviewStatus
import org.plantaludum.mobileapp.features.`species-select`.domain.SpeciesCandidate
import org.plantaludum.mobileapp.features.`species-select`.domain.SpeciesPreview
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
    {"id": "1", "scientificName": "Papaver dubium", "scientificNameFull": "Papaver dubium L.", "vernacularName": "Petit coquelicot",
     "classification": $NO_CLASSIFICATION, "previewMedia": ${media(1)}},
    {"id": "2", "scientificName": "Alcea rosea", "scientificNameFull": "", "vernacularName": null,
     "classification": $NO_CLASSIFICATION, "previewMedia": null}
  ],
  "page": 0, "size": 5, "totalElements": 7, "totalPages": 2
}"""

class SpeciesSearchRepositoryTest {

    private fun engine(status: HttpStatusCode, body: String = PAGE_BODY, onRequest: (HttpRequestData) -> Unit = {}) = MockEngine { request ->
        onRequest(request)
        respond(body, status, headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()))
    }

    private fun repository(engine: MockEngine) = DefaultSpeciesSearchRepository(ApiClient(engine, languageTags = { listOf("en") }) { "token-1" })

    @Test
    fun theRequestCarriesTheTermThePageSizeAndTheExcludedIds() = runTest {
        var request: HttpRequestData? = null
        repository(engine(HttpStatusCode.OK) { request = it }).search("  coquelicot ", listOf("30", "10", "20"), page = 1, includePreview = true)

        val sent = request!!
        assertEquals(HttpMethod.Get, sent.method)
        assertEquals("/api/v1/taxons/search", sent.url.encodedPath)
        assertEquals("Bearer token-1", sent.headers[HttpHeaders.Authorization])
        assertEquals("coquelicot", sent.url.parameters["q"])
        assertEquals("5", sent.url.parameters["size"])
        assertEquals("1", sent.url.parameters["page"])
        // The generator may repeat the parameter or join it with commas: only the decoded set matters.
        val excluded = sent.url.parameters.getAll("excludeTaxonIds").orEmpty().flatMap { it.split(',') }.toSet()
        assertEquals(setOf("10", "20", "30"), excluded)
    }

    @Test
    fun noExclusionSendsNoExcludeParameter() = runTest {
        var request: HttpRequestData? = null
        repository(engine(HttpStatusCode.OK) { request = it }).search("coquelicot", emptyList(), page = 0, includePreview = true)

        assertFalse(request!!.url.parameters.contains("excludeTaxonIds"))
    }

    @Test
    fun aPageMapsNamesThePhotoAndHasMore() = runTest {
        val page = (repository(engine(HttpStatusCode.OK)).search("pa", emptyList(), 0, includePreview = true) as Result.Success<SpeciesPage>).data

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
        val body = """{"items": [{"id": "3", "scientificName": "Bellis perennis", "scientificNameFull": "Bellis perennis L.",
            "classification": $NO_CLASSIFICATION}], "page": 0, "size": 5, "totalElements": 1, "totalPages": 1}"""
        val page = (repository(engine(HttpStatusCode.OK, body)).search("be", emptyList(), 0, includePreview = true) as Result.Success<SpeciesPage>).data

        assertNull(page.items.single().photo)
    }

    @Test
    fun includePreviewIsAlwaysSent() = runTest {
        val sent = mutableListOf<String?>()
        val repository = repository(engine(HttpStatusCode.OK) { sent += it.url.parameters["includePreview"] })

        repository.search("pa", emptyList(), 0, includePreview = true)
        repository.search("pa", emptyList(), 0, includePreview = false)

        assertEquals(listOf<String?>("true", "false"), sent)
    }

    @Test
    fun thePreviewStatusOfAPageIsMappedAndAnUnknownOneMeansNoPhoto() = runTest {
        val items = listOf("READY", "PENDING", "UNAVAILABLE", "LATER_VALUE").mapIndexed { index, status ->
            """{"id": "$index", "scientificName": "S", "scientificNameFull": "S L.",
                "classification": $NO_CLASSIFICATION, "previewStatus": "$status"}"""
        }
        val body = """{"items": $items, "page": 0, "size": 5, "totalElements": 4, "totalPages": 1}"""

        val page = (repository(engine(HttpStatusCode.OK, body)).search("pa", emptyList(), 0, includePreview = true)
            as Result.Success<SpeciesPage>).data

        assertEquals(
            listOf(PreviewStatus.READY, PreviewStatus.PENDING, PreviewStatus.UNAVAILABLE, PreviewStatus.UNAVAILABLE),
            page.items.map { it.previewStatus },
        )
    }

    @Test
    fun previewsAskForTheGivenIdsAndMapTheAnswer() = runTest {
        val body = """[{"taxonId": "1", "previewStatus": "READY", "previewMedia": ${media(1)}},
            {"taxonId": "2", "previewStatus": "PENDING"}]"""
        var request: HttpRequestData? = null

        val result = repository(engine(HttpStatusCode.OK, body) { request = it }).previews(listOf("1", "2"))

        assertEquals("/api/v1/observations/taxa/previews", request!!.url.encodedPath)
        assertEquals(listOf("1", "2"), request!!.url.parameters.getAll("taxonIds"))
        assertEquals(
            Result.Success(
                listOf(
                    SpeciesPreview("1", PreviewStatus.READY, MediaUi("https://example.org/1.jpg", "Alex 1 — CC_BY", "CC_BY")),
                    SpeciesPreview("2", PreviewStatus.PENDING, null),
                ),
            ),
            result,
        )
    }

    @Test
    fun previewErrorsAreTyped() = runTest {
        val result = repository(engine(HttpStatusCode.Unauthorized, "{}")).previews(listOf("1"))

        assertEquals(Result.Error(SpeciesSearchError.Auth), result)
    }

    @Test
    fun theLastPageHasNoMore() = runTest {
        val body = """{"items": [], "page": 1, "size": 5, "totalElements": 7, "totalPages": 2}"""
        val page = (repository(engine(HttpStatusCode.OK, body)).search("pa", emptyList(), 1, includePreview = true) as Result.Success<SpeciesPage>).data

        assertFalse(page.hasMore)
    }

    @Test
    fun statusesMapToTypedErrors() = runTest {
        suspend fun errorFor(status: HttpStatusCode) =
            (repository(engine(status, "{}")).search("pa", emptyList(), 0, includePreview = true) as Result.Error).error

        assertEquals(SpeciesSearchError.Validation, errorFor(HttpStatusCode.BadRequest))
        assertEquals(SpeciesSearchError.Auth, errorFor(HttpStatusCode.Unauthorized))
        assertEquals(SpeciesSearchError.Auth, errorFor(HttpStatusCode.Forbidden))
        assertEquals(SpeciesSearchError.Server, errorFor(HttpStatusCode.InternalServerError))
    }

    @Test
    fun theNameTheServerSentIsShownWhateverItsLanguage() {
        fun displayName(vernacular: String?) = SpeciesCandidate("1", "Bellis perennis L.", vernacular, photo = null).displayName

        assertEquals("Bellis perennis L.", displayName(null))
        assertEquals("Bellis perennis L.", displayName("  "))
        // An English fallback on a German device is shown as sent.
        assertEquals("Daisy", displayName("Daisy"))
    }

    @Test
    fun aNetworkFailureIsNetwork() = runTest {
        val failing = MockEngine { throw IllegalStateException("offline") }

        val result = repository(failing).search("pa", emptyList(), 0, includePreview = true)

        assertEquals(Result.Error(SpeciesSearchError.Network), result)
    }

    @Test
    fun aCancellationIsRethrown() = runTest {
        val cancelling = MockEngine { throw CancellationException("cancelled") }

        assertFailsWith<CancellationException> { repository(cancelling).search("pa", emptyList(), 0, includePreview = true) }
    }
}
