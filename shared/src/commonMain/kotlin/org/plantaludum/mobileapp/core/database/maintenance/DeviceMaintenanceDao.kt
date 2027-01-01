package org.plantaludum.mobileapp.core.database.maintenance

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Transaction

/**
 * Empties every table of the database, the durable ones included. Called when the account of
 * the device was deleted: nothing of it may stay, as after a new installation.
 *
 * A table added to the database needs its query here and its call in [clearEverything].
 * `DeviceWipeStoreTest` fails for a table that this DAO leaves with a row.
 */
@Dao
interface DeviceMaintenanceDao {

    @Query("DELETE FROM quiz_taxon_cross_ref")
    suspend fun clearQuizTaxonCrossRefs()

    @Query("DELETE FROM quiz")
    suspend fun clearQuizzes()

    @Query("DELETE FROM taxon")
    suspend fun clearTaxons()

    @Query("DELETE FROM favorite_quiz")
    suspend fun clearFavorites()

    @Query("DELETE FROM favorite_pending_op")
    suspend fun clearFavoritePendingOps()

    @Query("DELETE FROM quiz_game")
    suspend fun clearGames()

    @Query("DELETE FROM seen_photo")
    suspend fun clearSeenPhotos()

    @Query("DELETE FROM account_profile")
    suspend fun clearAccountProfiles()

    @Query("DELETE FROM account_profile_section")
    suspend fun clearAccountProfileSections()

    @Query("DELETE FROM species_detail_cache")
    suspend fun clearSpeciesDetails()

    @Transaction
    suspend fun clearEverything() {
        clearQuizTaxonCrossRefs()
        clearQuizzes()
        clearTaxons()
        clearFavorites()
        clearFavoritePendingOps()
        clearGames()
        clearSeenPhotos()
        clearAccountProfiles()
        clearAccountProfileSections()
        clearSpeciesDetails()
    }
}
