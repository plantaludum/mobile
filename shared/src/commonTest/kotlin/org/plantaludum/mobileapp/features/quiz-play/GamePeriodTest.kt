package org.plantaludum.mobileapp.features.`quiz-play`

import org.plantaludum.mobileapp.features.profile.paris
import org.plantaludum.mobileapp.features.profile.parisTime
import org.plantaludum.mobileapp.features.`quiz-play`.domain.GamePeriod
import org.plantaludum.mobileapp.features.`quiz-play`.domain.PastGameGroup
import org.plantaludum.mobileapp.features.`quiz-play`.domain.gamePeriod
import org.plantaludum.mobileapp.features.`quiz-play`.domain.groupByPeriod
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant

class GamePeriodTest {

    /** Wednesday 23 December 2026, at noon in Paris. */
    private val wednesday = parisTime(2026, 12, 23)

    private fun period(endedAt: Instant, now: Instant = wednesday) = gamePeriod(endedAt, now, paris)

    @Test
    fun aGameOfTheCurrentWeekIsOfThisWeekAndAnEarlierDayOfTheMonthIsEarlierThisMonth() {
        assertEquals(GamePeriod.ThisWeek, period(parisTime(2026, 12, 21)))
        assertEquals(GamePeriod.ThisWeek, period(parisTime(2026, 12, 23, hour = 8)))
        assertEquals(GamePeriod.EarlierThisMonth(12), period(parisTime(2026, 12, 9)))
        assertEquals(GamePeriod.EarlierThisMonth(12), period(parisTime(2026, 12, 20, hour = 23, minute = 55)))
    }

    @Test
    fun anEarlierMonthCarriesItsYearOnlyWhenItIsNotTheCurrentOne() {
        assertEquals(GamePeriod.Month(11, year = null), period(parisTime(2026, 11, 14)))
        assertEquals(GamePeriod.Month(12, year = 2025), period(parisTime(2025, 12, 3)))
        assertEquals(GamePeriod.Month(1, year = null), period(parisTime(2026, 1, 1, hour = 0, minute = 5)))
    }

    @Test
    fun aWeekAcrossTwoMonthsIsThisWeekAndLeavesNothingEarlierInTheNewMonth() {
        val now = parisTime(2026, 12, 2)

        assertEquals(GamePeriod.ThisWeek, period(parisTime(2026, 11, 30), now))
        assertEquals(GamePeriod.ThisWeek, period(parisTime(2026, 12, 1), now))
        // The day before that Monday is of November, not of an "earlier in December".
        assertEquals(GamePeriod.Month(11, year = null), period(parisTime(2026, 11, 29, hour = 23, minute = 55), now))
    }

    @Test
    fun aGameEndedJustAfterMidnightOnMondayIsOfTheWeekThatStartsThatDay() {
        assertEquals(GamePeriod.ThisWeek, period(parisTime(2026, 12, 21, hour = 0, minute = 5)))
    }

    @Test
    fun aWeekAcrossTwoYearsIsThisWeekAndDecemberThenCarriesItsYear() {
        val now = parisTime(2027, 1, 1)

        assertEquals(GamePeriod.ThisWeek, period(parisTime(2026, 12, 28, hour = 0, minute = 5), now))
        assertEquals(GamePeriod.Month(12, year = 2026), period(parisTime(2026, 12, 27, hour = 23, minute = 55), now))
    }

    @Test
    fun aClockChangeMovesNoGameToAnotherPeriod() {
        // Paris moves its clocks forward on Sunday 29 March 2026: that week lasts 167 hours.
        val spring = parisTime(2026, 3, 29, hour = 22)
        assertEquals(GamePeriod.ThisWeek, period(parisTime(2026, 3, 23, hour = 0, minute = 5), spring))
        assertEquals(GamePeriod.EarlierThisMonth(3), period(parisTime(2026, 3, 22, hour = 23, minute = 55), spring))

        // And back on Sunday 25 October 2026: that week lasts 169 hours.
        val autumn = parisTime(2026, 10, 25, hour = 23, minute = 30)
        assertEquals(GamePeriod.ThisWeek, period(parisTime(2026, 10, 19, hour = 0, minute = 5), autumn))
        assertEquals(GamePeriod.EarlierThisMonth(10), period(parisTime(2026, 10, 18, hour = 23, minute = 55), autumn))
    }

    @Test
    fun aGameEndedAfterNowIsOfThisWeek() {
        assertEquals(GamePeriod.ThisWeek, period(parisTime(2027, 2, 1)))
    }

    @Test
    fun theGamesAreGroupedInTheOrderOfTheListAndAPeriodHasOneGroup() {
        val games = listOf(
            pastGame("a", parisTime(2026, 12, 22)),
            pastGame("b", parisTime(2026, 12, 21)),
            pastGame("c", parisTime(2026, 12, 9)),
            pastGame("d", parisTime(2026, 11, 14)),
            pastGame("e", parisTime(2026, 11, 2)),
            pastGame("f", parisTime(2025, 12, 3)),
        )

        val groups = groupByPeriod(games, wednesday, paris)

        assertEquals(
            listOf(
                PastGameGroup(GamePeriod.ThisWeek, games.subList(0, 2)),
                PastGameGroup(GamePeriod.EarlierThisMonth(12), games.subList(2, 3)),
                PastGameGroup(GamePeriod.Month(11, year = null), games.subList(3, 5)),
                PastGameGroup(GamePeriod.Month(12, year = 2025), games.subList(5, 6)),
            ),
            groups,
        )
    }

    @Test
    fun theGamesOfANewPageJoinTheLastGroupOfTheirPeriod() {
        val firstPage = listOf(pastGame("a", parisTime(2026, 12, 22)), pastGame("b", parisTime(2026, 11, 14)))
        val secondPage = listOf(pastGame("c", parisTime(2026, 11, 2)), pastGame("d", parisTime(2026, 10, 30)))

        val groups = groupByPeriod(firstPage + secondPage, wednesday, paris)

        assertEquals(listOf(GamePeriod.ThisWeek, GamePeriod.Month(11, null), GamePeriod.Month(10, null)), groups.map { it.period })
        assertEquals(listOf("b", "c"), groups[1].games.map { it.gameId })
    }

    @Test
    fun noGameGivesNoGroup() {
        assertEquals(emptyList(), groupByPeriod(emptyList(), wednesday, paris))
    }
}
