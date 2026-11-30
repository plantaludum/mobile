package org.plantaludum.mobileapp.features.debugprofile

import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockEngineConfig
import io.ktor.client.engine.mock.respond
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import io.ktor.utils.io.ByteReadChannel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.plantaludum.mobileapp.core.auth.model.UserProfile
import org.plantaludum.mobileapp.core.auth.service.ProfileSource
import org.plantaludum.mobileapp.core.data.ApiClient
import org.plantaludum.mobileapp.features.`debug-profile`.presentation.DebugProfileAction
import org.plantaludum.mobileapp.features.`debug-profile`.presentation.DebugProfileViewModel
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class DebugProfileViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private class FakeProfileSource : ProfileSource {
        override val profile = MutableStateFlow<UserProfile?>(null)
    }

    private fun engine(status: HttpStatusCode, body: String): MockEngine =
        MockEngine(
            MockEngineConfig().apply {
                // The mock engine otherwise runs on Dispatchers.IO, which races the test
                // scheduler: keep the whole request on the test dispatcher.
                dispatcher = this@DebugProfileViewModelTest.dispatcher
                addHandler {
                    respond(
                        content = ByteReadChannel(body),
                        status = status,
                        headers = headersOf(
                            HttpHeaders.ContentType,
                            ContentType.Application.Json.toString(),
                        ),
                    )
                }
            }
        )

    /**
     * Regression for the manual validation: a 404 (wrong local server) or a 401 must be
     * shown as an HTTP error, not as kotlinx.serialization's "fields id, email, … are
     * required for AuthenticatedUser".
     */
    @Test
    fun aTrailingSlashOrUnknownRouteIsReportedAsHttp404() = runTest(dispatcher) {
        val engine = engine(
            status = HttpStatusCode.NotFound,
            body = """{"error":{"type":"routing_unknown","message":"no route"}}""",
        )
        val viewModel = DebugProfileViewModel(FakeProfileSource(), ApiClient(engine) { null }) {}

        viewModel.onAction(DebugProfileAction.TestApiCall)
        advanceUntilIdle()

        val error = viewModel.state.value.apiError
        assertTrue(error!!.startsWith("HTTP 404"), "got: $error")
        assertTrue(error.contains("routing_unknown"), "the server body is shown: $error")
        assertFalse(error.contains("are required"), "no deserialization error leaks: $error")
        assertNull(viewModel.state.value.apiResult)
        assertFalse(viewModel.state.value.isCallingApi)
    }

    @Test
    fun a401IsReportedAsAnHttpErrorNotASerializationError() = runTest(dispatcher) {
        val engine = engine(
            status = HttpStatusCode.Unauthorized,
            body = """{"code":"unauthorized","message":"Bearer token missing"}""",
        )
        val viewModel = DebugProfileViewModel(FakeProfileSource(), ApiClient(engine) { null }) {}

        viewModel.onAction(DebugProfileAction.TestApiCall)
        advanceUntilIdle()

        val error = viewModel.state.value.apiError
        assertTrue(error!!.startsWith("HTTP 401"), "got: $error")
        assertTrue(error.contains("Bearer token missing"))
    }

    /**
     * The real API rejects a missing/expired token with `401` and an **empty** body
     * (Content-Length: 0), which the old code deserialized as `AuthenticatedUser`.
     */
    @Test
    fun anEmpty401BodyGetsAnExplicitHint() = runTest(dispatcher) {
        val engine = engine(status = HttpStatusCode.Unauthorized, body = "")
        val viewModel = DebugProfileViewModel(FakeProfileSource(), ApiClient(engine) { null }) {}

        viewModel.onAction(DebugProfileAction.TestApiCall)
        advanceUntilIdle()

        val error = viewModel.state.value.apiError
        assertTrue(error!!.startsWith("HTTP 401"), "got: $error")
        assertTrue(error.contains("corps vide"), "got: $error")
        assertFalse(error.contains("are required"), "got: $error")
    }

    @Test
    fun a200RendersTheProfileAndTheRequestedUrl() = runTest(dispatcher) {
        val engine = engine(
            status = HttpStatusCode.OK,
            body = """{"id":"u1","email":"a@b.co","emailVerified":true,"username":"tester",""" +
                """"givenName":"Test","familyName":"User","roles":["USER"]}""",
        )
        val viewModel = DebugProfileViewModel(FakeProfileSource(), ApiClient(engine) { "tok" }) {}

        viewModel.onAction(DebugProfileAction.TestApiCall)
        advanceUntilIdle()

        assertNull(viewModel.state.value.apiError)
        val result = viewModel.state.value.apiResult!!
        assertTrue(result.contains("200"))
        assertTrue(result.contains("/api/user/info"))
        assertTrue(result.contains("tester"))
    }

    @Test
    fun logoutPropagatesToTheSessionAction() = runTest(dispatcher) {
        var loggedOut = false
        val engine = engine(HttpStatusCode.OK, "{}")
        val viewModel = DebugProfileViewModel(
            FakeProfileSource(),
            ApiClient(engine) { null },
        ) { loggedOut = true }

        viewModel.onAction(DebugProfileAction.LogoutAction)
        advanceUntilIdle()

        assertEquals(true, loggedOut)
    }
}
