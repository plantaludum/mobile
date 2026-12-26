package org.plantaludum.mobileapp.features.`quiz-create`.data

import co.touchlab.kermit.Logger
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import org.plantaludum.mobileapp.core.data.ApiClient
import org.plantaludum.mobileapp.core.domain.EmptyResult
import org.plantaludum.mobileapp.core.domain.Result
import org.plantaludum.mobileapp.features.favorites.domain.FavoriteRepository
import org.plantaludum.mobileapp.features.`my-quizzes`.domain.MyQuizzesRepository
import org.plantaludum.mobileapp.features.`quiz-create`.domain.QuizDeleteError
import org.plantaludum.mobileapp.features.`quiz-create`.domain.QuizDeleteRepository

class DefaultQuizDeleteRepository(
    private val apiClient: ApiClient,
    private val favorites: FavoriteRepository,
    private val myQuizzes: MyQuizzesRepository,
    private val appScope: CoroutineScope,
) : QuizDeleteRepository {

    override suspend fun delete(quizId: String): EmptyResult<QuizDeleteError> {
        val status = try {
            apiClient.quizzes.deleteQuiz(quizId).status
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Logger.w(e) { "Quiz deletion request failed" }
            return Result.Error(QuizDeleteError.NO_CONNECTION)
        }
        if (status !in 200..299 && status != 404) {
            Logger.w { "HTTP status $status for the quiz deletion" }
            return Result.Error(QuizDeleteError.OTHER)
        }
        favorites.forget(quizId)
        appScope.launch { myQuizzes.refreshPreview() }
        return Result.Success(Unit)
    }
}
