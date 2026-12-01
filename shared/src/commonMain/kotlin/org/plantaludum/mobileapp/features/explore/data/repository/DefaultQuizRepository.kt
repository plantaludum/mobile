package org.plantaludum.mobileapp.features.explore.data.repository

import kotlin.time.Clock
import kotlin.time.ExperimentalTime
import org.plantaludum.mobileapp.core.domain.DataError
import org.plantaludum.mobileapp.core.domain.Result
import org.plantaludum.mobileapp.core.domain.TimeProvider
import org.plantaludum.mobileapp.features.explore.data.local.QuizLocalDataSource
import org.plantaludum.mobileapp.features.explore.data.mappers.toQuiz
import org.plantaludum.mobileapp.features.explore.data.mappers.toTaxonMetadata
import org.plantaludum.mobileapp.features.explore.data.network.QuizRemoteDataSource
import org.plantaludum.mobileapp.features.explore.domain.Quiz
import org.plantaludum.mobileapp.features.explore.domain.QuizPage
import org.plantaludum.mobileapp.features.explore.domain.QuizRepository
import org.plantaludum.mobileapp.features.explore.domain.TaxonCachePolicy
import org.plantaludum.mobileapp.features.explore.domain.TaxonMetadata
import org.plantaludum.api.sdk.model.QuizSpeciesDtoOut

@OptIn(ExperimentalTime::class)
class DefaultQuizRepository(
    private val quizRemoteDataSource: QuizRemoteDataSource,
    private val quizLocalDataSource: QuizLocalDataSource,
    private val taxonCachePolicy: TaxonCachePolicy = TaxonCachePolicy(),
    private val timeProvider: TimeProvider = TimeProvider { Clock.System.now().toEpochMilliseconds() },
) : QuizRepository {

    // Network first: on success the page (plus every page loaded so far) is cached; on a
    // network error the cache answers page by page (best-effort offline, US6).
    override suspend fun getQuizzes(
        page: Int,
        size: Int,
    ): Result<QuizPage, DataError.Remote> = when (val remote = quizRemoteDataSource.searchQuizzes(page, size)) {
        is Result.Success -> {
            val now = timeProvider.nowMillis()
            val taxons = resolveTaxons(remote.data.items.flatMap { it.species }, now)
            val quizzes = remote.data.items.map { it.toQuiz(taxons) }

            // Pages accumulate in the cache so an offline reopen can scroll what was seen.
            val accumulated = if (page == 0) {
                quizzes
            } else {
                (quizLocalDataSource.getCachedQuizzes() + quizzes).distinctBy { it.id }
            }
            quizLocalDataSource.replaceFeed(accumulated, taxons.values.toList(), now, taxonCachePolicy)

            Result.Success(QuizPage(quizzes, remote.data.page, remote.data.totalPages))
        }

        is Result.Error -> {
            val cached = quizLocalDataSource.getCachedQuizzes()
            if (cached.isEmpty()) {
                remote
            } else {
                val totalPages = if (size <= 0) 0 else (cached.size + size - 1) / size
                Result.Success(
                    QuizPage(
                        quizzes = cached.drop(page * size).take(size),
                        page = page,
                        totalPages = totalPages,
                        isFromCache = true,
                    )
                )
            }
        }
    }

    /**
     * EXP-02A (Q1=B, Q5=A): title search, network only.
     *
     * Unlike [getQuizzes] this path never calls [QuizLocalDataSource.replaceFeed] nor
     * [QuizLocalDataSource.getCachedQuizzes]: search results must neither overwrite nor be
     * served from the Explorer feed cache (FR-014). Taxon metadata is read from the cache
     * (and refreshed from the payload in memory) so result cards keep the Explorer look;
     * no taxon write happens here. A remote failure is returned as-is — no cache fallback.
     */
    override suspend fun searchQuizzes(
        name: String,
        page: Int,
        size: Int,
    ): Result<QuizPage, DataError.Remote> =
        when (val remote = quizRemoteDataSource.searchQuizzes(page, size, name)) {
            is Result.Success -> {
                val taxons = resolveTaxons(
                    remote.data.items.flatMap { it.species },
                    timeProvider.nowMillis(),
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

            // Network only (Q5=A): the Explorer cache is not a search result source.
            is Result.Error -> remote
        }

    /**
     * Merges the taxon metadata carried by the page with the local cache (NQ2=A):
     * - fresh cache entry → served as-is (no redundant fetch, SC-006), TTL not reset;
     * - missing/stale entry → refreshed from the payload (and re-cached by the caller);
     * - stale entry with no payload taxon → served stale rather than failing the card.
     */
    private suspend fun resolveTaxons(
        species: List<QuizSpeciesDtoOut>,
        now: Long,
    ): Map<Long, TaxonMetadata> {
        val taxonIds = species.map { it.taxonId }.distinct()
        if (taxonIds.isEmpty()) return emptyMap()

        val fromPayload = species.mapNotNull { it.toTaxonMetadata(now) }.associateBy { it.taxonId }
        val fromCache = quizLocalDataSource.getTaxons(taxonIds).associateBy { it.taxonId }

        return taxonIds.mapNotNull { taxonId ->
            val cached = fromCache[taxonId]
            val fresh = cached != null && now < cached.cachedAt + taxonCachePolicy.ttlMillis
            when {
                fresh -> cached
                fromPayload[taxonId] != null -> fromPayload.getValue(taxonId)
                else -> cached
            }
        }.associateBy { it.taxonId }
    }
}
