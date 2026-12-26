package org.plantaludum.mobileapp.core.database.favorite

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface FavoriteDao {

    @Query("SELECT quizId FROM favorite_quiz")
    fun observeFavoriteIds(): Flow<List<String>>

    @Query("SELECT * FROM favorite_quiz ORDER BY likedAt DESC, quizId ASC")
    fun observeFavorites(): Flow<List<FavoriteQuizEntity>>

    @Query("SELECT * FROM favorite_quiz ORDER BY likedAt DESC, quizId ASC")
    suspend fun getFavorites(): List<FavoriteQuizEntity>

    @Query("SELECT * FROM favorite_quiz WHERE quizId = :quizId")
    suspend fun getFavorite(quizId: String): FavoriteQuizEntity?

    @Upsert
    suspend fun upsertFavorite(favorite: FavoriteQuizEntity)

    @Query("DELETE FROM favorite_quiz WHERE quizId = :quizId")
    suspend fun deleteFavorite(quizId: String)

    @Query(
        "UPDATE favorite_quiz SET name = :name, createdAt = :createdAt, authorName = :authorName, " +
            "isOfficial = :isOfficial, speciesJson = :speciesJson, authorId = :authorId WHERE quizId = :quizId"
    )
    suspend fun updateSnapshot(
        quizId: String,
        name: String?,
        createdAt: String?,
        authorName: String?,
        isOfficial: Boolean,
        speciesJson: String?,
        authorId: String?,
    )

    @Query("SELECT * FROM favorite_pending_op WHERE subject = :subject ORDER BY queuedAt ASC, quizId ASC")
    suspend fun getPendingOps(subject: String): List<FavoritePendingOpEntity>

    @Query("SELECT quizId FROM favorite_pending_op")
    suspend fun getPendingQuizIds(): List<String>

    @Query("SELECT MAX(queuedAt) FROM favorite_pending_op")
    suspend fun getLastQueuedAt(): Long?

    @Upsert
    suspend fun upsertPendingOp(op: FavoritePendingOpEntity)

    @Query("SELECT * FROM favorite_pending_op WHERE quizId = :quizId")
    suspend fun getPendingOp(quizId: String): FavoritePendingOpEntity?

    @Query("DELETE FROM favorite_pending_op WHERE quizId = :quizId")
    suspend fun deletePendingOp(quizId: String)

    @Transaction
    suspend fun forget(quizId: String) {
        deletePendingOp(quizId)
        deleteFavorite(quizId)
    }

    /**
     * Closes [sent] once the server answered. Nothing happens if a newer toggle replaced the
     * operation while the request was in flight (other wanted state or other account), so that
     * the newer action is still sent. [dropFavorite] also removes the favorite, for a like the
     * server refused.
     */
    @Transaction
    suspend fun completePendingOp(sent: FavoritePendingOpEntity, dropFavorite: Boolean) {
        val current = getPendingOp(sent.quizId) ?: return
        if (current.subject != sent.subject || current.liked != sent.liked) return
        deletePendingOp(sent.quizId)
        if (dropFavorite) deleteFavorite(sent.quizId)
    }

    /**
     * Flips the favorite state of [favorite]'s quiz and returns the new state. A signed-in [subject]
     * queues the matching server operation. Removing a favorite made under an account while
     * anonymous still queues the unlike for that account, so it is replayed at its next sign-in.
     */
    @Transaction
    suspend fun toggle(favorite: FavoriteQuizEntity, subject: String?, queuedAt: Long): Boolean {
        deletePendingOp(favorite.quizId)
        val existing = getFavorite(favorite.quizId)
        return if (existing == null) {
            upsertFavorite(favorite.copy(ownerSubject = subject))
            if (subject != null) upsertPendingOp(FavoritePendingOpEntity(favorite.quizId, subject, true, queuedAt))
            true
        } else {
            deleteFavorite(favorite.quizId)
            val owner = subject ?: existing.ownerSubject
            if (owner != null) upsertPendingOp(FavoritePendingOpEntity(favorite.quizId, owner, false, queuedAt))
            false
        }
    }

    /**
     * Aligns the store with the [serverLikes] (quiz id to ISO like time) of [subject]; the server
     * wins. Quizzes with a pending operation are left alone so that no local action is lost.
     * Favorites of another account are dropped and never pushed to [subject]. Anonymous favorites
     * missing on the server are attached to [subject] and queued as likes, oldest first.
     */
    @Transaction
    suspend fun reconcile(subject: String, serverLikes: Map<String, String>, queuedAtStart: Long) {
        val pending = getPendingQuizIds().toSet()
        val local = getFavorites().filter { it.quizId !in pending }
        local.forEach { row ->
            val otherAccount = row.ownerSubject != null && row.ownerSubject != subject
            val goneFromServer = row.ownerSubject == subject && row.quizId !in serverLikes
            if (otherAccount || goneFromServer) deleteFavorite(row.quizId)
        }
        serverLikes.filterKeys { it !in pending }.forEach { (quizId, likedAt) ->
            val existing = getFavorite(quizId)
            upsertFavorite(
                existing?.copy(ownerSubject = subject, likedAt = likedAt)
                    ?: FavoriteQuizEntity(quizId = quizId, likedAt = likedAt, ownerSubject = subject),
            )
        }
        local.filter { it.ownerSubject == null && it.quizId !in serverLikes }
            .sortedWith(compareBy({ it.likedAt }, { it.quizId }))
            .forEachIndexed { index, row ->
                upsertFavorite(row.copy(ownerSubject = subject))
                upsertPendingOp(FavoritePendingOpEntity(row.quizId, subject, true, queuedAtStart + index))
            }
    }

    /** Refreshes the snapshot of the given quizzes that are already favorites; adds none. */
    @Transaction
    suspend fun rememberSnapshots(snapshots: List<FavoriteQuizEntity>) {
        snapshots.forEach { it.writeSnapshot() }
    }

    /**
     * Stores a page of the server's liked list for [subject]: refreshes known favorites and adds
     * the missing ones, unless a pending operation says otherwise.
     */
    @Transaction
    suspend fun absorbServerPage(subject: String, snapshots: List<FavoriteQuizEntity>) {
        val pending = getPendingQuizIds().toSet()
        snapshots.forEach { snapshot ->
            when {
                getFavorite(snapshot.quizId) != null -> snapshot.writeSnapshot()
                snapshot.quizId !in pending -> upsertFavorite(snapshot.copy(ownerSubject = subject))
            }
        }
    }

    private suspend fun FavoriteQuizEntity.writeSnapshot() =
        updateSnapshot(quizId, name, createdAt, authorName, isOfficial, speciesJson, authorId)
}
