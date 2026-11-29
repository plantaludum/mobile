package org.plantaludum.mobileapp.features.explore.data.network

import com.plcoding.bookpedia.core.data.safeCall
import org.plantaludum.api.sdk.model.QuizDtoOut
import org.plantaludum.mobileapp.core.data.ApiClient
import org.plantaludum.mobileapp.core.domain.DataError
import org.plantaludum.mobileapp.core.domain.Result
import org.plantaludum.mobileapp.core.domain.map
import org.plantaludum.mobileapp.features.explore.data.dto.QuizSearchResponseDto

class PlantaludumQuizRemoteDataSource(
    private val apiClient: ApiClient,
) : QuizRemoteDataSource {

    override suspend fun searchQuizzes(count: Int): Result<List<QuizDtoOut>, DataError.Remote> {
        // The endpoint returns a paginated envelope; the SDK's typed body (QuizDtoOut) doesn't match
        // it, so we take the raw response and deserialize the real shape ourselves.
        return safeCall<QuizSearchResponseDto> {
            apiClient.quizzes.searchQuizzes(
                size = count,
                includeTaxon = true,
                includeTaxonPreview = true,
            ).response
        }.map { it.items }
    }
}
