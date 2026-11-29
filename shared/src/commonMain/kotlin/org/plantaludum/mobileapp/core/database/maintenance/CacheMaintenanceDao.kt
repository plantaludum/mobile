package org.plantaludum.mobileapp.core.database.maintenance

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Transaction

/**
 * Purges the cache-policy tables. This is the single place that knows what is disposable:
 * only `cache` tables are listed here, never durable ones. Called on logout.
 */
@Dao
interface CacheMaintenanceDao {

    @Query("DELETE FROM quiz")
    suspend fun clearQuizzes()

    @Query("DELETE FROM taxon")
    suspend fun clearTaxons()

    // Deleting quiz + taxon cascades quiz_taxon_cross_ref away.
    @Transaction
    suspend fun clearCache() {
        clearQuizzes()
        clearTaxons()
    }
}
