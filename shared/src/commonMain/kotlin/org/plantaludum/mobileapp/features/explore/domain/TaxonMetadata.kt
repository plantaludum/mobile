package org.plantaludum.mobileapp.features.explore.domain

/**
 * Everything the app knows about one taxon, as stored in the long-lived taxon cache.
 *
 * NQ3=C: all useful metadata is cached (names, classification, preview image and its
 * attribution) so neither Plantaludum nor GBIF is queried again while the entry is fresh.
 * `cachedAt` drives the 30-day TTL; `lastAccessedAt` drives LRU eviction.
 */
data class TaxonMetadata(
    val taxonId: String,
    val scientificName: String,
    val vernacularName: String?,
    /** Language requested when the entry was fetched; null when unknown. */
    val vernacularLanguage: String?,
    val imageUrl: String?,
    val attributionText: String?,
    val licenseType: String?,
    /** A1: classification is kept as a JSON blob so the cache can absorb contract growth. */
    val classificationJson: String?,
    /** Remaining plant metadata (preview type/title, pinned observations) as a JSON blob. */
    val metadataJson: String?,
    val cachedAt: Long,
)
