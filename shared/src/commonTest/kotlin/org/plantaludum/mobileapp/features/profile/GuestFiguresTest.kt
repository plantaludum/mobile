package org.plantaludum.mobileapp.features.profile

import org.plantaludum.mobileapp.core.domain.LocalTimeZone
import org.plantaludum.mobileapp.features.profile.domain.DayActivity
import org.plantaludum.mobileapp.features.profile.domain.DayActivity.EMPTY
import org.plantaludum.mobileapp.features.profile.domain.DayActivity.LIGHT
import org.plantaludum.mobileapp.features.profile.domain.DayActivity.STRONG
import org.plantaludum.mobileapp.features.profile.domain.guestFigures
import org.plantaludum.mobileapp.features.`quiz-play`.domain.FinishedGame
import kotlin.test.Test
import kotlin.test.assertEquals

private const val HOUR = 60 * 60 * 1000L
private const val DAY = 24 * HOUR

/** Monday 2026-12-21 at 00:00 UTC. */
private const val MONDAY_UTC = 20_808 * DAY

internal const val MON = 0
internal const val TUE = 1
internal const val WED = 2
internal const val FRI = 4
internal const val SUN = 6

/** Paris in winter: one hour ahead of UTC. */
internal val utcPlusOne = LocalTimeZone { HOUR }

/** The instant at which the clocks of [utcPlusOne] show [hour]:[minute] on [day] of the week of the tests. */
internal fun localTime(day: Int, hour: Int = 12, minute: Int = 0): Long =
    MONDAY_UTC + day * DAY + hour * HOUR + minute * 60_000L - HOUR

internal fun finished(endedAt: Long, vararg species: String) = FinishedGame(endedAt, species.toSet())

class GuestFiguresTest {

    private val wednesdayNoon = localTime(WED)

    private fun figures(vararg games: FinishedGame, now: Long = wednesdayNoon) = guestFigures(games.toList(), now, utcPlusOne)

    private fun week(vararg days: Pair<Int, DayActivity>) = List(7) { day -> days.toMap()[day] ?: EMPTY }

    @Test
    fun everyGameGivenIsAFinishedGame() {
        val games = List(5) { finished(localTime(MON, hour = 8 + it)) }

        assertEquals(5, figures(*games.toTypedArray()).finishedGames)
    }

    @Test
    fun aSpeciesAskedInTwoGamesIsEncounteredOnce() {
        val first = finished(localTime(MON), "1", "2", "3", "4", "5", "6")
        val second = finished(localTime(TUE), "3", "4", "5", "6", "7", "8")

        assertEquals(8, figures(first, second).speciesEncountered)
    }

    @Test
    fun withoutAnyGameEveryFigureIsZeroAndEveryDayIsEmpty() {
        val figures = figures()

        assertEquals(0, figures.finishedGames)
        assertEquals(0, figures.speciesEncountered)
        assertEquals(week(), figures.week)
        assertEquals(0, figures.activeDays)
    }

    @Test
    fun oneGameMakesADayLightAndTwoMakeItStrong() {
        val figures = figures(
            finished(localTime(TUE)),
            finished(localTime(FRI, hour = 9)),
            finished(localTime(FRI, hour = 21)),
            now = localTime(SUN),
        )

        assertEquals(week(TUE to LIGHT, FRI to STRONG), figures.week)
        assertEquals(2, figures.activeDays)
    }

    @Test
    fun aGameOfThePreviousWeekCountsButLeavesTheWeekEmpty() {
        val figures = figures(finished(localTime(MON - 1, hour = 23, minute = 30), "1"))

        assertEquals(1, figures.finishedGames)
        assertEquals(1, figures.speciesEncountered)
        assertEquals(week(), figures.week)
        assertEquals(0, figures.activeDays)
    }

    @Test
    fun aGameEndedJustAfterMidnightCountsOnTheNewDayOfTheDevice() {
        // 00:05 on Tuesday in the zone of the device is still Monday in UTC.
        val figures = figures(finished(localTime(TUE, hour = 0, minute = 5)))

        assertEquals(week(TUE to LIGHT), figures.week)
    }

    @Test
    fun theWeekRunsFromMondayToSundayOfTheDayOfTheDevice() {
        val monday = finished(localTime(MON, hour = 0, minute = 1))
        val sunday = finished(localTime(SUN, hour = 23, minute = 59))
        val nextMonday = finished(localTime(SUN + 1, hour = 0, minute = 1))

        listOf(localTime(MON, hour = 0, minute = 2), localTime(SUN, hour = 23, minute = 59)).forEach { now ->
            assertEquals(week(MON to LIGHT, SUN to LIGHT), figures(monday, sunday, nextMonday, now = now).week)
        }
        assertEquals(week(MON to LIGHT), figures(monday, sunday, nextMonday, now = localTime(SUN + 1, hour = 0, minute = 2)).week)
    }
}
