package org.plantaludum.mobileapp.core.i18n

import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZoneContext
import kotlinx.datetime.toInstant
import kotlin.test.Test
import kotlin.test.assertEquals

class RelativeDayTest {

    private fun day(daysAgo: Long) = relativeDay(daysAgo, weekday = { "jeudi" }, date = { "11 mars 2026" })

    @Test
    fun theDaysAreNamedFromTheNumberOfCalendarDays() {
        assertEquals(RelativeDay.Today, day(0))
        assertEquals(RelativeDay.Yesterday, day(1))
        (2L..6L).forEach { assertEquals(RelativeDay.Weekday("Jeudi"), day(it), "$it days ago") }
        assertEquals(RelativeDay.Date("11 mars 2026"), day(7))
        assertEquals(RelativeDay.Date("11 mars 2026"), day(400))
    }

    @Test
    fun aDayInTheFutureIsToday() {
        assertEquals(RelativeDay.Today, day(-1))
    }

    private val paris = TimeZoneContext.System.get("Europe/Paris")

    private fun at(year: Int, month: Int, day: Int, hour: Int, minute: Int) =
        LocalDateTime(year, month, day, hour, minute).toInstant(paris).toEpochMilliseconds()

    @Test
    fun aDayOfTwentyThreeHoursIsOneCalendarDay() {
        // Sunday 29 March 2026 loses an hour in Paris: 47 hours and 20 minutes span three dates.
        assertEquals(2, calendarDaysAgo(at(2026, 3, 28, 23, 50), at(2026, 3, 30, 0, 10), paris))
        assertEquals(1, calendarDaysAgo(at(2026, 3, 29, 0, 30), at(2026, 3, 30, 0, 10), paris))
    }

    @Test
    fun aDayOfTwentyFiveHoursIsOneCalendarDay() {
        // Sunday 25 October 2026 gains an hour in Paris. With the offset in force at noon, 00:30
        // would fall on Saturday; 24 hours and 30 minutes after it is still Sunday.
        assertEquals(0, calendarDaysAgo(at(2026, 10, 25, 0, 30), at(2026, 10, 25, 12, 0), paris))
        assertEquals(0, calendarDaysAgo(at(2026, 10, 25, 0, 0), at(2026, 10, 25, 23, 30), paris))
        assertEquals(1, calendarDaysAgo(at(2026, 10, 25, 23, 30), at(2026, 10, 26, 0, 10), paris))
    }

    @Test
    fun aLaterInstantOfAnEarlierDayIsNegative() {
        assertEquals(-1, calendarDaysAgo(at(2026, 3, 19, 10, 0), at(2026, 3, 18, 10, 0), paris))
    }
}
