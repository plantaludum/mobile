package org.plantaludum.mobileapp.core.database.quiz

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert

@Dao
interface QuizDao {

    /** Same order as the default API sort (`createdAt DESC`), with a stable id tie-break. */
    @Transaction
    @Query("SELECT * FROM quiz ORDER BY createdAt DESC, id ASC")
    suspend fun getQuizzesWithTaxons(): List<QuizWithTaxons>

    @Upsert
    suspend fun upsertTaxons(taxons: List<TaxonEntity>)

    // Insert-or-update that never clobbers the locally-set isFavorite flag. EXP-02C: the author
    // name and the official origin are refreshed with the rest of the row (cache v3).
    @Query(
        "INSERT INTO quiz(id, name, isFavorite, cachedAt, createdAt, authorName, isOfficial) " +
            "VALUES(:id, :name, 0, :cachedAt, :createdAt, :authorName, :isOfficial) " +
            "ON CONFLICT(id) DO UPDATE SET name = :name, cachedAt = :cachedAt, createdAt = :createdAt, " +
            "authorName = :authorName, isOfficial = :isOfficial"
    )
    suspend fun upsertQuizKeepingFavorite(
        id: String,
        name: String,
        cachedAt: Long,
        createdAt: String,
        authorName: String?,
        isOfficial: Boolean,
    )

    // Drop quizzes that left the feed, but keep favorited ones for offline. Cascades their cross-refs.
    @Query("DELETE FROM quiz WHERE id NOT IN (:keepIds) AND isFavorite = 0")
    suspend fun deleteStaleQuizzes(keepIds: List<String>)

    @Query("DELETE FROM quiz_taxon_cross_ref WHERE quizId IN (:quizIds)")
    suspend fun deleteCrossRefsFor(quizIds: List<String>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCrossRefs(refs: List<QuizTaxonCrossRef>)

    @Query("SELECT * FROM taxon WHERE taxonId IN (:taxonIds)")
    suspend fun getTaxons(taxonIds: List<Long>): List<TaxonEntity>

    @Query("SELECT COUNT(*) FROM taxon")
    suspend fun countTaxons(): Int

    /** Marks [taxonIds] as recently read, for LRU eviction. */
    @Query("UPDATE taxon SET lastAccessedAt = :now WHERE taxonId IN (:taxonIds)")
    suspend fun touchTaxons(taxonIds: List<Long>, now: Long)

    /** Evicts the [count] least recently accessed taxons (LRU bound, NQ3=C). */
    @Query(
        "DELETE FROM taxon WHERE taxonId IN " +
            "(SELECT taxonId FROM taxon ORDER BY lastAccessedAt ASC, taxonId ASC LIMIT :count)"
    )
    suspend fun deleteLeastRecentlyUsedTaxons(count: Int)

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
        quizzes.forEach { upsertQuizKeepingFavorite(it.id, it.name, it.cachedAt, it.createdAt, it.authorName, it.isOfficial) }
        deleteCrossRefsFor(keep)
        insertCrossRefs(crossRefs)
    }
}
