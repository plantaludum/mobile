package org.plantaludum.mobileapp.features.`quiz-create`.data

import co.touchlab.kermit.Logger
import kotlinx.coroutines.CancellationException
import org.plantaludum.api.sdk.model.CreateQuizDtoIn
import org.plantaludum.api.sdk.model.QuizSpeciesDtoIn
import org.plantaludum.mobileapp.core.data.ApiClient
import org.plantaludum.mobileapp.core.domain.Result
import org.plantaludum.mobileapp.features.`quiz-create`.domain.QuizCreateError
import org.plantaludum.mobileapp.features.`quiz-create`.domain.QuizCreateRepository
import org.plantaludum.mobileapp.features.`quiz-create`.domain.QuizVisibilityChoice

/**
 * Creates a quiz through the SDK. It writes nothing locally: the new quiz shows up in the feed or
 * the search at their next load, like any other quiz.
 */
class DefaultQuizCreateRepository(
    private val apiClient: ApiClient,
) : QuizCreateRepository {

    // safeCall folds 400, 401 and 403 into UNKNOWN, but the form shows a different message for a
    // refused payload and for a session problem, so the status is read here.
    override suspend fun create(
        name: String,
        visibility: QuizVisibilityChoice,
        taxonIds: List<String>,
    ): Result<String, QuizCreateError> {
        val body = CreateQuizDtoIn(
            name = name,
            visibility = visibility.toDto(),
            // No pinned observations (spec 008, Q7): the server chooses the images at play time.
            species = taxonIds.map { QuizSpeciesDtoIn(taxonId = it, observationIds = emptyList()) },
        )
        val response = try {
            apiClient.quizzes.createQuiz(body)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Logger.w(e) { "Quiz creation request failed" }
            return Result.Error(QuizCreateError.Network)
        }
        return when (val status = response.status) {
            in 200..299 -> try {
                Result.Success(response.body().id)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Logger.e(e) { "Created quiz could not be read" }
                Result.Error(QuizCreateError.Unknown)
            }
            400 -> Result.Error(QuizCreateError.Validation)
            401, 403 -> Result.Error(QuizCreateError.Auth)
            in 500..599 -> Result.Error(QuizCreateError.Server)
            else -> {
                Logger.w { "Unexpected HTTP status $status for the quiz creation" }
                Result.Error(QuizCreateError.Unknown)
            }
        }
    }
}

private fun QuizVisibilityChoice.toDto(): CreateQuizDtoIn.Visibility = when (this) {
    QuizVisibilityChoice.Public -> CreateQuizDtoIn.Visibility.GLOBAL
    QuizVisibilityChoice.Private -> CreateQuizDtoIn.Visibility.PRIVATE
}
