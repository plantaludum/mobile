package org.plantaludum.mobileapp.core.database.profile

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * The last profile content received for an account. A cache table: the sign-out purge erases it,
 * and a row is only ever read by its [subject].
 */
@Entity(tableName = "account_profile")
data class AccountProfileEntity(
    @PrimaryKey val subject: String,
    /** Epoch milliseconds; null when the server knows no date. */
    val memberSince: Long?,
    val completedGameCount: Int,
    /** The days of the week received, in order, each with its ISO date and its count. */
    val weekJson: String,
    /** Epoch milliseconds. */
    val fetchedAt: Long,
    /** Absolute address of the avatar image; null when the server gave none. */
    val avatarUrl: String? = null,
)
