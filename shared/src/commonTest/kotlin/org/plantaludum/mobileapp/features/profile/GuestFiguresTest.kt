package org.plantaludum.mobileapp.features.profile

import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.TimeZoneContext
import kotlinx.datetime.toInstant
import org.plantaludum.mobileapp.features.profile.domain.guestFigures
import org.plantaludum.mobileapp.features.`quiz-play`.domain.FinishedGame
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant

internal const val MON = 0
internal const val TUE = 1
internal const val WED = 2
internal const val FRI = 4
internal const val SUN = 6

internal val paris: TimeZone = TimeZoneContext.System.get("Europe/Paris")

/** The instant at which the clocks of Paris show this time. */
internal fun parisTime(year: Int, month: Int, day: Int, hour: Int = 12, minute: Int = 0): Instant =
    LocalDateTime(year, month, day, hour, minute).toInstant(paris)

/** A time on [day] of the week of the tests, which starts on Monday 21 December 2026. [day] may leave the week. */
internal fun localTime(day: Int, hour: Int = 12, minute: Int = 0): Instant = parisTime(2026, 12, 21 + day, hour, minute)

internal fun finished(endedAt: Instant) = FinishedGame(endedAt.toEpochMilliseconds())

class GuestFiguresTest {

    private fun figures(vararg games: FinishedGame, now: Instant = localTime(WED)) = guestFigures(games.toList(), now, paris)

    private fun week(vararg days: Pair<Int, Int>) = List(7) { day -> days.toMap()[day] ?: 0 }

    @Test
    fun everyGameGivenIsAFinishedGame() {
        val games = List(5) { finished(localTime(MON, hour = 8 + it)) }

        assertEquals(5, figures(*games.toTypedArray()).finishedGames)
    }

    @Test
    fun withoutAnyGameEveryFigureIsZeroAndEveryDayIsEmpty() {
        val figures = figures()

        assertEquals(0, figures.finishedGames)
        assertEquals(week(), figures.week)
        assertEquals(0, figures.activeDays)
    }

    @Test
    fun oneGameOnTuesdayAndTwoOnFridayMakeTwoActiveDays() {
        val figures = figures(
            finished(localTime(TUE)),
            finished(localTime(FRI, hour = 9)),
            finished(localTime(FRI, hour = 21)),
            now = localTime(SUN),
        )

        assertEquals(week(TUE to 1, FRI to 2), figures.week)
        assertEquals(2, figures.activeDays)
    }

    @Test
    fun aGameOfThePreviousSundayCountsButLeavesTheWeekEmpty() {
        val figures = figures(finished(localTime(MON - 1, hour = 23, minute = 30)))

        assertEquals(1, figures.finishedGames)
        assertEquals(week(), figures.week)
        assertEquals(0, figures.activeDays)
    }

    @Test
    fun aGameStartedOnMondayThatEndsJustAfterMidnightCountsOnTuesday() {
        // 00:05 on Tuesday in Paris is still Monday in UTC.
        val figures = figures(finished(localTime(TUE, hour = 0, minute = 5)))

        assertEquals(week(TUE to 1), figures.week)
    }

    @Test
    fun theWeekRunsFromMondayToSundayOfTheDayOfTheDevice() {
        val monday = finished(localTime(MON, hour = 0, minute = 1))
        val sunday = finished(localTime(SUN, hour = 23, minute = 59))
        val nextMonday = finished(localTime(SUN + 1, hour = 0, minute = 1))

        listOf(localTime(MON, hour = 0, minute = 2), localTime(SUN, hour = 23, minute = 59)).forEach { now ->
            assertEquals(week(MON to 1, SUN to 1), figures(monday, sunday, nextMonday, now = now).week)
        }
        assertEquals(week(MON to 1), figures(monday, sunday, nextMonday, now = localTime(SUN + 1, hour = 0, minute = 2)).week)
    }

    @Test
    fun aGameOnTheMondayAfterTheClockChangeCountsOnMondayOfItsWeek() {
        // Sunday 29 March 2026 has 23 hours in Paris: 24 hours before this game is still Saturday.
        val game = finished(parisTime(2026, 3, 30, hour = 0, minute = 30))

        listOf(parisTime(2026, 3, 30, hour = 0, minute = 31), parisTime(2026, 4, 5, hour = 23, minute = 59)).forEach { now ->
            assertEquals(week(MON to 1), figures(game, now = now).week)
        }
        assertEquals(week(), figures(game, now = parisTime(2026, 3, 29, hour = 23, minute = 59)).week)
        assertEquals(week(), figures(game, now = parisTime(2026, 4, 6, hour = 0, minute = 0)).week)
    }

    @Test
    fun theZoneDecidesTheDayOfAGame() {
        val game = finished(parisTime(2026, 12, 22, hour = 0, minute = 5))

        assertEquals(week(MON to 1), guestFigures(listOf(game), localTime(WED), TimeZone.UTC).week)
    }
}
