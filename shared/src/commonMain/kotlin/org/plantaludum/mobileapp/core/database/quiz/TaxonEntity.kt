package org.plantaludum.mobileapp.core.database.quiz

import androidx.room.Entity
import androidx.room.PrimaryKey

/** Policy: cache (TTL, purgeable, cleared on logout). Shared across quizzes. */
@Entity(tableName = "taxon")
data class TaxonEntity(
    @PrimaryKey val taxonId: Long,
    val scientificName: String,
    val commonName: String?,
    val imageUrl: String?,
    val cachedAt: Long,
)
