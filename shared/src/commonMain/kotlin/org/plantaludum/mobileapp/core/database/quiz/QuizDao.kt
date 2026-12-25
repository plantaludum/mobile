package org.plantaludum.mobileapp.core.database.quiz

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert

@Dao
interface QuizDao {

    /**
     * The order in which the server returned the quizzes. The app does not know the ranking rule
     * of the feed, so it must not sort the cache by another column first. The creation date and
     * the id only order the rows that share a position, which are the rows cached before schema v13.
     */
    @Transaction
    @Query("SELECT * FROM quiz ORDER BY feedPosition ASC, createdAt DESC, id ASC")
    suspend fun getQuizzesWithTaxons(): List<QuizWithTaxons>

    @Upsert
    suspend fun upsertTaxons(taxons: List<TaxonEntity>)

    // Insert-or-update that never clobbers the locally-set isFavorite flag.
    @Query(
        "INSERT INTO quiz(id, name, isFavorite, cachedAt, createdAt, authorName, isOfficial, authorId, feedPosition) " +
            "VALUES(:id, :name, 0, :cachedAt, :createdAt, :authorName, :isOfficial, :authorId, :feedPosition) " +
            "ON CONFLICT(id) DO UPDATE SET name = :name, cachedAt = :cachedAt, createdAt = :createdAt, " +
            "authorName = :authorName, isOfficial = :isOfficial, authorId = :authorId, feedPosition = :feedPosition"
    )
    suspend fun upsertQuizKeepingFavorite(
        id: String,
        name: String,
        cachedAt: Long,
        createdAt: String,
        authorName: String?,
        isOfficial: Boolean,
        authorId: String?,
        feedPosition: Int,
    )

    // Drop quizzes that left the feed, but keep favorited ones for offline. Cascades their cross-refs.
    @Query("DELETE FROM quiz WHERE id NOT IN (:keepIds) AND isFavorite = 0")
    suspend fun deleteStaleQuizzes(keepIds: List<String>)

    @Query("DELETE FROM quiz_taxon_cross_ref WHERE quizId IN (:quizIds)")
    suspend fun deleteCrossRefsFor(quizIds: List<String>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCrossRefs(refs: List<QuizTaxonCrossRef>)

    @Query("SELECT * FROM taxon WHERE taxonId IN (:taxonIds)")
    suspend fun getTaxons(taxonIds: List<String>): List<TaxonEntity>

    @Query("SELECT COUNT(*) FROM taxon")
    suspend fun countTaxons(): Int

    /** Marks [taxonIds] as recently read, for LRU eviction. */
    @Query("UPDATE taxon SET lastAccessedAt = :now WHERE taxonId IN (:taxonIds)")
    suspend fun touchTaxons(taxonIds: List<String>, now: Long)

    /** Evicts the [count] least recently accessed taxons (LRU bound). */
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
        quizzes.forEach { it.upsertKeepingFavorite() }
        deleteCrossRefsFor(keep)
        insertCrossRefs(crossRefs)
    }

    /** Adds a next page to the current feed: the quizzes of the pages loaded before stay as they are. */
    @Transaction
    suspend fun addToFeed(
        quizzes: List<QuizEntity>,
        taxons: List<TaxonEntity>,
        crossRefs: List<QuizTaxonCrossRef>,
    ) {
        upsertTaxons(taxons)
        quizzes.forEach { it.upsertKeepingFavorite() }
        deleteCrossRefsFor(quizzes.map { it.id })
        insertCrossRefs(crossRefs)
    }

    private suspend fun QuizEntity.upsertKeepingFavorite() =
        upsertQuizKeepingFavorite(id, name, cachedAt, createdAt, authorName, isOfficial, authorId, feedPosition)
}
