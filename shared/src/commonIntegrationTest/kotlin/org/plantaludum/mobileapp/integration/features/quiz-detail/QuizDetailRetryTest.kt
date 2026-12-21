package org.plantaludum.mobileapp.integration.features.`quiz-detail`

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.CompletableDeferred
import org.plantaludum.mobileapp.features.`quiz-detail`.presentation.QuizDetailScreenRoot
import org.plantaludum.mobileapp.integration.harness.Reply
import org.plantaludum.mobileapp.integration.harness.integrationTest
import plantaludum.shared.generated.resources.Res
import plantaludum.shared.generated.resources.feed_error
import plantaludum.shared.generated.resources.feed_loading
import plantaludum.shared.generated.resources.feed_retry
import kotlin.test.Test

class QuizDetailRetryTest {
    @Test
    fun retryLoadsQuizAfterServerError() {
        val release = CompletableDeferred<Unit>()
        integrationTest(
            Reply(DETAIL_PATH, status = HttpStatusCode.InternalServerError),
            Reply(DETAIL_PATH, DETAIL_JSON, gate = release),
        ) {
            setScreen { QuizDetailScreenRoot(quizId = "q1") }
            val error = label(Res.string.feed_error)
            val retry = label(Res.string.feed_retry)

            awaitText(error)
            onNodeWithText(retry).assertIsDisplayed()
            awaitCalls(1)

            onNodeWithText(retry).performClick()
            awaitText(Res.string.feed_loading)
            release.complete(Unit)
            awaitText("Papaver rhoeas L.")
            onNodeWithText("Flore").assertIsDisplayed()
            onNodeWithText(error).assertDoesNotExist()
            onNodeWithText(retry).assertDoesNotExist()
            awaitCalls(2)
        }
    }
}

private const val DETAIL_PATH = "/api/v1/quizzes/q1/detail"

private const val DETAIL_JSON = """{
  "id":"q1", "name":"Flore", "type":"USER_REGISTERED", "visibility":"GLOBAL",
  "createdAt":"2026-01-01T00:00:00",
  "species":[
    {"taxonId":"5153","scientificName":"Papaver rhoeas L.","vernacularName":"Coquelicot",
     "observationsStatus":"UNAVAILABLE","observations":[]},
    {"taxonId":"2","observationsStatus":"UNAVAILABLE","observations":[]},
    {"taxonId":"3","observationsStatus":"UNAVAILABLE","observations":[]},
    {"taxonId":"4","observationsStatus":"UNAVAILABLE","observations":[]}
  ]
}"""
