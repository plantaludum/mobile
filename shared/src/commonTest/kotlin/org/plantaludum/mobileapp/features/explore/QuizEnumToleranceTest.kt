package org.plantaludum.mobileapp.features.explore

import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import io.ktor.utils.io.ByteReadChannel
import kotlinx.coroutines.test.runTest
import org.plantaludum.api.sdk.model.QuizDtoOut
import org.plantaludum.mobileapp.core.data.ApiClient
import org.plantaludum.mobileapp.core.domain.Result
import org.plantaludum.mobileapp.features.explore.data.mappers.toQuiz
import org.plantaludum.mobileapp.features.explore.data.network.PlantaludumQuizRemoteDataSource
import org.plantaludum.mobileapp.features.explore.data.network.PlantaludumQuizSearchRemoteDataSource
import org.plantaludum.mobileapp.features.explore.domain.QuizFilters
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The 0.3.0 SDK tolerates enum values it does not know by deserializing them as
 * `UNKNOWN_DEFAULT_OPEN_API`. These tests pin the mobile behaviour on that path.
 *
 * Semantic choice: a quiz whose origin or visibility is unknown is displayed exactly like any
 * other quiz. The card deliberately ignores `type`/`visibility` (no origin badge, no author),
 * so there is no branch to add and no user-visible degradation. A feed item of an
 * unknown kind follows the existing feed rule: it is kept only when it carries a quiz payload,
 * exactly like an unknown-to-us extra item kind (`SPECIES` today).
 */
class QuizEnumToleranceTest {

    private fun engine(body: String) = MockEngine {
        respond(
            content = ByteReadChannel(body),
            status = HttpStatusCode.OK,
            headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
        )
    }

    @Test
    fun anUnknownQuizOriginAndVisibilityStillMapToACard() = runTest {
        val body = """
            {
              "items": [{
                "id": "q1",
                "name": "Les fleurs des prés",
                "type": "FUTURE_ORIGIN",
                "visibility": "FUTURE_VISIBILITY",
                "species": [{"taxonId": "1", "observationIds": []}],
                "createdAt": "2026-03-01T10:00:00",
                "updatedAt": "2026-03-01T10:00:00"
              }],
              "page": 0, "size": 20, "totalElements": 1, "totalPages": 1
            }
        """
        val engine = engine(body)
        val client = ApiClient(engine, languageTags = { listOf("en") }) { null }

        val result = PlantaludumQuizSearchRemoteDataSource(client).searchQuizzes(
            name = "fleur",
            filters = QuizFilters.SearchDefault,
            authorId = null,
            page = 0,
            size = 20,
        )

        assertTrue(result is Result.Success)
        val dto = result.data.items.single()
        assertEquals(QuizDtoOut.Type.UNKNOWN_DEFAULT_OPEN_API, dto.type)
        assertEquals(QuizDtoOut.Visibility.UNKNOWN_DEFAULT_OPEN_API, dto.visibility)

        // Cards do not render origin/visibility: the unknown value is not a degraded card.
        val card = dto.toQuiz()
        assertEquals("q1", card.id)
        assertEquals("Les fleurs des prés", card.name)
        client.close()
    }

    @Test
    fun anUnknownFeedItemKindIsKeptOnlyWhenItCarriesAQuiz() = runTest {
        val body = """
            {
              "items": [
                {"type": "FUTURE_KIND", "quiz": {
                  "id": "q1",
                  "name": "Flore du printemps",
                  "type": "FUTURE_ORIGIN",
                  "visibility": "FUTURE_VISIBILITY",
                  "species": [{"taxonId": "1", "observationIds": []}],
                  "createdAt": "2026-03-01T10:00:00",
                  "updatedAt": "2026-03-01T10:00:00"
                }},
                {"type": "FUTURE_KIND_WITHOUT_PAYLOAD"}
              ],
              "page": 0, "size": 20, "totalElements": 2, "totalPages": 1
            }
        """
        val engine = engine(body)
        val client = ApiClient(engine, languageTags = { listOf("en") }) { null }

        val page = (PlantaludumQuizRemoteDataSource(client).getFeed(0, 20) as Result.Success).data

        assertEquals(listOf("q1"), page.items.map { it.id }, "a quiz payload is still mapped")
        assertEquals(2, page.totalElements, "the envelope is relayed as-is")
        client.close()
    }

    @Test
    fun anEditorialQuizWithoutANameMapsToAnOfficialCard() = runTest {
        val body = """
            {
              "items": [{
                "id": "q1",
                "name": "Les fleurs des prés",
                "type": "EDITORIAL",
                "visibility": "GLOBAL",
                "author": "438bc830-df5e-3c75-baad-be64b1f08d1e",
                "authorName": null,
                "species": [{"taxonId": "1", "observationIds": []}],
                "createdAt": "2026-03-01T10:00:00",
                "updatedAt": "2026-03-01T10:00:00"
              }],
              "page": 0, "size": 20, "totalElements": 1, "totalPages": 1
            }
        """
        val engine = engine(body)
        val client = ApiClient(engine, languageTags = { listOf("en") }) { null }

        val result = PlantaludumQuizSearchRemoteDataSource(client).searchQuizzes(
            name = null, filters = QuizFilters.SearchDefault, authorId = null, page = 0, size = 20,
        )

        val card = (result as Result.Success).data.items.single().toQuiz()
        assertEquals(true, card.isOfficial)
        assertEquals(null, card.authorName)
        client.close()
    }
}
