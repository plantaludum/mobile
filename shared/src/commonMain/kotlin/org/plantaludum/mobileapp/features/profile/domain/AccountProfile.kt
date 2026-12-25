package org.plantaludum.mobileapp.features.profile.domain

import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.LocalDate
import org.plantaludum.mobileapp.core.domain.DataError
import org.plantaludum.mobileapp.core.domain.EmptyResult
import kotlin.time.Instant

/** What the server knows of the signed-in account, as last received. */
data class AccountProfile(
    /** Null when the server knows no date. */
    val memberSince: Instant?,
    val completedGameCount: Int,
    /** The days of the week of the server at [fetchedAt], from Monday to Sunday. */
    val week: List<AccountWeekDay>,
    val fetchedAt: Instant,
    /** Absolute address of the avatar image; null when the server gave none. */
    val avatarUrl: String? = null,
)

data class AccountWeekDay(val date: LocalDate, val completedGameCount: Int)

/**
 * The finished games of each day of the week that starts on [monday], or null when [week] is
 * another week or is not a whole one.
 */
fun AccountProfile.weekCounts(monday: LocalDate): List<Int>? = week.countsOfWeek(monday)

/**
 * The finished games of each of these days when they are the week that starts on [monday], or
 * null when they are another week or not a whole one.
 */
fun List<AccountWeekDay>.countsOfWeek(monday: LocalDate): List<Int>? =
    takeIf { it.size == DAYS_PER_WEEK && it.first().date == monday }?.map { it.completedGameCount }

interface AccountProfileRepository {
    /**
     * The content kept for the account signed in now, null when there is none or for a guest. It
     * follows a change of account and never gives the content of another one.
     */
    fun observe(): Flow<AccountProfile?>

    /**
     * Asks the server and keeps its answer. Nothing is kept unless the whole content was
     * received. [DataError.Remote.NO_INTERNET] is a missing connection.
     */
    suspend fun refresh(): EmptyResult<DataError>
}
