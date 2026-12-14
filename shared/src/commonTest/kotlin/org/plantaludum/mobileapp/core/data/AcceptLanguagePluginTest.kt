package org.plantaludum.mobileapp.core.data

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respondOk
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.http.HttpHeaders
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class AcceptLanguagePluginTest {

    private val engine = MockEngine { respondOk() }
    private var tag = "de-DE"
    private val client = HttpClient(engine) { install(acceptLanguagePlugin { tag }) }

    private fun sentLanguages() = engine.requestHistory.map { it.headers[HttpHeaders.AcceptLanguage] }

    @Test
    fun theTagIsReadAgainForEachRequest() = runTest {
        client.get("http://api.test/a")
        tag = "fr-FR"
        client.get("http://api.test/b")

        assertEquals(listOf("de-DE", "fr-FR"), sentLanguages())
    }

    @Test
    fun anExplicitHeaderIsKept() = runTest {
        client.get("http://api.test/a") { header(HttpHeaders.AcceptLanguage, "it") }

        assertEquals(listOf("it"), sentLanguages())
    }

    @Test
    fun theApiClientSendsTheDeviceLanguage() = runTest {
        val api = ApiClient(engine, languageTag = { tag }) { null }
        api.quizzes.searchQuizzes()
        api.close()

        assertEquals(listOf("de-DE"), sentLanguages())
    }
}
