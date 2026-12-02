package org.plantaludum.mobileapp.features.explore.data.repository

import kotlin.time.Clock
import kotlin.time.ExperimentalTime
import org.plantaludum.mobileapp.core.domain.DataError
import org.plantaludum.mobileapp.core.domain.Result
import org.plantaludum.mobileapp.core.domain.TimeProvider
import org.plantaludum.mobileapp.features.explore.data.mappers.toQuiz
import org.plantaludum.mobileapp.features.explore.data.network.QuizSearchRemoteDataSource
import org.plantaludum.mobileapp.features.explore.domain.FilteredQuizRepository
import org.plantaludum.mobileapp.features.explore.domain.QuizFilters
import org.plantaludum.mobileapp.features.explore.domain.QuizPage
import org.plantaludum.mobileapp.features.explore.domain.TaxonCachePolicy

/**
 * Filtered Explorer list, network only.
 *
 * Deliberately has no `QuizLocalDataSource` dependency: the default feed cache cannot be read
 * or written from a filtered view, which makes the isolation structural rather than a rule.
 * Taxon metadata is resolved read-only for the cards.
 */
@OptIn(ExperimentalTime::class)
class DefaultFilteredQuizRepository(
    private val quizSearchRemoteDataSource: QuizSearchRemoteDataSource,
    private val taxonMetadataResolver: TaxonMetadataResolver,
    private val taxonCachePolicy: TaxonCachePolicy = TaxonCachePolicy(),
    private val timeProvider: TimeProvider = TimeProvider { Clock.System.now().toEpochMilliseconds() },
) : FilteredQuizRepository {

    override suspend fun getQuizzes(
        filters: QuizFilters,
        authorId: String?,
        page: Int,
        size: Int,
    ): Result<QuizPage, DataError.Remote> =
        when (
            val remote = quizSearchRemoteDataSource.searchQuizzes(
                name = null,
                filters = filters,
                authorId = authorId,
                page = page,
                size = size,
            )
        ) {
            is Result.Success -> {
                val taxons = taxonMetadataResolver.resolve(
                    species = remote.data.items.flatMap { it.species },
                    now = timeProvider.nowMillis(),
                    policy = taxonCachePolicy,
                )
                Result.Success(
                    QuizPage(
                        quizzes = remote.data.items.map { it.toQuiz(taxons) },
                        page = remote.data.page,
                        totalPages = remote.data.totalPages,
                        isFromCache = false,
                    )
                )
            }

            is Result.Error -> remote
        }
}
