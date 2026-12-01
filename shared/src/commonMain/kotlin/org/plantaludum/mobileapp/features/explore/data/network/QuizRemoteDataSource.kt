package org.plantaludum.mobileapp.features.explore.data.network

import org.plantaludum.api.sdk.model.QuizDtoOut
import org.plantaludum.mobileapp.core.domain.DataError
import org.plantaludum.mobileapp.core.domain.Result

/**
 * One page returned by `GET /api/v1/quizzes/search`, in SDK terms.
 *
 * The SDK's [org.plantaludum.api.sdk.model.QuizSearchPageDtoOut] is the source of truth; this
 * keeps the generated model out of the repository/domain layer.
 */
data class QuizPageDto(
    val items: List<QuizDtoOut>,
    val page: Int,
    val size: Int,
    val totalElements: Long,
    val totalPages: Int,
)

interface QuizRemoteDataSource {
    /**
     * Loads one page of quizzes, optionally restricted to titles containing [name]
     * (case-insensitive substring, EXP-02A Q1=B — the server applies the filter, the
     * client never filters pages locally).
     */
    suspend fun searchQuizzes(
        page: Int,
        size: Int,
        name: String? = null,
    ): Result<QuizPageDto, DataError.Remote>
}
