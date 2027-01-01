package org.plantaludum.mobileapp.core.database.maintenance

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Transaction

/**
 * Purges the cache-policy tables. This is the single place that knows what is disposable:
 * only `cache` tables are listed here, never durable ones. Called on logout.
 *
 * The durable tables stay out of it: `favorite_quiz` and `favorite_pending_op`, `quiz_game`,
 * whose games must survive a sign-out so that the player finds them at the next sign-in, and
 * `seen_photo`, which has no account.
 */
@Dao
interface CacheMaintenanceDao {

    @Query("DELETE FROM quiz")
    suspend fun clearQuizzes()

    @Query("DELETE FROM taxon")
    suspend fun clearTaxons()

    @Query("DELETE FROM account_profile")
    suspend fun clearAccountProfiles()

    @Query("DELETE FROM account_profile_section")
    suspend fun clearAccountProfileSections()

    @Query("DELETE FROM species_detail_cache")
    suspend fun clearSpeciesDetails()

    // Deleting quiz + taxon cascades quiz_taxon_cross_ref away.
    @Transaction
    suspend fun clearCache() {
        clearQuizzes()
        clearTaxons()
        clearAccountProfiles()
        clearAccountProfileSections()
        clearSpeciesDetails()
    }
}
