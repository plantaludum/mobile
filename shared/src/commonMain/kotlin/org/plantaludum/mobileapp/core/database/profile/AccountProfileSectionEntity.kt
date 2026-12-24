package org.plantaludum.mobileapp.core.database.profile

import androidx.room.Entity

/**
 * The last content received for one section of the profile of an account. A cache table: the
 * sign-out purge erases it, and a row is only ever read by its [subject].
 *
 * Each section has its own row because each has its own request: one may be kept while the other
 * failed.
 */
@Entity(tableName = "account_profile_section", primaryKeys = ["subject", "section"])
data class AccountProfileSectionEntity(
    val subject: String,
    /** One of [AccountProfileSection], by its name. */
    val section: String,
    /** Written and read by the feature that owns the section. */
    val contentJson: String,
    /** Epoch milliseconds. */
    val fetchedAt: Long,
)

/** The sections kept in `account_profile_section`. A name is written in the rows: never rename one. */
enum class AccountProfileSection { MY_QUIZZES, LAST_GAMES }
