package org.plantaludum.mobileapp.features.`quiz-detail`.data.network

import co.touchlab.kermit.Logger
import io.ktor.client.network.sockets.SocketTimeoutException
import io.ktor.client.plugins.HttpRequestTimeoutException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import org.plantaludum.api.sdk.model.QuizDetailDtoOut
import org.plantaludum.mobileapp.core.data.ApiClient
import org.plantaludum.mobileapp.core.domain.DataError

sealed interface QuizDetailOutcome {
    data class Found(val dto: QuizDetailDtoOut) : QuizDetailOutcome
    data object NotFound : QuizDetailOutcome
    data class Failure(val error: DataError.Remote) : QuizDetailOutcome
}

interface QuizDetailRemoteDataSource {
    suspend fun getQuizDetail(quizId: String): QuizDetailOutcome
}

class PlantaludumQuizDetailRemoteDataSource(
    private val apiClient: ApiClient,
) : QuizDetailRemoteDataSource {

    // safeCall folds 404 into UNKNOWN, but the screen must tell "this quiz is gone" from a failure,
    // so the status is read here.
    override suspend fun getQuizDetail(quizId: String): QuizDetailOutcome {
        val response = try {
            apiClient.quizzes.getQuizDetail(quizId)
        } catch (e: SocketTimeoutException) {
            return QuizDetailOutcome.Failure(DataError.Remote.REQUEST_TIMEOUT)
        } catch (e: HttpRequestTimeoutException) {
            return QuizDetailOutcome.Failure(DataError.Remote.REQUEST_TIMEOUT)
        } catch (e: Exception) {
            currentCoroutineContext().ensureActive()
            Logger.w(e) { "Quiz detail request failed" }
            return QuizDetailOutcome.Failure(DataError.Remote.NO_INTERNET)
        }
        return when (val status = response.status) {
            in 200..299 -> try {
                QuizDetailOutcome.Found(response.body())
            } catch (e: Exception) {
                currentCoroutineContext().ensureActive()
                Logger.e(e) { "Quiz detail could not be read" }
                QuizDetailOutcome.Failure(DataError.Remote.SERIALIZATION)
            }
            404 -> QuizDetailOutcome.NotFound
            408 -> QuizDetailOutcome.Failure(DataError.Remote.REQUEST_TIMEOUT)
            429 -> QuizDetailOutcome.Failure(DataError.Remote.TOO_MANY_REQUESTS)
            in 500..599 -> QuizDetailOutcome.Failure(DataError.Remote.SERVER)
            else -> {
                Logger.w { "Unexpected HTTP status $status for the quiz detail" }
                QuizDetailOutcome.Failure(DataError.Remote.UNKNOWN)
            }
        }
    }
}
