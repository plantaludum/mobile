package org.plantaludum.mobileapp.core.database.favorite

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Policy: durable. A like or unlike still to send to the server for [subject]. The primary key
 * keeps one operation per quiz, so a new toggle replaces the previous one (last action wins).
 */
@Entity(tableName = "favorite_pending_op")
data class FavoritePendingOpEntity(
    @PrimaryKey val quizId: String,
    val subject: String,
    /** Wanted server state: true = like, false = unlike. */
    val liked: Boolean,
    /** Send order (FIFO). */
    val queuedAt: Long,
)
