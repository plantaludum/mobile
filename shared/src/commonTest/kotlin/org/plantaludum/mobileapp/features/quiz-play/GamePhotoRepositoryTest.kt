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
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import org.plantaludum.mobileapp.core.data.ApiClient
import org.plantaludum.mobileapp.core.domain.DataError
import org.plantaludum.mobileapp.core.domain.Result
import org.plantaludum.mobileapp.features.`quiz-play`.data.repository.DefaultGamePhotoRepository
import org.plantaludum.mobileapp.features.`quiz-play`.domain.GamePhotoError
import org.plantaludum.mobileapp.features.`quiz-play`.domain.PlantPhoto
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

private const val PHOTOS_BODY = """{
  "species": [
    {"taxonId": "5153", "photos": [
      {"id": 201, "image": {"url": "https://example.org/a.jpg", "attributionText": "Alex", "licenseType": "CC_BY_NC"}, "eventDate": "2021-05-21"},
      {"id": 202, "image": {"url": "https://example.org/b.jpg", "attributionText": "Camille", "licenseType": "CC_BY"}, "eventDate": "2022-06-01"}
    ]},
    {"taxonId": "7", "photos": []}
  ]
}"""

class GamePhotoRepositoryTest {

    private class Sent(val path: String, val method: HttpMethod, val body: String)

    private fun repository(status: HttpStatusCode, body: String = "{}", onRequest: (Sent) -> Unit = {}) = DefaultGamePhotoRepository(
        ApiClient(
            MockEngine { request ->
                onRequest(Sent(request.url.encodedPath, request.method, request.body.toByteArray().decodeToString()))
                respond(body, status, headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()))
            },
            languageTags = { listOf("en") },
        ) { null },
    )

    @Test
    fun thePhotosAreAskedWithTheirNumberAndTheSeenOnesAndComeBackByPlant() = runTest {
        var sent: Sent? = null
        val repository = repository(HttpStatusCode.OK, PHOTOS_BODY) { sent = it }

        val result = repository.draw("q1", photosPerPlant = 4, seen = mapOf("5153" to listOf(9L, 8L), "7" to emptyList()))

        val photos = assertIs<Result.Success<Map<String, List<PlantPhoto>>>>(result).data
        assertEquals(
            listOf(
                PlantPhoto(201, "https://example.org/a.jpg", "Alex", "CC_BY_NC"),
                PlantPhoto(202, "https://example.org/b.jpg", "Camille", "CC_BY"),
            ),
            photos["5153"],
        )
        assertEquals(emptyList(), photos["7"])
        assertEquals("/api/v1/quizzes/q1/game-photos", sent!!.path)
        assertEquals(HttpMethod.Post, sent!!.method)
        val body = Json.parseToJsonElement(sent!!.body).jsonObject
        assertEquals("4", body.getValue("photosPerSpecies").toString())
        // A plant without a seen photo is left out, and the order of the ids is the order seen.
        assertEquals("""[{"taxonId":"5153","photoIds":[9,8]}]""", body.getValue("seen").jsonArray.toString())
    }

    @Test
    fun nothingSeenIsSentAsAnEmptyList() = runTest {
        var sent: Sent? = null
        repository(HttpStatusCode.OK, PHOTOS_BODY) { sent = it }.draw("q1", photosPerPlant = 2, seen = emptyMap())

        assertEquals("[]", Json.parseToJsonElement(sent!!.body).jsonObject.getValue("seen").toString())
    }

    @Test
    fun aQuizThatCannotBeReadIsNotFound() = runTest {
        val result = repository(HttpStatusCode.NotFound).draw("q1", 4, emptyMap())
        assertEquals(Result.Error(GamePhotoError.QuizNotFound), result)
    }

    @Test
    fun withoutNetworkTheDrawFailsAsNoInternet() = runTest {
        val offline = DefaultGamePhotoRepository(ApiClient(MockEngine { throw IllegalStateException("offline") }, languageTags = { listOf("en") }) { null })
        assertEquals(Result.Error(GamePhotoError.Failed(DataError.Remote.NO_INTERNET)), offline.draw("q1", 4, emptyMap()))
    }

    @Test
    fun aServerErrorAndARefusedRequestAreFailuresThatCanBeRetried() = runTest {
        assertEquals(
            Result.Error(GamePhotoError.Failed(DataError.Remote.SERVER)),
            repository(HttpStatusCode.InternalServerError).draw("q1", 4, emptyMap()),
        )
        assertEquals(
            Result.Error(GamePhotoError.Failed(DataError.Remote.UNKNOWN)),
            repository(HttpStatusCode.BadRequest).draw("q1", 4, emptyMap()),
        )
    }
}
