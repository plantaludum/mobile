package org.plantaludum.mobileapp.features.search.data.repository

import kotlin.time.Clock
import kotlin.time.ExperimentalTime
import org.plantaludum.mobileapp.core.domain.DataError
import org.plantaludum.mobileapp.core.domain.Result
import org.plantaludum.mobileapp.core.domain.TimeProvider
import org.plantaludum.mobileapp.core.i18n.DeviceLanguage
import org.plantaludum.mobileapp.core.i18n.languages
import org.plantaludum.mobileapp.features.explore.data.mappers.toQuiz
import org.plantaludum.mobileapp.features.explore.data.network.QuizSearchRemoteDataSource
import org.plantaludum.mobileapp.features.explore.data.repository.TaxonMetadataResolver
import org.plantaludum.mobileapp.features.explore.domain.QuizFilters
import org.plantaludum.mobileapp.features.explore.domain.QuizPage
import org.plantaludum.mobileapp.features.explore.domain.TaxonCachePolicy
import org.plantaludum.mobileapp.features.search.domain.SearchQuizRepository

@OptIn(ExperimentalTime::class)
class DefaultSearchQuizRepository(
    private val quizSearchRemoteDataSource: QuizSearchRemoteDataSource,
    private val taxonMetadataResolver: TaxonMetadataResolver,
    private val deviceLanguage: DeviceLanguage,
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
        filters: QuizFilters,
        authorId: String?,
        page: Int,
        size: Int,
    ): Result<QuizPage, DataError.Remote> {
        // Read before the request so that freshness is judged for the languages sent with it.
        val languages = deviceLanguage.languages()
        return when (
            val remote = quizSearchRemoteDataSource.searchQuizzes(
                name = name,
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
                    languages = languages,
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
}
