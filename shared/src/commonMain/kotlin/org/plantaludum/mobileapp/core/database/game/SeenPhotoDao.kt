package org.plantaludum.mobileapp.core.database.game

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert

@Dao
interface SeenPhotoDao {

    @Upsert
    suspend fun upsert(photo: SeenPhotoEntity)

    /** Keeps the [limit] photos of [taxonId] seen last. */
    @Query(
        "DELETE FROM seen_photo WHERE taxonId = :taxonId AND photoId NOT IN (" +
            "SELECT photoId FROM seen_photo WHERE taxonId = :taxonId ORDER BY seenAt DESC, photoId DESC LIMIT :limit)",
    )
    suspend fun deleteBeyondLatest(taxonId: String, limit: Int)

    /** From the oldest seen to the latest. */
    @Query("SELECT * FROM seen_photo WHERE taxonId IN (:taxonIds) ORDER BY seenAt, photoId")
    suspend fun getSeen(taxonIds: List<String>): List<SeenPhotoEntity>

    /** A photo seen again keeps one row, with its latest time. */
    @Transaction
    suspend fun markSeen(photo: SeenPhotoEntity, limit: Int) {
        upsert(photo)
        deleteBeyondLatest(photo.taxonId, limit)
    }
}
