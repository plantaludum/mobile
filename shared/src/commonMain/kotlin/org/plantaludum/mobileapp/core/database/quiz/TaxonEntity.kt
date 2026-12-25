package org.plantaludum.mobileapp.core.database.quiz

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Policy: long-lived cache (30-day TTL, LRU-bounded, purgeable, cleared on logout).
 * Shared across quizzes so a plant is fetched once.
 *
 * Stores every taxon metadata the contract exposes. `classificationJson` and
 * `metadataJson` are JSON blobs (A1) so the cache absorbs contract growth without a
 * migration per field.
 */
@Entity(tableName = "taxon")
data class TaxonEntity(
    @PrimaryKey val taxonId: String,
    val scientificName: String,
    /** Legacy column kept for compatibility with the v1 schema; superseded by [vernacularName]. */
    val commonName: String? = null,
    val vernacularName: String? = null,
    /**
     * Languages that were requested when [vernacularName] was fetched, as the primary subtags in the
     * order of preference, joined by commas. It is not the language of the served name: the API can
     * answer in a language further down the list or in English. Null (rows from before v6) is stale
     * for every list.
     */
    val vernacularLanguage: String? = null,
    val imageUrl: String? = null,
    val imageAttributionText: String? = null,
    val imageLicenseType: String? = null,
    val classificationJson: String? = null,
    val metadataJson: String? = null,
    /** Epoch ms of the last refresh; drives the 30-day TTL. */
    val cachedAt: Long,
    /** Epoch ms of the last read; drives LRU eviction. */
    val lastAccessedAt: Long = 0,
)
