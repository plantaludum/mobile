package org.plantaludum.mobileapp.features.explore.data.network

import org.plantaludum.api.sdk.model.QuizDtoOut
import org.plantaludum.mobileapp.core.domain.DataError
import org.plantaludum.mobileapp.core.domain.Result

/**
 * One page of quizzes, in SDK terms. Shared by the discovery feed and the text search.
 *
 * The SDK envelopes are the source of truth (`FeedPageDtoOut` for the feed,
 * `QuizSearchPageDtoOut` for the search); this keeps the generated models out of the
 * repository/domain layer.
 */
data class QuizPageDto(
    val items: List<QuizDtoOut>,
    val page: Int,
    val size: Int,
    val totalElements: Long,
    val totalPages: Int,
)

/**
 * Remote access to the discovery feed: the dedicated `GET /api/v1/feed` endpoint, newest first
 * (server-side `CREATED_AT DESC`), same visibility rules as the rest of the catalogue.
 *
 * Feed-only by design: the text search has its own data source in the search module.
 */
interface QuizRemoteDataSource {
    suspend fun getFeed(page: Int, size: Int): Result<QuizPageDto, DataError.Remote>
}
