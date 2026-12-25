package org.plantaludum.mobileapp.features.`quiz-detail`

import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.respondError
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import org.plantaludum.api.sdk.model.QuizDetailDtoOut
import org.plantaludum.api.sdk.model.QuizDetailSpeciesDtoOut
import org.plantaludum.api.sdk.model.SpeciesImageDtoOut
import org.plantaludum.api.sdk.model.SpeciesObservationDtoOut
import org.plantaludum.mobileapp.core.data.ApiClient
import org.plantaludum.mobileapp.core.domain.DataError
import org.plantaludum.mobileapp.features.`quiz-detail`.data.network.PlantaludumQuizDetailRemoteDataSource
import org.plantaludum.mobileapp.features.`quiz-detail`.data.network.QuizDetailOutcome
import org.plantaludum.mobileapp.features.`quiz-detail`.data.network.QuizDetailRemoteDataSource
import org.plantaludum.mobileapp.features.`quiz-detail`.data.repository.DefaultQuizDetailRepository
import org.plantaludum.mobileapp.features.`quiz-detail`.domain.ObservationsAvailability
import org.plantaludum.mobileapp.features.`quiz-detail`.domain.QuizDetailResult
import org.plantaludum.mobileapp.features.`quiz-detail`.domain.toDomain
import org.plantaludum.mobileapp.features.`quiz-detail`.domain.toQuiz
import org.plantaludum.mobileapp.features.favorites.FakeFavoriteRepository
import org.plantaludum.mobileapp.features.favorites.quiz
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

private const val DETAIL_BODY = """{
  "id": "q1", "name": "Flore", "type": "USER_REGISTERED", "visibility": "GLOBAL", "authorName": "alex",
  "createdAt": "2026-01-01T00:00:00",
  "species": [
    {"taxonId": "5153", "scientificName": "Papaver rhoeas L.", "vernacularName": "Coquelicot", "observationsStatus": "READY",
     "observations": [{"id": 201, "image": {"url": "https://example.org/a.jpg", "attributionText": "Alex — CC_BY_NC", "licenseType": "CC_BY_NC"},
       "eventDate": "2021-05-21", "eventTime": "10:59:13", "countryCode": "ES", "locality": "Madrid", "institutionCode": "iNaturalist"}]},
    {"taxonId": "7", "observationsStatus": "SOMETHING_NEW", "observations": []}
  ]
}"""

class QuizDetailDataTest {

    private fun engine(status: HttpStatusCode, body: String = "{}", onRequest: (String, HttpMethod, String) -> Unit = { _, _, _ -> }) = MockEngine { request ->
        onRequest(request.url.encodedPath, request.method, request.url.encodedQuery)
        respond(body, status, headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()))
    }

    private fun source(engine: MockEngine) = PlantaludumQuizDetailRemoteDataSource(ApiClient(engine, languageTags = { listOf("en") }) { null })

    @Test
    fun theDetailIsReadFromItsOwnPathWithoutParameters() = runTest {
        var seen: Triple<String, HttpMethod, String>? = null
        val outcome = source(engine(HttpStatusCode.OK, DETAIL_BODY) { path, method, query -> seen = Triple(path, method, query) }).getQuizDetail("q1")

        assertIs<QuizDetailOutcome.Found>(outcome)
        assertEquals(Triple("/api/v1/quizzes/q1/detail", HttpMethod.Get, ""), seen)
    }

    @Test
    fun statusesMapToOutcomes() = runTest {
        assertEquals(QuizDetailOutcome.NotFound, source(engine(HttpStatusCode.NotFound)).getQuizDetail("q1"))
        assertEquals(QuizDetailOutcome.Failure(DataError.Remote.SERVER), source(engine(HttpStatusCode.InternalServerError)).getQuizDetail("q1"))
        assertEquals(QuizDetailOutcome.Failure(DataError.Remote.REQUEST_TIMEOUT), source(engine(HttpStatusCode.RequestTimeout)).getQuizDetail("q1"))
    }

    @Test
    fun aNetworkFailureIsReportedAsNoInternet() = runTest {
        val failing = MockEngine { throw IllegalStateException("offline") }
        assertEquals(QuizDetailOutcome.Failure(DataError.Remote.NO_INTERNET), source(failing).getQuizDetail("q1"))
    }

    @Test
    fun theDtoMapsToTheDomainAndAnUnknownStatusIsUnavailable() = runTest {
        val dto = (source(engine(HttpStatusCode.OK, DETAIL_BODY)).getQuizDetail("q1") as QuizDetailOutcome.Found).dto
        val detail = dto.toDomain()

        assertEquals(listOf(ObservationsAvailability.READY, ObservationsAvailability.UNAVAILABLE), detail.species.map { it.availability })
        val observation = detail.species.first().observations.single()
        assertEquals("10:59:13", observation.eventTime)
        assertEquals("ES", observation.countryCode)
        assertEquals("7", detail.species[1].displayName)
    }

    @Test
    fun theFavoriteCardTakesTheFirstImageOfEachSpecies() {
        val dto = QuizDetailDtoOut(
            id = "q1", name = "Officiel", type = QuizDetailDtoOut.Type.EDITORIAL, visibility = "GLOBAL", createdAt = "2026-01-01T00:00:00",
            species = listOf(
                QuizDetailSpeciesDtoOut(
                    taxonId = "1", observationsStatus = QuizDetailSpeciesDtoOut.ObservationsStatus.READY,
                    observations = listOf(1L, 2L).map {
                        SpeciesObservationDtoOut(id = it, image = SpeciesImageDtoOut("https://example.org/$it.jpg", "credit $it", "CC_BY"), eventDate = "2021-05-21")
                    },
                    scientificName = "Bellis perennis",
                ),
            ),
        )
        val quiz = dto.toDomain().toQuiz()

        assertTrue(quiz.isOfficial)
        assertNull(quiz.authorName)
        assertEquals("https://example.org/1.jpg", quiz.species.single().imageUrl)
        assertEquals("credit 1", quiz.species.single().attributionText)
    }

    private fun detailDto(type: QuizDetailDtoOut.Type, authorId: String?, authorName: String? = null) = QuizDetailDtoOut(
        id = "q1", name = "Flore", type = type, visibility = "GLOBAL", createdAt = "2026-01-01T00:00:00", species = emptyList(),
        authorName = authorName, authorId = authorId,
    )

    @Test
    fun theAuthorIdOfACommunityQuizIsKeptEvenWithoutANameAndReachesTheFavoriteCard() {
        val detail = detailDto(QuizDetailDtoOut.Type.USER_REGISTERED, authorId = "author-1").toDomain()

        assertNull(detail.authorName)
        assertEquals("author-1", detail.authorId)
        assertEquals("author-1", detail.toQuiz().authorId)
    }

    @Test
    fun anOfficialQuizAndABlankIdHaveNoAuthorId() {
        assertNull(detailDto(QuizDetailDtoOut.Type.EDITORIAL, authorId = "editor-1").toDomain().authorId)
        assertNull(detailDto(QuizDetailDtoOut.Type.USER_REGISTERED, authorId = " ", authorName = "alex").toDomain().authorId)
        assertNull(detailDto(QuizDetailDtoOut.Type.USER_REGISTERED, authorId = null, authorName = "alex").toDomain().authorId)
    }

    private class StubRemote(private val outcome: QuizDetailOutcome) : QuizDetailRemoteDataSource {
        override suspend fun getQuizDetail(quizId: String) = outcome
    }

    @Test
    fun offlineAFavoriteFallsBackToItsSnapshotAndNothingIsWritten() = runTest {
        val favorites = FakeFavoriteRepository(initial = setOf("q1"), anonymousCards = listOf(quiz("q1")))
        val repository = DefaultQuizDetailRepository(StubRemote(QuizDetailOutcome.Failure(DataError.Remote.NO_INTERNET)), favorites)

        assertEquals(QuizDetailResult.OfflineSnapshot(quiz("q1")), repository.load("q1"))
        assertEquals(emptyList(), favorites.toggled)
        assertEquals(emptyList(), favorites.snapshots)
    }

    @Test
    fun offlineANonFavoriteIsAnError() = runTest {
        val repository = DefaultQuizDetailRepository(StubRemote(QuizDetailOutcome.Failure(DataError.Remote.NO_INTERNET)), FakeFavoriteRepository())
        assertEquals(QuizDetailResult.Error(DataError.Remote.NO_INTERNET), repository.load("q1"))
    }

    @Test
    fun aServerErrorNeverFallsBackToTheSnapshot() = runTest {
        val favorites = FakeFavoriteRepository(initial = setOf("q1"), anonymousCards = listOf(quiz("q1")))
        val repository = DefaultQuizDetailRepository(StubRemote(QuizDetailOutcome.Failure(DataError.Remote.SERVER)), favorites)
        assertEquals(QuizDetailResult.Error(DataError.Remote.SERVER), repository.load("q1"))
        assertEquals(QuizDetailResult.NotFound, DefaultQuizDetailRepository(StubRemote(QuizDetailOutcome.NotFound), favorites).load("q1"))
    }
}
