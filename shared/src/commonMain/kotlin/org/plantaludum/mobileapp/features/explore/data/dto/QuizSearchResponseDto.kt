package org.plantaludum.mobileapp.features.explore.data.dto

import kotlinx.serialization.Serializable
import org.plantaludum.api.sdk.model.QuizDtoOut

/**
 * Paginated envelope returned by `GET /api/v1/quizzes/search`.
 *
 * The SDK types `searchQuizzes` as returning a bare [QuizDtoOut], but the endpoint actually returns
 * `{ items, page, size, totalElements, totalPages }`. We deserialize the real shape here until the
 * SDK's return type is regenerated.
 */
@Serializable
data class QuizSearchResponseDto(
    val items: List<QuizDtoOut> = emptyList(),
    val page: Int = 0,
    val size: Int = 0,
    val totalElements: Int = 0,
    val totalPages: Int = 0,
)
