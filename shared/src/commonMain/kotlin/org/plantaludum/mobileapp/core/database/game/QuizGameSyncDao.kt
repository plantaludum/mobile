package org.plantaludum.mobileapp.core.database.game

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

/**
 * The queries that move the games between the device and an account. Unlike those of
 * [QuizGameDao], they take an account that is never null: a guest sends and restores nothing.
 */
@Dao
interface QuizGameSyncDao {

    /** Gives the completed games played without an account to [subject]. */
    @Query("UPDATE quiz_game SET ownerSubject = :subject WHERE ownerSubject IS NULL AND status = 'COMPLETED'")
    suspend fun adoptCompleted(subject: String)

    /** The completed games of [subject] that its account does not have yet, the oldest first. */
    @Query(
        "SELECT * FROM quiz_game WHERE status = 'COMPLETED' AND syncStatus = 'PENDING' AND ownerSubject = :subject " +
            "ORDER BY endedAt ASC, id ASC",
    )
    suspend fun getPending(subject: String): List<QuizGameEntity>

    @Query("UPDATE quiz_game SET syncStatus = :syncStatus WHERE id = :id")
    suspend fun setSyncStatus(id: String, syncStatus: String)

    /** A game whose id is already on the device is left unchanged. */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertMissing(games: List<QuizGameEntity>)
}
