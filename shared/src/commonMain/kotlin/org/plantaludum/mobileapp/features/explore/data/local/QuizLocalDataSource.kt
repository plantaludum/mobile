package org.plantaludum.mobileapp.features.explore.data.local

import org.plantaludum.mobileapp.features.explore.domain.Quiz
import org.plantaludum.mobileapp.features.explore.domain.TaxonCachePolicy
import org.plantaludum.mobileapp.features.explore.domain.TaxonMetadata

/** Local cache access in domain terms. Hides the Room DAO from the repository. */
interface QuizLocalDataSource {
    suspend fun getCachedQuizzes(): List<Quiz>

    suspend fun getTaxons(taxonIds: List<String>): List<TaxonMetadata>

    /**
     * Replaces the cached feed with [quizzes] (all pages loaded so far) and upserts the
     * taxons resolved for the page. [policy] bounds the taxon cache after the write.
     */
    suspend fun replaceFeed(
        quizzes: List<Quiz>,
        taxons: List<TaxonMetadata>,
        now: Long,
        policy: TaxonCachePolicy = TaxonCachePolicy(),
    )
}
