package org.plantaludum.mobileapp.core.database.favorite

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Policy: durable. A favorite quiz of this device, never purged by `CacheMaintenanceDao`, so that
 * it survives logout and cache eviction.
 *
 * The snapshot columns let the anonymous favorites screen render a card without the network and
 * without the taxon cache, which logout also clears. [name] is null when no snapshot is known yet
 * (a favorite pulled from the server before its card was ever shown on this device).
 */
@Entity(tableName = "favorite_quiz")
data class FavoriteQuizEntity(
    @PrimaryKey val quizId: String,
    /** ISO-8601 time of the like; orders the local list, most recent first. */
    val likedAt: String,
    /** Account (OIDC subject) the favorite belongs to; null for a favorite made anonymously. */
    val ownerSubject: String?,
    val name: String? = null,
    val createdAt: String? = null,
    val authorName: String? = null,
    val isOfficial: Boolean = false,
    /** Species with image and attribution, serialized by the favorites feature. */
    val speciesJson: String? = null,
    /** Id of the author of a community quiz; null for another quiz, and on snapshots stored before schema v11. */
    val authorId: String? = null,
)
