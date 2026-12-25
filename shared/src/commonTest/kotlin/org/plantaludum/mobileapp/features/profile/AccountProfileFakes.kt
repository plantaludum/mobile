package org.plantaludum.mobileapp.features.profile

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus
import org.plantaludum.api.sdk.model.OwnUserProfileDtoOut
import org.plantaludum.api.sdk.model.UserQuizStatisticsDayDtoOut
import org.plantaludum.api.sdk.model.UserQuizStatisticsDtoOut
import org.plantaludum.mobileapp.core.database.profile.AccountProfileDao
import org.plantaludum.mobileapp.core.database.profile.AccountProfileEntity
import org.plantaludum.mobileapp.core.domain.DataError
import org.plantaludum.mobileapp.core.domain.EmptyResult
import org.plantaludum.mobileapp.core.domain.Result
import org.plantaludum.mobileapp.features.profile.data.AccountProfileRemoteDataSource
import org.plantaludum.mobileapp.features.profile.domain.AccountProfile
import org.plantaludum.mobileapp.features.profile.domain.AccountProfileRepository
import org.plantaludum.mobileapp.features.profile.domain.AccountWeekDay
import kotlin.time.Instant

/** The Monday of the week of the tests, as [localTime] counts it. */
internal val MONDAY = LocalDate(2026, 12, 21)

/** The rows of `account_profile` in memory, with the rules of the real queries, which `iosTest` checks on Room. */
internal class FakeAccountProfileDao : AccountProfileDao {
    val rows = MutableStateFlow<Map<String, AccountProfileEntity>>(emptyMap())
    var fails = false

    override fun observe(subject: String): Flow<AccountProfileEntity?> = rows.map { it[subject] }.distinctUntilChanged()

    override fun observeAvatarUrl(subject: String): Flow<String?> = rows.map { it[subject]?.avatarUrl }.distinctUntilChanged()

    override suspend fun upsert(profile: AccountProfileEntity) {
        if (fails) error("disk full")
        rows.update { it + (profile.subject to profile) }
    }
}

internal fun ownProfileDto(
    id: String = "user-a",
    memberSince: String? = "2026-03-14T09:30:00Z",
    avatarUrl: String? = "/api/v1/user-profiles/$id/avatar?v=1",
) = OwnUserProfileDtoOut(id = id, username = "alex", memberSince = memberSince, avatarUrl = avatarUrl)

internal fun statisticsDto(completed: Int = 12, monday: LocalDate = MONDAY, counts: List<Int> = listOf(1, 0, 0, 2, 0, 0, 0)) =
    UserQuizStatisticsDtoOut(
        completedGameCount = completed,
        week = counts.mapIndexed { day, count -> UserQuizStatisticsDayDtoOut(monday.plus(DatePeriod(days = day)).toString(), count) },
    )

/** Scripted server: each endpoint has its own answer, and [beforeAnswer] runs inside each request. */
internal class FakeAccountProfileRemote : AccountProfileRemoteDataSource {
    var profile: Result<OwnUserProfileDtoOut, DataError.Remote> = Result.Success(ownProfileDto())
    var statistics: Result<UserQuizStatisticsDtoOut, DataError.Remote> = Result.Success(statisticsDto())
    var profileCalls = 0
    val timeZones = mutableListOf<String>()
    var beforeProfile: suspend () -> Unit = {}
    var beforeStatistics: suspend () -> Unit = {}

    override suspend fun ownProfile(): Result<OwnUserProfileDtoOut, DataError.Remote> {
        profileCalls++
        beforeProfile()
        return profile
    }

    override suspend fun statistics(timeZone: String): Result<UserQuizStatisticsDtoOut, DataError.Remote> {
        timeZones += timeZone
        beforeStatistics()
        return statistics
    }
}

internal fun accountProfile(
    memberSince: Instant? = parisTime(2026, 3, 14, hour = 10, minute = 30),
    completed: Int = 12,
    monday: LocalDate = MONDAY,
    counts: List<Int> = listOf(1, 0, 0, 2, 0, 0, 0),
    avatarUrl: String? = null,
) = AccountProfile(
    memberSince = memberSince,
    completedGameCount = completed,
    week = counts.mapIndexed { day, count -> AccountWeekDay(monday.plus(DatePeriod(days = day)), count) },
    fetchedAt = localTime(WED),
    avatarUrl = avatarUrl,
)

/** [kept] is what the device holds; [onRefresh] is the request, which may change [kept] as the real one does. */
internal class FakeAccountProfileRepository : AccountProfileRepository {
    val kept = MutableStateFlow<AccountProfile?>(null)
    var refreshCalls = 0
    var onRefresh: suspend () -> EmptyResult<DataError> = { Result.Success(Unit) }

    override fun observe(): Flow<AccountProfile?> = kept

    override suspend fun refresh(): EmptyResult<DataError> {
        refreshCalls++
        return onRefresh()
    }
}
