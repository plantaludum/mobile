package org.plantaludum.mobileapp.features.feedback

import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.HttpRequestData
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.OutgoingContent
import io.ktor.http.content.TextContent
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject
import org.plantaludum.mobileapp.core.auth.service.AccountGate
import org.plantaludum.mobileapp.core.data.ApiClient
import org.plantaludum.mobileapp.core.domain.AppVersion
import org.plantaludum.mobileapp.core.domain.Device
import org.plantaludum.mobileapp.core.domain.DeviceInfo
import org.plantaludum.mobileapp.core.domain.DevicePlatform
import org.plantaludum.mobileapp.core.domain.Result
import org.plantaludum.mobileapp.core.i18n.DeviceLanguage
import org.plantaludum.mobileapp.features.favorites.FakeProfileSource
import org.plantaludum.mobileapp.features.feedback.data.DefaultFeedbackRepository
import org.plantaludum.mobileapp.features.feedback.domain.Feedback
import org.plantaludum.mobileapp.features.feedback.domain.FeedbackError
import org.plantaludum.mobileapp.features.feedback.domain.FeedbackType
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

class FeedbackRepositoryTest {

    private val feedback = Feedback(FeedbackType.Idea, "  Add a dark theme, please.\n", contactAllowed = true)
    private var gateCalls = 0

    private fun engine(status: HttpStatusCode, onRequest: (HttpRequestData) -> Unit = {}) = MockEngine { request ->
        onRequest(request)
        respond("", status)
    }

    private fun repository(
        engine: MockEngine,
        token: String? = "token-1",
        device: Device = Device(DevicePlatform.Ios, "18.2", "iPhone15,2"),
        version: String = "1.3.0",
        environment: String = "dev",
    ) = DefaultFeedbackRepository(
        apiClient = ApiClient(engine, languageTags = { listOf("en") }) { token },
        accountGate = AccountGate(FakeProfileSource(token?.let { "account-1" })) { gateCalls++ },
        appVersion = AppVersion { version },
        deviceInfo = DeviceInfo { device },
        deviceLanguage = DeviceLanguage { listOf("fr-FR") },
        environment = environment,
    )

    private fun OutgoingContent.json(): JsonObject = Json.parseToJsonElement((this as TextContent).text).jsonObject

    @Test
    fun thePostOfASignedInUserCarriesEveryFieldAndTheBearer() = runTest {
        var request: HttpRequestData? = null

        val result = repository(engine(HttpStatusCode.Accepted) { request = it }).send(feedback)

        assertEquals(Result.Success(Unit), result)
        val sent = request!!
        assertEquals(HttpMethod.Post, sent.method)
        assertEquals("/api/v1/feedback", sent.url.encodedPath)
        assertEquals("Bearer token-1", sent.headers[HttpHeaders.Authorization])
        assertEquals(
            mapOf(
                "type" to JsonPrimitive("idea"),
                "message" to JsonPrimitive("Add a dark theme, please."),
                "contactAllowed" to JsonPrimitive(true),
                "appVersion" to JsonPrimitive("1.3.0"),
                "platform" to JsonPrimitive("ios"),
                "osVersion" to JsonPrimitive("18.2"),
                "deviceModel" to JsonPrimitive("iPhone15,2"),
                "language" to JsonPrimitive("fr-FR"),
                "environment" to JsonPrimitive("dev"),
            ),
            sent.body.json().toMap(),
        )
        assertEquals(1, gateCalls)
    }

    @Test
    fun thePostOfAGuestCarriesNoAuthorizationHeader() = runTest {
        var request: HttpRequestData? = null

        val result = repository(engine(HttpStatusCode.Accepted) { request = it }, token = null)
            .send(feedback.copy(contactAllowed = false))

        assertEquals(Result.Success(Unit), result)
        assertNull(request!!.headers[HttpHeaders.Authorization])
        assertEquals(JsonPrimitive(false), request!!.body.json()["contactAllowed"])
    }

    @Test
    fun eachTypePlatformAndEnvironmentHasItsValue() = runTest {
        val sent = mutableListOf<JsonObject>()
        val engine = engine(HttpStatusCode.Accepted) { sent += it.body.json() }
        val android = Device(DevicePlatform.Android, "16", "Google Pixel 9")

        FeedbackType.entries.forEach { repository(engine, device = android, environment = "prod").send(feedback.copy(type = it)) }

        assertEquals(listOf("improvement", "idea", "bug", "other"), sent.map { (it["type"] as JsonPrimitive).content })
        assertEquals(JsonPrimitive("android"), sent.first()["platform"])
        assertEquals(JsonPrimitive("prod"), sent.first()["environment"])
    }

    @Test
    fun aContextValueIsCutAt100CharactersAndABlankOneIsSentAsUnknown() = runTest {
        var body: JsonObject? = null
        val device = Device(DevicePlatform.Android, "  ", "m".repeat(150))

        repository(engine(HttpStatusCode.Accepted) { body = it.body.json() }, device = device, version = "").send(feedback)

        assertEquals(JsonPrimitive("unknown"), body!!["osVersion"])
        assertEquals(JsonPrimitive("unknown"), body!!["appVersion"])
        assertEquals(JsonPrimitive("m".repeat(100)), body!!["deviceModel"])
    }

    @Test
    fun statusesMapToTypedErrors() = runTest {
        suspend fun resultFor(status: HttpStatusCode) = repository(engine(status)).send(feedback)

        assertEquals(Result.Error(FeedbackError.TooManyRequests), resultFor(HttpStatusCode.TooManyRequests))
        assertEquals(Result.Error(FeedbackError.Other), resultFor(HttpStatusCode.BadRequest))
        assertEquals(Result.Error(FeedbackError.Other), resultFor(HttpStatusCode.InternalServerError))
    }

    @Test
    fun aNetworkFailureIsReportedAsNetwork() = runTest {
        val failing = MockEngine { throw IllegalStateException("offline") }

        assertEquals(Result.Error(FeedbackError.Network), repository(failing).send(feedback))
    }

    @Test
    fun aCancellationIsNotSwallowed() = runTest {
        val cancelled = MockEngine { throw CancellationException("left the screen") }

        assertFailsWith<CancellationException> { repository(cancelled).send(feedback) }
    }
}
