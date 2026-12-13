package org.plantaludum.mobileapp.features.explore.data.repository

import org.plantaludum.api.sdk.model.QuizSpeciesDtoOut
import org.plantaludum.mobileapp.features.explore.data.local.QuizLocalDataSource
import org.plantaludum.mobileapp.features.explore.data.mappers.toTaxonMetadata
import org.plantaludum.mobileapp.features.explore.domain.TaxonCachePolicy
import org.plantaludum.mobileapp.features.explore.domain.TaxonMetadata

/**
 * Merges the taxon metadata carried by a page with the local cache.
 *
 * One rule for every path that renders quiz cards (feed and search):
 * - fresh cache entry → served as-is (no redundant fetch, TTL not reset);
 * - missing/stale entry → refreshed from the payload;
 * - stale entry with no payload taxon → served stale rather than failing the card.
 *
 * The cache is only read here; writing stays with the feed's `replaceFeed`.
 */
class TaxonMetadataResolver(
    private val quizLocalDataSource: QuizLocalDataSource,
) {
    suspend fun resolve(
        species: List<QuizSpeciesDtoOut>,
        now: Long,
        policy: TaxonCachePolicy,
    ): Map<String, TaxonMetadata> {
        val taxonIds = species.map { it.taxonId }.distinct()
        if (taxonIds.isEmpty()) return emptyMap()

        val fromPayload = species.mapNotNull { it.toTaxonMetadata(now) }.associateBy { it.taxonId }
        val fromCache = quizLocalDataSource.getTaxons(taxonIds).associateBy { it.taxonId }

        return taxonIds.mapNotNull { taxonId ->
            val cached = fromCache[taxonId]
            val fresh = cached != null && now < cached.cachedAt + policy.ttlMillis
            when {
                fresh -> cached
                fromPayload[taxonId] != null -> fromPayload.getValue(taxonId)
                else -> cached
            }
        }.associateBy { it.taxonId }
    }
}
