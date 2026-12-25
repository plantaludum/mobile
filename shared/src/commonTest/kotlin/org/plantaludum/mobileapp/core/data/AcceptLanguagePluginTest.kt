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
    private var tags = listOf("de-DE")
    private val client = HttpClient(engine) { install(acceptLanguagePlugin { tags }) }

    private fun sentLanguages() = engine.requestHistory.map { it.headers[HttpHeaders.AcceptLanguage] }

    @Test
    fun aSingleLanguageIsSentAlone() = runTest {
        client.get("http://api.test/a")

        assertEquals(listOf("de-DE"), sentLanguages())
    }

    @Test
    fun severalLanguagesAreSentInTheirOrderWithoutQualityValues() = runTest {
        tags = listOf("en-US", "fr-FR", "de-DE")
        client.get("http://api.test/a")

        assertEquals(listOf("en-US,fr-FR,de-DE"), sentLanguages())
    }

    @Test
    fun theTagsAreReadAgainForEachRequest() = runTest {
        client.get("http://api.test/a")
        tags = listOf("fr-FR")
        client.get("http://api.test/b")
        tags = listOf("fr-FR", "it-IT")
        client.get("http://api.test/c")

        assertEquals(listOf("de-DE", "fr-FR", "fr-FR,it-IT"), sentLanguages())
    }

    @Test
    fun anExplicitHeaderIsKept() = runTest {
        tags = listOf("de-DE", "fr-FR")
        client.get("http://api.test/a") { header(HttpHeaders.AcceptLanguage, "it") }

        assertEquals(listOf("it"), sentLanguages())
    }

    @Test
    fun theApiClientSendsTheDeviceLanguages() = runTest {
        tags = listOf("fr-FR", "de-DE")
        val api = ApiClient(engine, languageTags = { tags }) { null }
        api.quizzes.searchQuizzes()
        api.close()

        assertEquals(listOf("fr-FR,de-DE"), sentLanguages())
    }
}
