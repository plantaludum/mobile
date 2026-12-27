package org.plantaludum.mobileapp.features.explore.data.network

import com.plcoding.bookpedia.core.data.answeredCall
import com.plcoding.bookpedia.core.data.safeCall
import org.plantaludum.api.sdk.api.QuizzesApi
import org.plantaludum.api.sdk.model.QuizSearchPageDtoOut
import org.plantaludum.mobileapp.core.data.ApiClient
import org.plantaludum.mobileapp.core.domain.DataError
import org.plantaludum.mobileapp.core.domain.Result
import org.plantaludum.mobileapp.core.domain.map
import org.plantaludum.mobileapp.features.explore.domain.QuizFilters
import org.plantaludum.mobileapp.features.explore.domain.QuizOrigin
import org.plantaludum.mobileapp.features.explore.domain.QuizSort

/**
 * Remote access to `GET /api/v1/quizzes/search`, shared by Explorer filtered views and by the
 * search screen.
 *
 * `name` is null on Explorer and carries the search term on Search. The server runs a native
 * full-text search over the quiz title (word stems and prefixes), not a substring match.
 * Filters map to the existing query parameters: [QuizOrigin.OFFICIAL] to `type = EDITORIAL`,
 * community/mine to `USER_REGISTERED`, and `author` only for `MINE`; [QuizSort.RELEVANCE]
 * sends no `sort` at all (SDK 0.3.0 has no default), so the server ranks by pertinence.
 */
interface QuizSearchRemoteDataSource {
    suspend fun searchQuizzes(
        name: String?,
        filters: QuizFilters,
        authorId: String?,
        page: Int,
        size: Int,
    ): Result<QuizPageDto, DataError.Remote>

    /**
     * The quizzes created by [authorId], the latest created first: without a term and without a
     * sort, the server orders by creation date. For the author themselves, the server returns
     * their quizzes of every visibility; [visibility] restricts them to one, by its API name.
     * [communityOnly] leaves out the official quizzes that [authorId] wrote.
     *
     * A request that got no answer is [DataError.Remote.NO_INTERNET], because the callers tell a
     * missing connection from an answer of the server.
     */
    suspend fun quizzesOfAuthor(
        authorId: String,
        visibility: String?,
        page: Int,
        size: Int,
        communityOnly: Boolean = false,
    ): Result<QuizPageDto, DataError.Remote>
}

class PlantaludumQuizSearchRemoteDataSource(
    private val apiClient: ApiClient,
) : QuizSearchRemoteDataSource {

    override suspend fun searchQuizzes(
        name: String?,
        filters: QuizFilters,
        authorId: String?,
        page: Int,
        size: Int,
    ): Result<QuizPageDto, DataError.Remote> =
        safeCall<QuizSearchPageDtoOut> {
            apiClient.quizzes.searchQuizzes(
                name = name,
                type = filters.origin.toSearchType(),
                author = if (filters.origin == QuizOrigin.MINE) authorId else null,
                sort = filters.sort.toSearchSort(),
                direction = QuizzesApi.DirectionSearchQuizzes.DESC,
                page = page,
                size = size,
                includeTaxon = true,
                includeTaxonPreview = true,
                includeAuthor = true,
            ).response
        }.map { it.toQuizPageDto() }

    override suspend fun quizzesOfAuthor(
        authorId: String,
        visibility: String?,
        page: Int,
        size: Int,
        communityOnly: Boolean,
    ): Result<QuizPageDto, DataError.Remote> =
        answeredCall<QuizSearchPageDtoOut> {
            apiClient.quizzes.searchQuizzes(
                type = if (communityOnly) QuizzesApi.TypeSearchQuizzes.USER_REGISTERED else null,
                visibility = visibility,
                author = authorId,
                page = page,
                size = size,
                includeTaxon = true,
                includeTaxonPreview = true,
            ).response
        }.map { it.toQuizPageDto() }
}

private fun QuizSearchPageDtoOut.toQuizPageDto() = QuizPageDto(
    items = items,
    page = page,
    size = propertySize,
    totalElements = totalElements,
    totalPages = totalPages,
)

private fun QuizOrigin.toSearchType(): QuizzesApi.TypeSearchQuizzes? = when (this) {
    QuizOrigin.ALL -> null
    QuizOrigin.OFFICIAL -> QuizzesApi.TypeSearchQuizzes.EDITORIAL
    QuizOrigin.COMMUNITY, QuizOrigin.MINE -> QuizzesApi.TypeSearchQuizzes.USER_REGISTERED
}

private fun QuizSort.toSearchSort(): QuizzesApi.SortSearchQuizzes? = when (this) {
    // No sort parameter: the server ranks full-text matches by pertinence.
    QuizSort.RELEVANCE -> null
    QuizSort.NEWEST -> QuizzesApi.SortSearchQuizzes.CREATED_AT
    QuizSort.POPULAR -> QuizzesApi.SortSearchQuizzes.POPULARITY
    QuizSort.PLANT_COUNT -> QuizzesApi.SortSearchQuizzes.PLANT_COUNT
}
