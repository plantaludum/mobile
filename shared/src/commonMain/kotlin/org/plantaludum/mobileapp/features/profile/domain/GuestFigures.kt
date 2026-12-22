package org.plantaludum.mobileapp.features.profile.domain

import org.plantaludum.mobileapp.core.domain.LocalTimeZone
import org.plantaludum.mobileapp.core.domain.dayNumber
import org.plantaludum.mobileapp.features.`quiz-play`.domain.FinishedGame

/** How much was played on one day of the week card. */
enum class DayActivity {
    /** No finished game. */
    EMPTY,

    /** One finished game. */
    LIGHT,

    /** Two finished games or more. */
    STRONG,
}

const val DAYS_PER_WEEK = 7

/** What the profile of a guest counts from the games finished on the device. */
data class GuestFigures(
    val finishedGames: Int,
    val speciesEncountered: Int,
    /** The current week, from Monday to Sunday. */
    val week: List<DayActivity>,
) {
    val activeDays: Int get() = week.count { it != DayActivity.EMPTY }
}

// 1970-01-01, the day 0, was a Thursday.
private const val DAYS_FROM_MONDAY_TO_DAY_ZERO = 3L

/**
 * The figures of [games] as seen at [nowMillis] in [zone]. A game counts on the local day it
 * ended. The week starts on Monday whatever the locale of the device, as the mockup does and as
 * both languages of the app do.
 */
fun guestFigures(games: List<FinishedGame>, nowMillis: Long, zone: LocalTimeZone): GuestFigures {
    val today = zone.dayNumber(nowMillis)
    val monday = today - (today + DAYS_FROM_MONDAY_TO_DAY_ZERO).mod(DAYS_PER_WEEK)
    val gamesPerDay = games.groupingBy { zone.dayNumber(it.endedAt) }.eachCount()
    return GuestFigures(
        finishedGames = games.size,
        speciesEncountered = games.flatMapTo(mutableSetOf()) { it.speciesIds }.size,
        week = List(DAYS_PER_WEEK) { day ->
            when (gamesPerDay[monday + day] ?: 0) {
                0 -> DayActivity.EMPTY
                1 -> DayActivity.LIGHT
                else -> DayActivity.STRONG
            }
        },
    )
}
