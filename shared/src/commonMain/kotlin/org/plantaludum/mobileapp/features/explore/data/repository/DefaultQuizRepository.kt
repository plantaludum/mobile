package org.plantaludum.mobileapp.features.explore.data.repository

import org.plantaludum.mobileapp.core.domain.DataError
import org.plantaludum.mobileapp.core.domain.Result
import org.plantaludum.mobileapp.features.explore.data.local.QuizLocalDataSource
import org.plantaludum.mobileapp.features.explore.data.mappers.toQuiz
import org.plantaludum.mobileapp.features.explore.data.network.QuizRemoteDataSource
import org.plantaludum.mobileapp.features.explore.domain.Quiz
import org.plantaludum.mobileapp.features.explore.domain.QuizRepository

class DefaultQuizRepository(
    private val quizRemoteDataSource: QuizRemoteDataSource,
    private val quizLocalDataSource: QuizLocalDataSource,
) : QuizRepository {

    // Cache-fallback: hit the network, persist on success; on a network error serve the last cache.
    override suspend fun getQuizzes(count: Int): Result<List<Quiz>, DataError.Remote> {
        return when (val remote = quizRemoteDataSource.searchQuizzes(count)) {
            is Result.Success -> {
                val quizzes = remote.data.map { it.toQuiz() }
                quizLocalDataSource.replaceFeed(quizzes)
                Result.Success(quizzes)
            }

            is Result.Error -> {
                val cached = quizLocalDataSource.getCachedQuizzes()
                if (cached.isNotEmpty()) Result.Success(cached) else remote
            }
        }
    }
}
