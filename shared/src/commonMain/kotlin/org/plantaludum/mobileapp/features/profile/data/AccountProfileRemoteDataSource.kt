package org.plantaludum.mobileapp.features.profile.data

import co.touchlab.kermit.Logger
import com.plcoding.bookpedia.core.data.responseToResult
import io.ktor.client.network.sockets.SocketTimeoutException
import io.ktor.client.plugins.HttpRequestTimeoutException
import io.ktor.client.statement.HttpResponse
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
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

    override suspend fun ownProfile(): Result<OwnUserProfileDtoOut, DataError.Remote> =
        call { apiClient.userProfiles.getOwnUserProfile().response }

    override suspend fun statistics(timeZone: String): Result<UserQuizStatisticsDtoOut, DataError.Remote> =
        call { apiClient.quizStatistics.getQuizStatistics(timeZone = timeZone).response }

    // safeCall reports most failures of the connection as UNKNOWN, and the profile must tell them
    // from an answer of the server: a request that got no answer is a missing connection.
    private suspend inline fun <reified T> call(execute: () -> HttpResponse): Result<T, DataError.Remote> {
        val response = try {
            execute()
        } catch (e: SocketTimeoutException) {
            return Result.Error(DataError.Remote.REQUEST_TIMEOUT)
        } catch (e: HttpRequestTimeoutException) {
            return Result.Error(DataError.Remote.REQUEST_TIMEOUT)
        } catch (e: Exception) {
            currentCoroutineContext().ensureActive()
            Logger.w(e) { "Account profile request got no answer" }
            return Result.Error(DataError.Remote.NO_INTERNET)
        }
        return responseToResult(response)
    }
}
