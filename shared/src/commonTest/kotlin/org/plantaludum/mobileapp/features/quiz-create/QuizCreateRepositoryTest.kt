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
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.long
import org.plantaludum.mobileapp.core.data.ApiClient
import org.plantaludum.mobileapp.core.domain.Result
import org.plantaludum.mobileapp.features.`quiz-create`.data.DefaultQuizCreateRepository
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

class QuizCreateRepositoryTest {

    private val taxonIds = listOf("40", "10", "30", "20")

    private fun engine(status: HttpStatusCode, body: String = "{}", onRequest: (HttpRequestData) -> Unit = {}) = MockEngine { request ->
        onRequest(request)
        respond(body, status, headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()))
    }

    private fun repository(engine: MockEngine) = DefaultQuizCreateRepository(ApiClient(engine, languageTags = { listOf("en") }) { "token-1" })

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
}
