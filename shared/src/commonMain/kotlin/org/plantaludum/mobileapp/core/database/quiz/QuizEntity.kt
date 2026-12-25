package org.plantaludum.mobileapp.core.database.quiz

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

/** Policy: cache (TTL, purgeable, cleared on logout). isFavorite is preserved across feed refetches. */
@Entity(tableName = "quiz")
data class QuizEntity(
    @PrimaryKey val id: String,
    val name: String,
    val isFavorite: Boolean,
    val cachedAt: Long,
    /** Server creation time (ISO-8601); orders the rows that share a [feedPosition]. */
    val createdAt: String = "",
    /** Author username as published by the API; null when unknown, official, or cached before schema v3. */
    val authorName: String? = null,
    /** Official (EDITORIAL) quiz, which drives the badge; false on rows cached before schema v3. */
    val isOfficial: Boolean = false,
    /** Id of the author of a community quiz; null for another quiz, and on rows cached before schema v11. */
    val authorId: String? = null,
    /**
     * Index of the quiz in the feed as the server returned it: page number times page size, plus
     * the index in the page. It is 0 on rows cached before schema v13, until a first page replaces
     * the cached feed.
     */
    @ColumnInfo(defaultValue = "0") val feedPosition: Int = 0,
)
