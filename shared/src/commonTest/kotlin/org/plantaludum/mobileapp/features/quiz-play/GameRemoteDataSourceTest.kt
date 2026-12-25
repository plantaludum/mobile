package org.plantaludum.mobileapp.features.`quiz-play`

import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.toByteArray
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.plantaludum.mobileapp.core.data.ApiClient
import org.plantaludum.mobileapp.core.domain.DataError
import org.plantaludum.mobileapp.core.domain.Result
import org.plantaludum.mobileapp.features.`quiz-play`.data.network.GameHistoryStatus
import org.plantaludum.mobileapp.features.`quiz-play`.data.network.PlantaludumGameRemoteDataSource
import org.plantaludum.mobileapp.features.`quiz-play`.data.network.RecordOutcome
import org.plantaludum.mobileapp.features.`quiz-play`.data.network.toRecordDtoOrNull
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class GameRemoteDataSourceTest {

    private val game = completedRow("0b7e7d5e-7a4b-4c58-9f5e-1d2c3b4a5f60", played = listOf(Played.WRONG, Played.SKIPPED) + List(6) { Played.RIGHT })
        .toRecordDtoOrNull()!!

    private fun engine(status: HttpStatusCode, body: String = "{}") = MockEngine {
        respond(body, status, headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()))
    }

    private fun source(engine: MockEngine) = PlantaludumGameRemoteDataSource(ApiClient(engine, languageTags = { listOf("en") }) { "token" })

    @Test
    fun everyStatusOfTheServerMapsToAnOutcomeOfTheQueue() = runTest {
        val expected = mapOf(
            HttpStatusCode.Created to RecordOutcome.RECORDED,
            HttpStatusCode.OK to RecordOutcome.RECORDED,
            HttpStatusCode.BadRequest to RecordOutcome.REFUSED,
            HttpStatusCode.NotFound to RecordOutcome.REFUSED,
            HttpStatusCode.Conflict to RecordOutcome.REFUSED,
            HttpStatusCode.Unauthorized to RecordOutcome.UNREACHABLE,
            HttpStatusCode.Forbidden to RecordOutcome.UNREACHABLE,
            HttpStatusCode.TooManyRequests to RecordOutcome.UNREACHABLE,
            HttpStatusCode.InternalServerError to RecordOutcome.FAILED,
            HttpStatusCode.ServiceUnavailable to RecordOutcome.FAILED,
            HttpStatusCode.RequestTimeout to RecordOutcome.FAILED,
        )
        expected.forEach { (status, outcome) ->
            assertEquals(outcome, source(engine(status)).record(game), "record $status")
        }
    }

    @Test
    fun aNetworkFailureStopsTheQueue() = runTest {
        val offline = MockEngine { throw IllegalStateException("offline") }
        assertEquals(RecordOutcome.UNREACHABLE, source(offline).record(game))
    }

    @Test
    fun theGameIsPostedWithEveryValueThatTheApiRequires() = runTest {
        val engine = engine(HttpStatusCode.Created)

        source(engine).record(game)

        val request = engine.requestHistory.single()
        assertEquals(HttpMethod.Post, request.method)
        assertEquals("/api/v1/quiz-games", request.url.encodedPath)
        val body = Json.parseToJsonElement(request.body.toByteArray().decodeToString()).jsonObject
        assertEquals(game.id, body.getValue("id").jsonPrimitive.content)
        assertEquals("COMPLETED", body.getValue("status").jsonPrimitive.content)
        assertEquals("1970-01-01T00:00:01Z", body.getValue("startedAt").jsonPrimitive.content)
        assertEquals("1970-01-01T00:00:02Z", body.getValue("finishedAt").jsonPrimitive.content)
        // The API refuses the generated default of the level and of the names, so both must be written.
        val settings = body.getValue("settings").jsonObject
        assertEquals("INTERMEDIATE", settings.getValue("level").jsonPrimitive.content)
        assertEquals("BOTH", settings.getValue("names").jsonPrimitive.content)
        assertEquals(4, settings.getValue("plantCount").jsonPrimitive.content.toInt())
        val (wrong, skipped) = body.getValue("errors").jsonArray.map { it.jsonObject }
        assertEquals("WRONG_ANSWER", wrong.getValue("reason").jsonPrimitive.content)
        assertEquals(game.errors[0].answeredTaxonId, wrong.getValue("answeredTaxonId").jsonPrimitive.content)
        assertEquals("SKIPPED", skipped.getValue("reason").jsonPrimitive.content)
        // The API refuses an answered taxon on a skipped question.
        assertEquals(JsonNull, skipped["answeredTaxonId"] ?: JsonNull)
    }

    @Test
    fun theHistoryIsAskedByPageAndDecoded() = runTest {
        val engine = engine(
            HttpStatusCode.OK,
            """
            {"items":[{"id":"g1","userId":"u1","quizId":"q1","status":"COMPLETED",
            "settings":{"level":"EXPERT","plantCount":10,"photosPerQuestion":1,"names":"SCIENTIFIC","timeLimitSeconds":20},
            "questionCount":16,"rightAnswerCount":13,"durationSeconds":240,"startedAt":"2026-07-06T19:56:00Z",
            "finishedAt":"2026-07-06T20:00:00Z","errors":[],"quizName":null,"quizPhoto":null}],
            "page":2,"size":100,"totalElements":201,"totalPages":3}
            """.trimIndent(),
        )

        val page = (source(engine).history(page = 2, size = 100, status = null) as Result.Success).data

        val url = engine.requestHistory.single().url
        assertEquals("/api/v1/quiz-games", url.encodedPath)
        assertEquals("2", url.parameters["page"])
        assertEquals("100", url.parameters["size"])
        assertEquals(null, url.parameters["quizId"])
        assertEquals(null, url.parameters["status"])
        assertEquals(3, page.totalPages)
        assertEquals(null, page.items.single().quizName)
        assertEquals("2026-07-06T20:00:00Z", page.items.single().finishedAt)
    }

    @Test
    fun theStatusOfTheHistoryIsSentByItsName() = runTest {
        val engine = engine(HttpStatusCode.OK, """{"items":[],"page":0,"size":3,"totalElements":0,"totalPages":0}""")

        source(engine).history(page = 0, size = 3, status = GameHistoryStatus.COMPLETED)

        val url = engine.requestHistory.single().url
        assertEquals("COMPLETED", url.parameters["status"])
        assertEquals("3", url.parameters["size"])
    }

    @Test
    fun aHistoryThatCannotBeReadIsAnError() = runTest {
        assertEquals(
            Result.Error(DataError.Remote.NO_INTERNET),
            source(MockEngine { throw IllegalStateException("offline") }).history(0, 100, status = null),
        )
        assertIs<Result.Error<*>>(source(engine(HttpStatusCode.Unauthorized)).history(0, 100, status = null))
        assertEquals(Result.Error(DataError.Remote.SERVER), source(engine(HttpStatusCode.InternalServerError)).history(0, 100, status = null))
    }
}
