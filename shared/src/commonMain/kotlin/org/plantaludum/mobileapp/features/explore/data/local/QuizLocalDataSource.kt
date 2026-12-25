package org.plantaludum.mobileapp.features.explore.data.local

import org.plantaludum.mobileapp.features.explore.domain.Quiz
import org.plantaludum.mobileapp.features.explore.domain.TaxonCachePolicy
import org.plantaludum.mobileapp.features.explore.domain.TaxonMetadata

/** Local cache access in domain terms. Hides the Room DAO from the repository. */
interface QuizLocalDataSource {
    suspend fun getCachedQuizzes(): List<Quiz>

    suspend fun getTaxons(taxonIds: List<String>): List<TaxonMetadata>

    /**
     * Replaces the cached feed with [quizzes], the first page in the order of the server, and
     * upserts the taxons resolved for the page. [policy] bounds the taxon cache after the write.
     */
    suspend fun replaceFeed(
        quizzes: List<Quiz>,
        taxons: List<TaxonMetadata>,
        now: Long,
        policy: TaxonCachePolicy = TaxonCachePolicy(),
    )

    /**
     * Adds [quizzes], a next page in the order of the server, to the cached feed.
     * [firstPosition] is the position in the feed of the first quiz of the page.
     */
    suspend fun addFeedPage(
        quizzes: List<Quiz>,
        firstPosition: Int,
        taxons: List<TaxonMetadata>,
        now: Long,
        policy: TaxonCachePolicy = TaxonCachePolicy(),
    )
}
