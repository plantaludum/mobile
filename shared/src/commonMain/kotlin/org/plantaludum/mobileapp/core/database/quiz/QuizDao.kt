package org.plantaludum.mobileapp.core.database.quiz

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert

@Dao
interface QuizDao {

    @Transaction
    @Query("SELECT * FROM quiz")
    suspend fun getQuizzesWithTaxons(): List<QuizWithTaxons>

    @Upsert
    suspend fun upsertTaxons(taxons: List<TaxonEntity>)

    // Insert-or-update that never clobbers the locally-set isFavorite flag.
    @Query(
        "INSERT INTO quiz(id, name, isFavorite, cachedAt) VALUES(:id, :name, 0, :cachedAt) " +
            "ON CONFLICT(id) DO UPDATE SET name = :name, cachedAt = :cachedAt"
    )
    suspend fun upsertQuizKeepingFavorite(id: String, name: String, cachedAt: Long)

    // Drop quizzes that left the feed, but keep favorited ones for offline. Cascades their cross-refs.
    @Query("DELETE FROM quiz WHERE id NOT IN (:keepIds) AND isFavorite = 0")
    suspend fun deleteStaleQuizzes(keepIds: List<String>)

    @Query("DELETE FROM quiz_taxon_cross_ref WHERE quizId IN (:quizIds)")
    suspend fun deleteCrossRefsFor(quizIds: List<String>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCrossRefs(refs: List<QuizTaxonCrossRef>)

    /** Replaces the current feed: refreshes taxons, purges non-favorite stale quizzes, relinks. */
    @Transaction
    suspend fun replaceFeed(
        quizzes: List<QuizEntity>,
        taxons: List<TaxonEntity>,
        crossRefs: List<QuizTaxonCrossRef>,
    ) {
        val keep = quizzes.map { it.id }
        upsertTaxons(taxons)
        deleteStaleQuizzes(keep)
        quizzes.forEach { upsertQuizKeepingFavorite(it.id, it.name, it.cachedAt) }
        deleteCrossRefsFor(keep)
        insertCrossRefs(crossRefs)
    }
}
