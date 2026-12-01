package org.plantaludum.mobileapp.features.explore.data.network

import com.plcoding.bookpedia.core.data.safeCall
import org.plantaludum.api.sdk.model.QuizSearchPageDtoOut
import org.plantaludum.mobileapp.core.data.ApiClient
import org.plantaludum.mobileapp.core.domain.DataError
import org.plantaludum.mobileapp.core.domain.Result
import org.plantaludum.mobileapp.core.domain.map

class PlantaludumQuizRemoteDataSource(
    private val apiClient: ApiClient,
) : QuizRemoteDataSource {

    override suspend fun searchQuizzes(
        page: Int,
        size: Int,
        name: String?,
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
