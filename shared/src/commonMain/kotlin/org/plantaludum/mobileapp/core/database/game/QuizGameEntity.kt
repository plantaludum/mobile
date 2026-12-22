package org.plantaludum.mobileapp.core.database.game

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Policy: durable. One game played on this device, never purged by `CacheMaintenanceDao`, so that
 * it survives sign-out and the clearing of the cached quizzes. It has no foreign key to `quiz` or
 * `taxon`, which are cache tables: the row carries everything needed to show and resume the game.
 */
@Entity(tableName = "quiz_game", indices = [Index("status", "endedAt")])
data class QuizGameEntity(
    /** UUID created on the device, so that sending the same game twice cannot record it twice. */
    @PrimaryKey val id: String,
    val quizId: String,
    val quizName: String,
    /** Account (OIDC subject) signed in when the game started; null for a game without an account. */
    val ownerSubject: String?,
    /** One of [QuizGameStatus]. */
    val status: String,
    /** Settings of the game, in the text format owned by the game feature. */
    val settings: String,
    val questionCount: Int,
    /** Question reached, from 0; equal to [questionCount] once the result is shown. */
    val questionIndex: Int,
    val rightCount: Int,
    /** Epoch milliseconds, as [updatedAt] and [endedAt]. */
    val startedAt: Long,
    val updatedAt: Long,
    /** Set when the game is completed or abandoned. */
    val endedAt: Long?,
    /** Time spent on the questions before the current one. */
    val elapsedMs: Long,
    /** Time spent on the current question. */
    val questionElapsedMs: Long,
    /** Photo shown in lists, with its credit, so that a list never reads [contentJson]. */
    val photoJson: String?,
    /** Plants and questions of the game, serialized by the game feature. */
    val contentJson: String,
    /** Outcome of each question answered so far, serialized by the game feature. */
    val outcomesJson: String,
    /**
     * One of [QuizGameSyncStatus]. The default is pending, so that a game finished before this
     * column existed is sent too.
     */
    @ColumnInfo(defaultValue = QuizGameSyncStatus.PENDING) val syncStatus: String = QuizGameSyncStatus.PENDING,
)

/** Values of [QuizGameEntity.status]. The queries of `QuizGameDao` repeat them as SQL literals. */
object QuizGameStatus {
    const val IN_PROGRESS = "IN_PROGRESS"
    const val COMPLETED = "COMPLETED"
    const val ABANDONED = "ABANDONED"
}

/** Values of [QuizGameEntity.syncStatus]: whether the account has the game. */
object QuizGameSyncStatus {
    const val PENDING = "PENDING"
    const val SENT = "SENT"

    /** The server refused the game for good, so it is never sent again. */
    const val REFUSED = "REFUSED"
}

/** The columns that a list shows, without the content of the game. */
data class QuizGameSummary(
    val id: String,
    val quizId: String,
    val quizName: String,
    val settings: String,
    val questionCount: Int,
    val rightCount: Int,
    val endedAt: Long?,
    val photoJson: String?,
)

/** What is counted from a completed game: when it ended and what it asked. */
data class CompletedQuizGame(
    val endedAt: Long?,
    val contentJson: String,
    val outcomesJson: String,
)
