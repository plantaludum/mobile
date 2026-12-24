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
    /** Author username as published by the API; null when unknown, official, or cached before schema v3. */
    val authorName: String? = null,
    /** Official (EDITORIAL) quiz, which drives the badge; false on rows cached before schema v3. */
    val isOfficial: Boolean = false,
    /** Id of the author of a community quiz; null for another quiz, and on rows cached before schema v11. */
    val authorId: String? = null,
)
