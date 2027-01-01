package org.plantaludum.mobileapp.core.database.species

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * The last answers received for the detail of one species. A cache table: the sign-out purge
 * erases it.
 *
 * Each read of a species detail has its own column because each has its own request: one may be
 * kept while another failed. The contents are written and read by the species detail feature.
 */
@Entity(tableName = "species_detail_cache")
data class SpeciesDetailEntity(
    @PrimaryKey val taxonId: String,
    /** Language tag the four contents were requested in. A row never mixes two languages. */
    val language: String,
    val taxonJson: String? = null,
    val namesJson: String? = null,
    val descriptionJson: String? = null,
    /** The first page of the photos only. */
    val photosJson: String? = null,
    /** Epoch milliseconds. */
    val cachedAt: Long,
    /** Epoch milliseconds of the last time the detail was opened. */
    val lastAccessedAt: Long,
)
