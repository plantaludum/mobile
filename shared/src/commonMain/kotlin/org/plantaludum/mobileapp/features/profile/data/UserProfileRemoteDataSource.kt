package org.plantaludum.mobileapp.features.profile.data

import com.plcoding.bookpedia.core.data.answeredCall
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpStatusCode
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.plantaludum.api.sdk.model.UserProfileDtoOut
import org.plantaludum.api.sdk.model.UserQuizStatisticsDtoOut
import org.plantaludum.mobileapp.core.data.ApiClient
import org.plantaludum.mobileapp.core.domain.DataError
import org.plantaludum.mobileapp.core.domain.Result
import org.plantaludum.mobileapp.features.profile.domain.UserProfileError

interface UserProfileRemoteDataSource {
    suspend fun profile(userId: String): Result<UserProfileDtoOut, UserProfileError>

    /** [timeZone] is the IANA id of the zone in which the server builds the week. */
    suspend fun statistics(userId: String, timeZone: String): Result<UserQuizStatisticsDtoOut, UserProfileError>
}

class PlantaludumUserProfileRemoteDataSource(
    private val apiClient: ApiClient,
) : UserProfileRemoteDataSource {

    override suspend fun profile(userId: String): Result<UserProfileDtoOut, UserProfileError> =
        read { apiClient.userProfiles.getUserProfile(userId).response }

    override suspend fun statistics(userId: String, timeZone: String): Result<UserQuizStatisticsDtoOut, UserProfileError> =
        read { apiClient.quizStatistics.getUserQuizStatistics(userId, timeZone = timeZone).response }

    // answeredCall, because the screen tells a missing connection from an answer of the server.
    // It folds every 404 into UNKNOWN, so the status and the error code are read before it does.
    private suspend inline fun <reified T> read(execute: () -> HttpResponse): Result<T, UserProfileError> {
        var isProfileNotFound = false
        val answer = answeredCall<T> { execute().also { isProfileNotFound = it.saysProfileNotFound() } }
        return when (answer) {
            is Result.Success -> answer
            is Result.Error -> Result.Error(
                when {
                    isProfileNotFound -> UserProfileError.NOT_FOUND
                    answer.error == DataError.Remote.NO_INTERNET -> UserProfileError.NO_INTERNET
                    else -> UserProfileError.OTHER
                },
            )
        }
    }
}

private const val PROFILE_NOT_FOUND_CODE = "USER_PROFILE_NOT_FOUND"

/**
 * A 404 alone does not say that the account is gone: a server that does not have the route
 * answers 404 too, and the screen must then offer to retry. Only the error code of the API does.
 */
private suspend fun HttpResponse.saysProfileNotFound(): Boolean {
    if (status != HttpStatusCode.NotFound) return false
    return runCatching {
        Json.parseToJsonElement(bodyAsText()).jsonObject["code"]?.jsonPrimitive?.contentOrNull == PROFILE_NOT_FOUND_CODE
    }.getOrDefault(false)
}
