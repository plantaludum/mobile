package org.plantaludum.mobileapp.core.i18n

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
}
