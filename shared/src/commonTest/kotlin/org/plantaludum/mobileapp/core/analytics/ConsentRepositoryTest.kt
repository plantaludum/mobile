package org.plantaludum.mobileapp.core.analytics

import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.toByteArray
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import org.plantaludum.mobileapp.core.data.ApiClient
import org.plantaludum.mobileapp.core.domain.DataError
import org.plantaludum.mobileapp.core.domain.Result
import kotlin.test.Test
import kotlin.test.assertEquals

class ConsentRepositoryTest {

    private fun engine(status: HttpStatusCode, body: String = "{}") = MockEngine {
        respond(body, status, headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()))
    }

    private fun repository(engine: MockEngine) = ApiConsentRepository(ApiClient(engine, languageTags = { listOf("en") }) { "token" })

    private fun body(status: String, answeredAt: String? = "2026-12-23T10:00:00Z") =
        """{"status":"$status","answeredAt":${answeredAt?.let { "\"$it\"" }}}"""

    @Test
    fun eachStatusOfTheAccountIsRead() = runTest {
        val expected = mapOf(
            body("ACCEPTED") to AccountConsent.Accepted,
            body("REFUSED") to AccountConsent.Refused,
            body("NOT_ANSWERED", answeredAt = null) to AccountConsent.NotAnswered,
        )
        expected.forEach { (json, consent) ->
            val engine = engine(HttpStatusCode.OK, json)

            assertEquals(Result.Success(consent), repository(engine).read(), json)

            val request = engine.requestHistory.single()
            assertEquals(HttpMethod.Get, request.method)
            assertEquals("/api/v1/usage-statistics-consent", request.url.encodedPath)
        }
    }

    @Test
    fun anAnswerIsSentAndTheStoredOneComesBack() = runTest {
        listOf(true to AccountConsent.Accepted, false to AccountConsent.Refused).forEach { (accepted, consent) ->
            val engine = engine(HttpStatusCode.OK, body(if (accepted) "ACCEPTED" else "REFUSED"))

            assertEquals(Result.Success(consent), repository(engine).record(accepted))

            val request = engine.requestHistory.single()
            assertEquals(HttpMethod.Put, request.method)
            assertEquals("/api/v1/usage-statistics-consent", request.url.encodedPath)
            assertEquals("""{"accepted":$accepted}""", request.body.toByteArray().decodeToString())
        }
    }

    @Test
    fun aStatusOfALaterVersionIsNotAnAnswer() = runTest {
        val read = repository(engine(HttpStatusCode.OK, body("PAUSED"))).read()

        assertEquals(Result.Error(DataError.Remote.SERIALIZATION), read)
    }

    @Test
    fun aRefusedTokenAndAServerErrorAreFailures() = runTest {
        val unauthorized = repository(engine(HttpStatusCode.Unauthorized))
        assertEquals(Result.Error(DataError.Remote.UNKNOWN), unauthorized.read())
        assertEquals(Result.Error(DataError.Remote.UNKNOWN), unauthorized.record(true))

        val broken = repository(engine(HttpStatusCode.InternalServerError))
        assertEquals(Result.Error(DataError.Remote.SERVER), broken.read())
        assertEquals(Result.Error(DataError.Remote.SERVER), broken.record(false))
    }

    @Test
    fun aNetworkFailureIsAFailure() = runTest {
        val offline = repository(MockEngine { throw IllegalStateException("offline") })

        assertEquals(Result.Error(DataError.Remote.UNKNOWN), offline.read())
        assertEquals(Result.Error(DataError.Remote.UNKNOWN), offline.record(true))
    }
}
