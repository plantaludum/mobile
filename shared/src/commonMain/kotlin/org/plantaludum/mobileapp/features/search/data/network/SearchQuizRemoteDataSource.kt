package org.plantaludum.mobileapp.features.search.data.network

import com.plcoding.bookpedia.core.data.safeCall
import org.plantaludum.api.sdk.model.QuizSearchPageDtoOut
import org.plantaludum.mobileapp.core.data.ApiClient
import org.plantaludum.mobileapp.core.domain.DataError
import org.plantaludum.mobileapp.core.domain.Result
import org.plantaludum.mobileapp.core.domain.map
import org.plantaludum.mobileapp.features.explore.data.network.QuizPageDto

/**
 * Remote access to the quiz search: `GET /api/v1/quizzes/search` filtered by [searchQuizzes]'s
 * `name` parameter (case-insensitive substring on the quiz title).
 */
interface SearchQuizRemoteDataSource {
    suspend fun searchQuizzes(
        name: String,
        page: Int,
        size: Int,
    ): Result<QuizPageDto, DataError.Remote>
}

class PlantaludumSearchQuizRemoteDataSource(
    private val apiClient: ApiClient,
) : SearchQuizRemoteDataSource {

    override suspend fun searchQuizzes(
        name: String,
        page: Int,
        size: Int,
    ): Result<QuizPageDto, DataError.Remote> =
        safeCall<QuizSearchPageDtoOut> {
            apiClient.quizzes.searchQuizzes(
                name = name,
                page = page,
                size = size,
                includeTaxon = true,
                includeTaxonPreview = true,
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
}
