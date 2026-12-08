package org.plantaludum.mobileapp.features.explore.data.network

import com.plcoding.bookpedia.core.data.safeCall
import org.plantaludum.api.sdk.model.FeedPageDtoOut
import org.plantaludum.mobileapp.core.data.ApiClient
import org.plantaludum.mobileapp.core.domain.DataError
import org.plantaludum.mobileapp.core.domain.Result
import org.plantaludum.mobileapp.core.domain.map

class PlantaludumQuizRemoteDataSource(
    private val apiClient: ApiClient,
) : QuizRemoteDataSource {

    override suspend fun getFeed(page: Int, size: Int): Result<QuizPageDto, DataError.Remote> =
        safeCall<FeedPageDtoOut> {
            apiClient.feed.getFeed(
                page = page,
                size = size,
                includeTaxon = true,
                includeTaxonPreview = true,
                // EXP-02C (Q4=A): always ask for the author's username (card author line).
                includeAuthor = true,
            ).response
        }.map { envelope ->
            QuizPageDto(
                // Feed v1 only emits QUIZ items; a future non-quiz item is ignored here.
                items = envelope.items.mapNotNull { it.quiz },
                page = envelope.page,
                size = envelope.propertySize,
                totalElements = envelope.totalElements,
                totalPages = envelope.totalPages,
            )
        }
}
