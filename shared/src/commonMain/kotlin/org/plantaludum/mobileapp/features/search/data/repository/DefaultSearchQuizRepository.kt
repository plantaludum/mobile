package org.plantaludum.mobileapp.features.search.data.repository

import kotlin.time.Clock
import kotlin.time.ExperimentalTime
import org.plantaludum.mobileapp.core.domain.DataError
import org.plantaludum.mobileapp.core.domain.Result
import org.plantaludum.mobileapp.core.domain.TimeProvider
import org.plantaludum.mobileapp.features.explore.data.mappers.toQuiz
import org.plantaludum.mobileapp.features.explore.data.repository.TaxonMetadataResolver
import org.plantaludum.mobileapp.features.explore.domain.QuizPage
import org.plantaludum.mobileapp.features.explore.domain.TaxonCachePolicy
import org.plantaludum.mobileapp.features.search.data.network.SearchQuizRemoteDataSource
import org.plantaludum.mobileapp.features.search.domain.SearchQuizRepository

@OptIn(ExperimentalTime::class)
class DefaultSearchQuizRepository(
    private val searchQuizRemoteDataSource: SearchQuizRemoteDataSource,
    private val taxonMetadataResolver: TaxonMetadataResolver,
    private val taxonCachePolicy: TaxonCachePolicy = TaxonCachePolicy(),
    private val timeProvider: TimeProvider = TimeProvider { Clock.System.now().toEpochMilliseconds() },
) : SearchQuizRepository {

    /**
     * Title search, network only: results must neither overwrite nor be served from the feed
     * cache. Taxon metadata is resolved read-only for the cards; a remote failure is returned
     * as-is — no cache fallback.
     */
    override suspend fun searchQuizzes(
        name: String,
        page: Int,
        size: Int,
    ): Result<QuizPage, DataError.Remote> =
        when (val remote = searchQuizRemoteDataSource.searchQuizzes(name, page, size)) {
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
