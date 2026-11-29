package org.plantaludum.mobileapp.core.database.quiz

import androidx.room.Entity
import androidx.room.PrimaryKey

/** Policy: cache (TTL, purgeable, cleared on logout). isFavorite is preserved across feed refetches. */
@Entity(tableName = "quiz")
data class QuizEntity(
    @PrimaryKey val id: String,
    val name: String,
    val isFavorite: Boolean,
    val cachedAt: Long,
    /** Server creation time (ISO-8601); orders the cache like the default API sort. */
    val createdAt: String = "",
)
