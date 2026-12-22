package org.plantaludum.mobileapp.core.database.game

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

/**
 * Every query that reads or abandons games takes the current account and keeps the rows that
 * belong to it or to no account. A null `subject` matches only the games without an account,
 * because `ownerSubject = NULL` is never true in SQL.
 */
@Dao
interface QuizGameDao {

    @Insert
    suspend fun insert(game: QuizGameEntity)

    @Query("SELECT * FROM quiz_game WHERE id = :id AND (ownerSubject IS NULL OR ownerSubject = :subject)")
    suspend fun getGame(id: String, subject: String?): QuizGameEntity?

    /** Most recently played first. */
    @Query(
        "SELECT * FROM quiz_game WHERE status = 'IN_PROGRESS' AND (ownerSubject IS NULL OR ownerSubject = :subject) " +
            "ORDER BY updatedAt DESC, id DESC",
    )
    fun observeInProgress(subject: String?): Flow<List<QuizGameEntity>>

    @Query(
        "SELECT * FROM quiz_game WHERE status = 'IN_PROGRESS' AND (ownerSubject IS NULL OR ownerSubject = :subject) " +
            "ORDER BY updatedAt DESC, id DESC",
    )
    suspend fun getInProgress(subject: String?): List<QuizGameEntity>

    /** The last completed game of each quiz, most recently ended first. */
    @Query(
        "SELECT id, quizId, quizName, settings, questionCount, rightCount, endedAt, photoJson FROM quiz_game AS game " +
            "WHERE status = 'COMPLETED' AND (ownerSubject IS NULL OR ownerSubject = :subject) AND NOT EXISTS (" +
            "SELECT 1 FROM quiz_game AS later WHERE later.quizId = game.quizId AND later.status = 'COMPLETED' " +
            "AND (later.ownerSubject IS NULL OR later.ownerSubject = :subject) " +
            "AND (later.endedAt > game.endedAt OR (later.endedAt = game.endedAt AND later.id > game.id))) " +
            "ORDER BY endedAt DESC, id DESC LIMIT :limit",
    )
    fun observeLastCompletedPerQuiz(subject: String?, limit: Int): Flow<List<QuizGameSummary>>

    /** Every completed game, oldest first, with the content that the figures of a profile are counted from. */
    @Query(
        "SELECT endedAt, contentJson, outcomesJson FROM quiz_game " +
            "WHERE status = 'COMPLETED' AND (ownerSubject IS NULL OR ownerSubject = :subject) ORDER BY endedAt, id",
    )
    fun observeCompleted(subject: String?): Flow<List<CompletedQuizGame>>

    @Query(
        "UPDATE quiz_game SET status = 'ABANDONED', endedAt = :now, updatedAt = :now " +
            "WHERE status = 'IN_PROGRESS' AND (ownerSubject IS NULL OR ownerSubject = :subject)",
    )
    suspend fun abandonInProgress(subject: String?, now: Long)

    @Query("UPDATE quiz_game SET status = 'ABANDONED', endedAt = :now, updatedAt = :now WHERE id = :id AND status = 'IN_PROGRESS'")
    suspend fun abandon(id: String, now: Long)

    /**
     * Writes the progress of a game in progress. A game that is already completed or abandoned is
     * left alone, so that a late save cannot bring it back.
     */
    @Query(
        "UPDATE quiz_game SET status = :status, questionIndex = :questionIndex, rightCount = :rightCount, " +
            "updatedAt = :updatedAt, endedAt = :endedAt, elapsedMs = :elapsedMs, questionElapsedMs = :questionElapsedMs, " +
            "photoJson = :photoJson, outcomesJson = :outcomesJson WHERE id = :id AND status = 'IN_PROGRESS'",
    )
    suspend fun updateProgress(
        id: String,
        status: String,
        questionIndex: Int,
        rightCount: Int,
        updatedAt: Long,
        endedAt: Long?,
        elapsedMs: Long,
        questionElapsedMs: Long,
        photoJson: String?,
        outcomesJson: String,
    )

    /**
     * Starts [game] as the only game in progress of its account: the games in progress that this
     * account can see are abandoned in the same transaction.
     */
    @Transaction
    suspend fun start(game: QuizGameEntity) {
        abandonInProgress(game.ownerSubject, game.startedAt)
        insert(game)
    }
}
