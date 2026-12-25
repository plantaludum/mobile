package org.plantaludum.mobileapp.features.profile

import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.HttpRequestData
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import io.ktor.utils.io.ByteReadChannel
import kotlinx.coroutines.test.runTest
import org.plantaludum.mobileapp.core.data.ApiClient
import org.plantaludum.mobileapp.core.domain.Result
import org.plantaludum.mobileapp.features.profile.data.PlantaludumUserProfileRemoteDataSource
import org.plantaludum.mobileapp.features.profile.domain.UserProfileError
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

private const val PROFILE = """{"id": "author-0001", "username": "flora_montana", "memberSince": "2024-03-14T09:30:00Z"}"""
private const val STATISTICS = """{"completedGameCount": 318, "week": [{"date": "2026-12-21", "completedGameCount": 2}]}"""
private const val PROFILE_NOT_FOUND = """{"message": "No profile is recorded for this user.", "code": "USER_PROFILE_NOT_FOUND", "metadata": {}}"""

class UserProfileRemoteDataSourceTest {

    private val requests = mutableListOf<HttpRequestData>()

    private fun remote(status: HttpStatusCode, body: String, token: String? = null): PlantaludumUserProfileRemoteDataSource {
        val engine = MockEngine { request ->
            requests += request
            respond(
                content = ByteReadChannel(body),
                status = status,
                headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
            )
        }
        return PlantaludumUserProfileRemoteDataSource(ApiClient(engine, languageTags = { listOf("en") }) { token })
    }

    @Test
    fun theProfileIsReadByTheIdOfTheUser() = runTest {
        val answer = remote(HttpStatusCode.OK, PROFILE).profile(AUTHOR)

        assertEquals("flora_montana", (answer as Result.Success).data.username)
        assertEquals("/api/v1/user-profiles/$AUTHOR", requests.single().url.encodedPath)
    }

    @Test
    fun theStatisticsAreReadByTheIdOfTheUserWithTheTimeZone() = runTest {
        val answer = remote(HttpStatusCode.OK, STATISTICS).statistics(AUTHOR, "Asia/Tokyo")

        assertEquals(318, (answer as Result.Success).data.completedGameCount)
        assertEquals("/api/v1/quiz-statistics/$AUTHOR", requests.single().url.encodedPath)
        assertEquals("Asia/Tokyo", requests.single().url.parameters["timeZone"])
    }

    @Test
    fun aGuestSendsNoToken() = runTest {
        val remote = remote(HttpStatusCode.OK, PROFILE)

        remote.profile(AUTHOR)

        assertNull(requests.single().headers[HttpHeaders.Authorization])
    }

    @Test
    fun theErrorCodeOfTheApiOnA404IsNotFound() = runTest {
        assertEquals(Result.Error(UserProfileError.NOT_FOUND), remote(HttpStatusCode.NotFound, PROFILE_NOT_FOUND).profile(AUTHOR))
        assertEquals(
            Result.Error(UserProfileError.NOT_FOUND),
            remote(HttpStatusCode.NotFound, PROFILE_NOT_FOUND).statistics(AUTHOR, "Europe/Paris"),
        )
    }

    @Test
    fun a404WithoutTheErrorCodeIsAFailureThatCanBeRetried() = runTest {
        // A server that does not have the route answers 404 too, and the account may well exist.
        val noRoute = """{"status": 404, "error": "Not Found", "path": "/api/v1/user-profiles/author-0001"}"""

        assertEquals(Result.Error(UserProfileError.OTHER), remote(HttpStatusCode.NotFound, noRoute).profile(AUTHOR))
        assertEquals(Result.Error(UserProfileError.OTHER), remote(HttpStatusCode.NotFound, "not json").profile(AUTHOR))
    }

    @Test
    fun anErrorOfTheServerIsAnotherFailure() = runTest {
        assertEquals(Result.Error(UserProfileError.OTHER), remote(HttpStatusCode.InternalServerError, "{}").profile(AUTHOR))
    }

    @Test
    fun aRequestWithoutAnAnswerIsAMissingConnection() = runTest {
        val remote = PlantaludumUserProfileRemoteDataSource(ApiClient(MockEngine { error("no route to host") }, languageTags = { listOf("en") }) { null })

        assertEquals(Result.Error(UserProfileError.NO_INTERNET), remote.profile(AUTHOR))
        assertEquals(Result.Error(UserProfileError.NO_INTERNET), remote.statistics(AUTHOR, "Europe/Paris"))
    }
}
