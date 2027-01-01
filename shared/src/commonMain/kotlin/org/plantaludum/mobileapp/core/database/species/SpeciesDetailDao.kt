package org.plantaludum.mobileapp.core.database.species

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert

@Dao
interface SpeciesDetailDao {

    @Query("SELECT * FROM species_detail_cache WHERE taxonId = :taxonId")
    suspend fun get(taxonId: String): SpeciesDetailEntity?

    @Upsert
    suspend fun upsert(row: SpeciesDetailEntity)

    @Query("UPDATE species_detail_cache SET lastAccessedAt = :now WHERE taxonId = :taxonId")
    suspend fun touch(taxonId: String, now: Long)

    @Query("SELECT COUNT(*) FROM species_detail_cache")
    suspend fun count(): Int

    @Query(
        "DELETE FROM species_detail_cache WHERE taxonId IN " +
            "(SELECT taxonId FROM species_detail_cache ORDER BY lastAccessedAt ASC, taxonId ASC LIMIT :count)",
    )
    suspend fun deleteLeastRecentlyOpened(count: Int)

    /** Removes the rows written before [threshold], in epoch milliseconds. */
    @Query("DELETE FROM species_detail_cache WHERE cachedAt < :threshold")
    suspend fun deleteCachedBefore(threshold: Long)

    /** Writes [row], then keeps at most [maxEntries] rows, the least recently opened leaving first. */
    @Transaction
    suspend fun save(row: SpeciesDetailEntity, maxEntries: Int) {
        upsert(row)
        val excess = count() - maxEntries
        if (excess > 0) deleteLeastRecentlyOpened(excess)
    }
}
