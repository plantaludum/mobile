package org.plantaludum.mobileapp.features.favorites.data.network

import co.touchlab.kermit.Logger
import com.plcoding.bookpedia.core.data.safeCall
import io.ktor.client.statement.HttpResponse
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import org.plantaludum.api.sdk.api.QuizzesApi
import org.plantaludum.api.sdk.model.LikeQuizDtoIn
import org.plantaludum.api.sdk.model.QuizSearchPageDtoOut
import org.plantaludum.api.sdk.model.UserQuizLikeDtoOut
import org.plantaludum.mobileapp.core.data.ApiClient
import org.plantaludum.mobileapp.core.domain.DataError
import org.plantaludum.mobileapp.core.domain.Result
import org.plantaludum.mobileapp.core.domain.map
import org.plantaludum.mobileapp.features.explore.data.network.QuizPageDto

/** Server answer to a like or unlike, as the send queue needs it. */
enum class LikeOutcome {
    /** The server is in the wanted state (2xx, 409 for a like, 404 for an unlike). */
    DONE,

    /** The quiz is unknown or not visible to the account (404 on a like). */
    GONE,

    /** Any other client error: retrying would not help. */
    REJECTED,

    /**
     * Network failure, 401, 403, 408, 429 or 5xx: keep the operation for a later attempt. A 403
     * says the account lacks the API role (server or realm setup), not that the quiz is wrong, so
     * dropping the favorite would lose it for a configuration error.
     */
    RETRY,
}

interface FavoriteRemoteDataSource {
    suspend fun like(quizId: String): LikeOutcome
    suspend fun unlike(quizId: String): LikeOutcome
    suspend fun likes(): Result<List<UserQuizLikeDtoOut>, DataError.Remote>
    suspend fun likedQuizzes(page: Int, size: Int): Result<QuizPageDto, DataError.Remote>
}

class PlantaludumFavoriteRemoteDataSource(
    private val apiClient: ApiClient,
) : FavoriteRemoteDataSource {

    override suspend fun like(quizId: String): LikeOutcome =
        send(alreadyDone = 409) { apiClient.quizLikes.likeQuiz(LikeQuizDtoIn(quizId)).response }

    override suspend fun unlike(quizId: String): LikeOutcome =
        send(alreadyDone = 404) { apiClient.quizLikes.unlikeQuiz(quizId).response }

    override suspend fun likes(): Result<List<UserQuizLikeDtoOut>, DataError.Remote> =
        safeCall<List<UserQuizLikeDtoOut>> { apiClient.quizLikes.getLikedQuizzes().response }

    override suspend fun likedQuizzes(page: Int, size: Int): Result<QuizPageDto, DataError.Remote> =
        safeCall<QuizSearchPageDtoOut> {
            apiClient.quizzes.searchQuizzes(
                liked = true,
                sort = QuizzesApi.SortSearchQuizzes.LIKED_AT,
                direction = QuizzesApi.DirectionSearchQuizzes.DESC,
                page = page,
                size = size,
                includeTaxon = true,
                includeTaxonPreview = true,
                includeAuthor = true,
            ).response
        }.map { envelope ->
            QuizPageDto(
                items = envelope.items,
                page = envelope.page,
                size = envelope.propertySize,
                totalElements = envelope.totalElements,
                totalPages = envelope.totalPages,
            )
        }

    // safeCall folds 404 and 409 into UNKNOWN, but the queue must tell them apart, so the status
    // is read here.
    private suspend fun send(alreadyDone: Int, request: suspend () -> HttpResponse): LikeOutcome {
        val status = try {
            request().status.value
        } catch (e: Exception) {
            currentCoroutineContext().ensureActive()
            Logger.w(e) { "Favorite request failed, it stays queued" }
            return LikeOutcome.RETRY
        }
        return when (status) {
            in 200..299, alreadyDone -> LikeOutcome.DONE
            404 -> LikeOutcome.GONE
            401, 403, 408, 429, in 500..599 -> LikeOutcome.RETRY
            else -> LikeOutcome.REJECTED
        }
    }
}
