package org.plantaludum.mobileapp.features.profile.data

import com.plcoding.bookpedia.core.data.answeredCall
import org.plantaludum.api.sdk.model.OwnUserProfileDtoOut
import org.plantaludum.api.sdk.model.UserQuizStatisticsDtoOut
import org.plantaludum.mobileapp.core.data.ApiClient
import org.plantaludum.mobileapp.core.domain.DataError
import org.plantaludum.mobileapp.core.domain.Result

interface AccountProfileRemoteDataSource {
    suspend fun ownProfile(): Result<OwnUserProfileDtoOut, DataError.Remote>

    /** [timeZone] is the IANA id of the zone in which the server builds the week. */
    suspend fun statistics(timeZone: String): Result<UserQuizStatisticsDtoOut, DataError.Remote>
}

class PlantaludumAccountProfileRemoteDataSource(
    private val apiClient: ApiClient,
) : AccountProfileRemoteDataSource {

    // answeredCall, because the profile tells a missing connection from an answer of the server.
    override suspend fun ownProfile(): Result<OwnUserProfileDtoOut, DataError.Remote> =
        answeredCall { apiClient.userProfiles.getOwnUserProfile().response }

    override suspend fun statistics(timeZone: String): Result<UserQuizStatisticsDtoOut, DataError.Remote> =
        answeredCall { apiClient.quizStatistics.getQuizStatistics(timeZone = timeZone).response }
}
