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
import org.plantaludum.mobileapp.core.domain.Result
import org.plantaludum.mobileapp.features.explore.data.network.PlantaludumQuizSearchRemoteDataSource
import org.plantaludum.mobileapp.features.explore.domain.QuizFilters
import org.plantaludum.mobileapp.features.explore.domain.QuizOrigin
import org.plantaludum.mobileapp.features.explore.domain.QuizSort
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * Locks the query string built for every origin × sort combination, and proves the mobile side
 * reads the 0.3.0 contract: `type = EDITORIAL`, `POPULARITY`/`PLANT_COUNT`, and no `sort` at all
 * for relevance.
 */
class QuizSearchRemoteDataSourceTest {

    // An EDITORIAL quiz: only the 0.3.0 SDK can deserialize it (strict enum).
    private val body = """
        {
          "items": [{
            "id": "q1",
            "name": "Les fleurs des prés",
            "type": "EDITORIAL",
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

    private suspend fun query(
        filters: QuizFilters,
        authorId: String? = null,
        name: String? = null,
    ): MockEngine {
        val engine = engine()
        val client = ApiClient(engine, languageTags = { listOf("en") }) { null }
        val result = PlantaludumQuizSearchRemoteDataSource(client).searchQuizzes(
            name = name,
            filters = filters,
            authorId = authorId,
            page = 0,
            size = 20,
        )
        assertTrue(result is Result.Success, "the 0.3.0 payload (EDITORIAL) must deserialize")
        assertEquals(listOf("q1"), result.data.items.map { it.id })
        client.close()
        return engine
    }

    private fun params(engine: MockEngine) = engine.requestHistory.single().url

    @Test
    fun allOriginsSendNoTypeNorAuthor() = runTest {
        val url = params(query(QuizFilters.ExploreDefault))

        assertEquals("/api/v1/quizzes/search", url.encodedPath)
        assertNull(url.parameters["name"], "Explorer filtered views never send a term")
        assertNull(url.parameters["type"])
        assertNull(url.parameters["author"])
        assertEquals("0", url.parameters["page"])
        assertEquals("20", url.parameters["size"])
        assertEquals("true", url.parameters["includeTaxon"])
        assertEquals("true", url.parameters["includeTaxonPreview"])
        assertEquals("true", url.parameters["includeAuthor"])
    }

    @Test
    fun officialOriginMapsToTheEditorialType() = runTest {
        val url = params(query(QuizFilters.ExploreDefault.copy(origin = QuizOrigin.OFFICIAL)))

        assertEquals("EDITORIAL", url.parameters["type"])
        assertNull(url.parameters["author"])
    }

    @Test
    fun communityOriginMapsToUserRegisteredWithoutAuthor() = runTest {
        val url = params(query(QuizFilters.ExploreDefault.copy(origin = QuizOrigin.COMMUNITY)))

        assertEquals("USER_REGISTERED", url.parameters["type"])
        assertNull(url.parameters["author"], "only MINE narrows to the caller")
    }

    @Test
    fun mineSendsTheCallersAuthorWithTheCommunityType() = runTest {
        val url = params(
            query(
                filters = QuizFilters.ExploreDefault.copy(origin = QuizOrigin.MINE),
                authorId = "subject-1",
            )
        )

        assertEquals("USER_REGISTERED", url.parameters["type"])
        assertEquals("subject-1", url.parameters["author"])
    }

    @Test
    fun newestSortsByCreationDateDescending() = runTest {
        val url = params(query(QuizFilters.ExploreDefault))

        assertEquals("CREATED_AT", url.parameters["sort"])
        assertEquals("DESC", url.parameters["direction"])
    }

    @Test
    fun popularSortsByPopularity() = runTest {
        val url = params(query(QuizFilters.ExploreDefault.copy(sort = QuizSort.POPULAR)))

        assertEquals("POPULARITY", url.parameters["sort"])
        assertEquals("DESC", url.parameters["direction"])
    }

    @Test
    fun plantCountSortsByDistinctSpecies() = runTest {
        val url = params(query(QuizFilters.ExploreDefault.copy(sort = QuizSort.PLANT_COUNT)))

        assertEquals("PLANT_COUNT", url.parameters["sort"])
        assertEquals("DESC", url.parameters["direction"])
    }

    @Test
    fun relevanceSendsNoSortAtAll() = runTest {
        val url = params(query(QuizFilters.SearchDefault, name = "pres fleur"))

        assertEquals("pres fleur", url.parameters["name"])
        assertNull(url.parameters["sort"], "0.3.0 has no sort default: relevance comes from the server")
        assertEquals("DESC", url.parameters["direction"], "direction alone is ignored by the server")
    }

    private suspend fun ofAuthor(visibility: String?, communityOnly: Boolean = false): MockEngine {
        val engine = engine()
        val client = ApiClient(engine, languageTags = { listOf("en") }) { null }
        val result = PlantaludumQuizSearchRemoteDataSource(client)
            .quizzesOfAuthor("subject-1", visibility, page = 2, size = 10, communityOnly = communityOnly)
        assertTrue(result is Result.Success)
        assertEquals(1, result.data.totalElements)
        client.close()
        return engine
    }

    @Test
    fun theCommunityQuizzesOfAnAuthorAreAskedWithTheTypeAndStillWithoutTermNorSort() = runTest {
        val url = params(ofAuthor(visibility = "GLOBAL", communityOnly = true))

        assertEquals("subject-1", url.parameters["author"])
        assertEquals("GLOBAL", url.parameters["visibility"])
        assertEquals("USER_REGISTERED", url.parameters["type"])
        listOf("name", "sort").forEach { assertNull(url.parameters[it], it) }
    }

    @Test
    fun theQuizzesOfAnAuthorAreAskedWithoutTermSortTypeNorVisibility() = runTest {
        val url = params(ofAuthor(visibility = null))

        assertEquals("/api/v1/quizzes/search", url.encodedPath)
        assertEquals("subject-1", url.parameters["author"])
        assertEquals("2", url.parameters["page"])
        assertEquals("10", url.parameters["size"])
        // Without a term nor a sort, the server orders by creation date, latest first.
        listOf("name", "sort", "type", "visibility").forEach { assertNull(url.parameters[it], it) }
        // The photo of a quiz is the preview of one of its plants.
        assertEquals("true", url.parameters["includeTaxon"])
        assertEquals("true", url.parameters["includeTaxonPreview"])
    }

    @Test
    fun aVisibilityNarrowsTheQuizzesOfAnAuthor() = runTest {
        assertEquals("PRIVATE", params(ofAuthor(visibility = "PRIVATE")).parameters["visibility"])
    }
}
