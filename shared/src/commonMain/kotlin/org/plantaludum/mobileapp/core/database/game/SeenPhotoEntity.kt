package org.plantaludum.mobileapp.core.database.game

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Policy: durable. One photo that a game showed on this device, never purged by
 * `CacheMaintenanceDao`. It has no account, so that the photos seen as a guest still count after a
 * sign-in, and no foreign key to `taxon`, which is a cache table.
 */
@Entity(tableName = "seen_photo", indices = [Index("taxonId", "seenAt")])
data class SeenPhotoEntity(
    @PrimaryKey val photoId: Long,
    val taxonId: String,
    /** Epoch milliseconds of the last time the photo was seen. */
    val seenAt: Long,
)
