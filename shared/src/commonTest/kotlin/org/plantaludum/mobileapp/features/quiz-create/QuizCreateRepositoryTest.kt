package org.plantaludum.mobileapp.features.`quiz-create`

import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.HttpRequestData
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.OutgoingContent
import io.ktor.http.content.TextContent
import io.ktor.http.headersOf
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.long
import org.plantaludum.mobileapp.core.data.ApiClient
import org.plantaludum.mobileapp.core.domain.Result
import org.plantaludum.mobileapp.features.`my-quizzes`.FakeMyQuizzesRepository
import org.plantaludum.mobileapp.features.`quiz-create`.data.DefaultQuizCreateRepository
import org.plantaludum.mobileapp.features.`quiz-create`.domain.DraftSpecies
import org.plantaludum.mobileapp.features.`quiz-create`.domain.EditableQuiz
import org.plantaludum.mobileapp.features.`quiz-create`.domain.QuizCreateError
import org.plantaludum.mobileapp.features.`quiz-create`.domain.QuizVisibilityChoice
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse

private const val CREATED_BODY = """{
  "id": "new-quiz", "name": "Fleurs", "type": "USER_REGISTERED", "visibility": "PRIVATE", "author": "me",
  "species": [], "createdAt": "2026-12-11T10:00:00", "updatedAt": "2026-12-11T10:00:00"
}"""

private fun quizBody(visibility: String = "PRIVATE") = """{
  "id": "q1", "name": "Fleurs", "type": "USER_REGISTERED", "visibility": "$visibility", "author": "me",
  "species": [{"taxonId": "40", "observationIds": [7, 9]}, {"taxonId": "10", "observationIds": []}],
  "createdAt": "2026-12-11T10:00:00", "updatedAt": "2026-12-11T10:00:00"
}"""

private const val DETAIL_BODY = """{
  "id": "q1", "name": "Fleurs", "type": "USER_REGISTERED", "visibility": "PRIVATE", "createdAt": "2026-12-11T10:00:00",
  "species": [
    {"taxonId": "10", "observationsStatus": "UNAVAILABLE", "observations": []},
    {"taxonId": "40", "scientificName": "Bellis perennis L.", "vernacularName": "Pâquerette", "observationsStatus": "UNAVAILABLE", "observations": []}
  ]
}"""

class QuizCreateRepositoryTest {

    private val taxonIds = listOf("40", "10", "30", "20")

    private fun engine(status: HttpStatusCode, body: String = "{}", onRequest: (HttpRequestData) -> Unit = {}) = MockEngine { request ->
        onRequest(request)
        respond(body, status, headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()))
    }

    private val myQuizzes = FakeMyQuizzesRepository()

    private fun TestScope.repository(engine: MockEngine) = DefaultQuizCreateRepository(
        ApiClient(engine, languageTags = { listOf("en") }) { "token-1" },
        myQuizzes,
        appScope = this,
    )

    private fun OutgoingContent.json(): JsonObject = Json.parseToJsonElement((this as TextContent).text).jsonObject

    @Test
    fun thePostCarriesTheFormAndTheBearerAndReturnsTheNewId() = runTest {
        var request: HttpRequestData? = null
        val result = repository(engine(HttpStatusCode.Created, CREATED_BODY) { request = it })
            .create("Fleurs", QuizVisibilityChoice.Private, taxonIds)

        assertEquals(Result.Success("new-quiz"), result)
        val sent = request!!
        assertEquals(HttpMethod.Post, sent.method)
        assertEquals("/api/v1/quizzes", sent.url.encodedPath)
        assertEquals("Bearer token-1", sent.headers[HttpHeaders.Authorization])
        val body = sent.body.json()
        assertEquals("Fleurs", body["name"]!!.jsonPrimitive.content)
        assertEquals("PRIVATE", body["visibility"]!!.jsonPrimitive.content)
        val species = body["species"]!!.jsonArray.map { it.jsonObject }
        assertEquals(taxonIds, species.map { it["taxonId"]!!.jsonPrimitive.content })
        assertEquals(List(4) { 0 }, species.map { it["observationIds"]!!.jsonArray.size })
        assertFalse("author" in body || "type" in body)
    }

    @Test
    fun publicIsSentAsGlobal() = runTest {
        var visibility: String? = null
        repository(engine(HttpStatusCode.Created, CREATED_BODY) { visibility = it.body.json()["visibility"]!!.jsonPrimitive.content })
            .create("Fleurs", QuizVisibilityChoice.Public, taxonIds)

        assertEquals("GLOBAL", visibility)
    }

    @Test
    fun statusesMapToTypedErrors() = runTest {
        suspend fun errorFor(status: HttpStatusCode) =
            repository(engine(status)).create("Fleurs", QuizVisibilityChoice.Private, taxonIds)

        assertEquals(Result.Error(QuizCreateError.Validation), errorFor(HttpStatusCode.BadRequest))
        assertEquals(Result.Error(QuizCreateError.Auth), errorFor(HttpStatusCode.Unauthorized))
        assertEquals(Result.Error(QuizCreateError.Auth), errorFor(HttpStatusCode.Forbidden))
        assertEquals(Result.Error(QuizCreateError.Server), errorFor(HttpStatusCode.InternalServerError))
        assertEquals(Result.Error(QuizCreateError.Unknown), errorFor(HttpStatusCode.Conflict))
    }

    @Test
    fun theServerRefusalOfMoreThanTenSpeciesIsAValidationError() = runTest {
        val body = """{"code":"VALIDATION_ERROR","message":"A quiz must cover at most 10 species, got 11"}"""
        val result = repository(engine(HttpStatusCode.BadRequest, body))
            .create("Onze", QuizVisibilityChoice.Private, (1..11).map { "$it" })

        assertEquals(Result.Error(QuizCreateError.Validation), result)
    }

    @Test
    fun aNetworkFailureIsReportedAsNetwork() = runTest {
        val failing = MockEngine { throw IllegalStateException("offline") }

        assertEquals(Result.Error(QuizCreateError.Network), repository(failing).create("Fleurs", QuizVisibilityChoice.Private, taxonIds))
    }

    @Test
    fun aCancellationIsNotSwallowed() = runTest {
        val cancelled = MockEngine { throw CancellationException("left the screen") }

        assertFailsWith<CancellationException> {
            repository(cancelled).create("Fleurs", QuizVisibilityChoice.Private, taxonIds)
        }
    }

    // --- Edit ---

    private fun readEngine(
        quiz: Pair<HttpStatusCode, String> = HttpStatusCode.OK to quizBody(),
        detail: Pair<HttpStatusCode, String> = HttpStatusCode.OK to DETAIL_BODY,
    ) = MockEngine { request ->
        val (status, body) = if (request.url.encodedPath.endsWith("/detail")) detail else quiz
        respond(body, status, headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()))
    }

    @Test
    fun theQuizToEditMergesTheTwoReadsInTheOrderOfTheQuiz() = runTest {
        val expected = EditableQuiz(
            name = "Fleurs",
            visibility = QuizVisibilityChoice.Private,
            species = listOf(
                DraftSpecies("40", "Pâquerette", "Bellis perennis L.", observationIds = listOf(7, 9)),
                // The detail gives no name for this species.
                DraftSpecies("10", null, "10"),
            ),
        )

        assertEquals(Result.Success(expected), repository(readEngine()).load("q1"))
    }

    @Test
    fun aVisibilityThatTheFormDoesNotOfferIsReportedAsNeither() = runTest {
        suspend fun visibility(value: String) =
            (repository(readEngine(quiz = HttpStatusCode.OK to quizBody(value))).load("q1") as Result.Success).data.visibility

        assertEquals(QuizVisibilityChoice.Public, visibility("GLOBAL"))
        assertEquals(null, visibility("UNLISTED"))
        assertEquals(null, visibility("FRIEND"))
        assertEquals(null, visibility("SOMETHING_NEW"))
    }

    @Test
    fun aQuizMissingFromEitherReadIsNotFound() = runTest {
        val gone = HttpStatusCode.NotFound to "{}"

        assertEquals(Result.Error(QuizCreateError.NotFound), repository(readEngine(quiz = gone)).load("q1"))
        assertEquals(Result.Error(QuizCreateError.NotFound), repository(readEngine(detail = gone)).load("q1"))
        assertEquals(Result.Error(QuizCreateError.Network), repository(MockEngine { throw IllegalStateException("offline") }).load("q1"))
    }

    private val edited = listOf(
        DraftSpecies("40", "Pâquerette", "Bellis perennis L.", observationIds = listOf(7, 9)),
        DraftSpecies("50", null, "Abies alba Mill."),
    )

    @Test
    fun anEditSendsThePinnedObservationsOfTheSpeciesThatStay() = runTest {
        var request: HttpRequestData? = null
        val result = repository(engine(HttpStatusCode.OK, quizBody()) { request = it })
            .update("q1", "Fleurs", QuizVisibilityChoice.Public, edited)

        assertEquals(Result.Success(Unit), result)
        val sent = request!!
        assertEquals(HttpMethod.Put, sent.method)
        assertEquals("/api/v1/quizzes/q1", sent.url.encodedPath)
        val body = sent.body.json()
        assertEquals("Fleurs", body["name"]!!.jsonPrimitive.content)
        assertEquals("GLOBAL", body["visibility"]!!.jsonPrimitive.content)
        val species = body["species"]!!.jsonArray.map { it.jsonObject }
        assertEquals(listOf("40", "50"), species.map { it["taxonId"]!!.jsonPrimitive.content })
        assertEquals(listOf(listOf(7L, 9L), emptyList()), species.map { one -> one["observationIds"]!!.jsonArray.map { it.jsonPrimitive.long } })
    }

    @Test
    fun theStatusesOfAnEditMapToTypedErrorsAndNoneRefreshesTheProfileSection() = runTest {
        suspend fun errorFor(status: HttpStatusCode) = repository(engine(status)).update("q1", "Fleurs", QuizVisibilityChoice.Private, edited)

        assertEquals(Result.Error(QuizCreateError.Validation), errorFor(HttpStatusCode.BadRequest))
        assertEquals(Result.Error(QuizCreateError.Auth), errorFor(HttpStatusCode.Unauthorized))
        assertEquals(Result.Error(QuizCreateError.Auth), errorFor(HttpStatusCode.Forbidden))
        assertEquals(Result.Error(QuizCreateError.NotFound), errorFor(HttpStatusCode.NotFound))
        assertEquals(Result.Error(QuizCreateError.Server), errorFor(HttpStatusCode.InternalServerError))
        advanceUntilIdle()
        assertEquals(0, myQuizzes.refreshCalls)
    }

    @Test
    fun anEditDoesNotWaitForTheProfileSectionThatItRefreshes() = runTest {
        val gate = CompletableDeferred<Unit>()
        myQuizzes.onRefresh = { gate.await(); Result.Success(Unit) }

        assertEquals(Result.Success(Unit), repository(engine(HttpStatusCode.OK, quizBody())).update("q1", "Fleurs", QuizVisibilityChoice.Private, edited))
        advanceUntilIdle()

        assertEquals(1, myQuizzes.refreshCalls)
        gate.complete(Unit)
    }
}
