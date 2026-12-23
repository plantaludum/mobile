package org.plantaludum.mobileapp.features.profile.domain

import kotlinx.datetime.DatePeriod
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import org.plantaludum.mobileapp.features.`quiz-play`.domain.FinishedGame
import kotlin.time.Instant

/** How much was played on one day of the week card. */
enum class DayActivity {
    /** No finished game. */
    EMPTY,

    /** One finished game. */
    LIGHT,

    /** Two finished games or more. */
    STRONG,
}

fun dayActivity(finishedGames: Int): DayActivity = when {
    finishedGames <= 0 -> DayActivity.EMPTY
    finishedGames == 1 -> DayActivity.LIGHT
    else -> DayActivity.STRONG
}

const val DAYS_PER_WEEK = 7

/** What the profile of a guest counts from the games finished on the device. */
data class GuestFigures(
    val finishedGames: Int,
    /** The finished games of each day of the current week, from Monday to Sunday. */
    val week: List<Int>,
) {
    val activeDays: Int get() = week.count { it > 0 }
}

/** The Monday of the week of this date, the week running from Monday to Sunday. */
fun LocalDate.mondayOfWeek(): LocalDate = minus(dayOfWeek.isoDayNumber - 1, DateTimeUnit.DAY)

/**
 * The figures of [games] as seen at [now] in [zone]. A game counts on the local date it ended.
 * The week starts on Monday whatever the locale of the device, as the mockup does and as both
 * languages of the app do.
 */
fun guestFigures(games: List<FinishedGame>, now: Instant, zone: TimeZone): GuestFigures {
    val monday = now.toLocalDateTime(zone).date.mondayOfWeek()
    val gamesPerDate: Map<LocalDate, Int> = games
        .groupingBy { Instant.fromEpochMilliseconds(it.endedAt).toLocalDateTime(zone).date }
        .eachCount()
    return GuestFigures(
        finishedGames = games.size,
        week = List(DAYS_PER_WEEK) { day -> gamesPerDate[monday.plus(DatePeriod(days = day))] ?: 0 },
    )
}
