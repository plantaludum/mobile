package org.plantaludum.mobileapp.features.profile.data

import co.touchlab.kermit.Logger
import kotlinx.datetime.LocalDate
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import org.plantaludum.api.sdk.model.OwnUserProfileDtoOut
import org.plantaludum.api.sdk.model.UserQuizStatisticsDtoOut
import org.plantaludum.mobileapp.core.data.absoluteApiUrl
import org.plantaludum.mobileapp.core.database.profile.AccountProfileEntity
import org.plantaludum.mobileapp.features.profile.domain.AccountProfile
import org.plantaludum.mobileapp.features.profile.domain.AccountWeekDay
import kotlin.time.Instant

/** Written in `account_profile.weekJson`: never rename a property, the rows kept would become unreadable. */
@Serializable
private class WeekDayJson(val date: String, val count: Int)

private val weekSerializer = ListSerializer(WeekDayJson.serializer())
private val json = Json { ignoreUnknownKeys = true }

/** Null when a day of the week has no readable date: the answer is then not kept. */
internal fun toEntityOrNull(
    subject: String,
    profile: OwnUserProfileDtoOut,
    statistics: UserQuizStatisticsDtoOut,
    fetchedAt: Instant,
): AccountProfileEntity? {
    if (statistics.week.any { runCatching { LocalDate.parse(it.date) }.isFailure }) return null
    val memberSince = profile.memberSince?.let { text ->
        // A date that cannot be read hides the "Member since" line, and the figures are kept.
        runCatching { Instant.parse(text) }.getOrNull().also { if (it == null) Logger.w { "Member-since date not read: $text" } }
    }
    return AccountProfileEntity(
        subject = subject,
        memberSince = memberSince?.toEpochMilliseconds(),
        completedGameCount = statistics.completedGameCount,
        weekJson = json.encodeToString(weekSerializer, statistics.week.map { WeekDayJson(it.date, it.completedGameCount) }),
        fetchedAt = fetchedAt.toEpochMilliseconds(),
        avatarUrl = absoluteApiUrl(profile.avatarUrl),
    )
}

/** A week that cannot be read is given empty, so that the rest of the row is still shown. */
internal fun AccountProfileEntity.toAccountProfile(): AccountProfile {
    val week = runCatching {
        json.decodeFromString(weekSerializer, weekJson).map { AccountWeekDay(LocalDate.parse(it.date), it.count) }
    }.getOrElse {
        Logger.w(it) { "Week of the account profile not read" }
        emptyList()
    }
    return AccountProfile(
        memberSince = memberSince?.let(Instant::fromEpochMilliseconds),
        completedGameCount = completedGameCount,
        week = week,
        fetchedAt = Instant.fromEpochMilliseconds(fetchedAt),
        avatarUrl = avatarUrl,
    )
}
