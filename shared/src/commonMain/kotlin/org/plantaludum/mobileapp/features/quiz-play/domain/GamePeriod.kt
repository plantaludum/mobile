package org.plantaludum.mobileapp.features.`quiz-play`.domain

import kotlinx.datetime.TimeZone
import kotlinx.datetime.number
import kotlinx.datetime.toLocalDateTime
import org.plantaludum.mobileapp.core.domain.mondayOfWeek
import kotlin.time.Instant

/** The period under which the game history lists a game. Months are numbers from 1 to 12. */
sealed interface GamePeriod {
    /** The current week, from Monday to Sunday, also when it started in the previous month. */
    data object ThisWeek : GamePeriod

    /** The days of the current month before the current week. */
    data class EarlierThisMonth(val month: Int) : GamePeriod

    /** An earlier month. [year] is null for a month of the current year. */
    data class Month(val month: Int, val year: Int?) : GamePeriod
}

/**
 * The period of a game that ended at [endedAt], as seen at [now]. The game belongs to the local
 * date it ended in [zone], so the periods are sets of calendar dates and a clock change moves
 * none of them. A game that ended after [now], as when the clock of the device is late, is of
 * this week.
 */
fun gamePeriod(endedAt: Instant, now: Instant, zone: TimeZone): GamePeriod {
    val ended = endedAt.toLocalDateTime(zone).date
    val today = now.toLocalDateTime(zone).date
    return when {
        ended >= today.mondayOfWeek() -> GamePeriod.ThisWeek
        ended.year == today.year && ended.month == today.month -> GamePeriod.EarlierThisMonth(ended.month.number)
        else -> GamePeriod.Month(ended.month.number, ended.year.takeIf { it != today.year })
    }
}

/** The games of one period, the latest first. */
data class PastGameGroup(val period: GamePeriod, val games: List<PastGame>)

/**
 * [games] under their periods. The list comes from the server with the latest game first, so a
 * period is a run of consecutive games: grouping the list again after a new page extends the last
 * group instead of adding a second title for its period.
 */
fun groupByPeriod(games: List<PastGame>, now: Instant, zone: TimeZone): List<PastGameGroup> {
    val groups = mutableListOf<PastGameGroup>()
    for (game in games) {
        val period = gamePeriod(game.endedAt, now, zone)
        val last = groups.lastOrNull()
        if (last?.period == period) groups[groups.lastIndex] = last.copy(games = last.games + game) else groups += PastGameGroup(period, listOf(game))
    }
    return groups
}
