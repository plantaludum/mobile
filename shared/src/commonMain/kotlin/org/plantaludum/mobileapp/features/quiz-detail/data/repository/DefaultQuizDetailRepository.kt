package org.plantaludum.mobileapp.features.`quiz-detail`.data.repository

import kotlinx.coroutines.flow.first
import org.plantaludum.mobileapp.core.domain.DataError
import org.plantaludum.mobileapp.features.`quiz-detail`.data.network.QuizDetailOutcome
import org.plantaludum.mobileapp.features.`quiz-detail`.data.network.QuizDetailRemoteDataSource
import org.plantaludum.mobileapp.features.`quiz-detail`.domain.QuizDetailRepository
import org.plantaludum.mobileapp.features.`quiz-detail`.domain.QuizDetailResult
import org.plantaludum.mobileapp.features.`quiz-detail`.domain.toDomain
import org.plantaludum.mobileapp.features.favorites.domain.FavoriteRepository

/**
 * Network first, read only. Without network, a favorite falls back to the snapshot that the
 * favorites store keeps (EXP-05); any other quiz shows the error. Nothing is written: the detail
 * has no table of its own, and the taxon cache stays owned by the feed.
 */
class DefaultQuizDetailRepository(
    private val remote: QuizDetailRemoteDataSource,
    private val favoriteRepository: FavoriteRepository,
) : QuizDetailRepository {

    override suspend fun load(quizId: String): QuizDetailResult =
        when (val outcome = remote.getQuizDetail(quizId)) {
            is QuizDetailOutcome.Found -> QuizDetailResult.Loaded(outcome.dto.toDomain())
            QuizDetailOutcome.NotFound -> QuizDetailResult.NotFound
            is QuizDetailOutcome.Failure -> offlineSnapshot(quizId, outcome.error) ?: QuizDetailResult.Error(outcome.error)
        }

    private suspend fun offlineSnapshot(quizId: String, error: DataError.Remote): QuizDetailResult? {
        if (error != DataError.Remote.NO_INTERNET && error != DataError.Remote.REQUEST_TIMEOUT) return null
        val snapshot = favoriteRepository.observeFavoriteQuizzes().first().firstOrNull { it.id == quizId } ?: return null
        return QuizDetailResult.OfflineSnapshot(snapshot)
    }
}
