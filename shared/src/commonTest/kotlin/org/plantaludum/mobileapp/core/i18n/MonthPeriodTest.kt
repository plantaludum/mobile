package org.plantaludum.mobileapp.core.i18n

import kotlin.test.Test
import kotlin.test.assertEquals

class MonthPeriodTest {

    private val english = listOf(
        "January", "February", "March", "April", "May", "June", "July", "August", "September", "October", "November", "December",
    )
    private val french = listOf(
        "janvier", "février", "mars", "avril", "mai", "juin", "juillet", "août", "septembre", "octobre", "novembre", "décembre",
    )

    private fun period(vararg months: Int) =
        formatMonthPeriod(months.toList(), { english[it - 1] }, { first, last -> "$first to $last" }, { before, after -> "$before, $after" })

    @Test
    fun consecutiveMonthsAreWrittenAsOneRange() {
        assertEquals("May to August", period(5, 6, 7, 8))
        assertEquals("May to August", period(8, 6, 5, 7, 6))
        assertEquals("January to December", period(*(1..12).toList().toIntArray()))
    }

    @Test
    fun monthsThatAreNotConsecutiveAreListedInTheOrderOfTheYear() {
        assertEquals("March to April, September", period(3, 4, 9))
        assertEquals("February, April, June to July", period(7, 2, 6, 4))
    }

    @Test
    fun aPeriodThatGoesThroughDecemberIsOneRange() {
        assertEquals("November to February", period(11, 12, 1, 2))
        assertEquals("December to January", period(1, 12))
        assertEquals("May, November to February", period(1, 2, 5, 11, 12))
    }

    @Test
    fun aSingleMonthIsNamedAlone() {
        assertEquals("September", period(9))
        assertEquals("January", period(1))
        assertEquals("December", period(12))
    }

    @Test
    fun noMonthAndNumbersOutOfRangeGiveNoText() {
        assertEquals("", period())
        assertEquals("", period(0, 13, -4))
        assertEquals("June", period(0, 6, 13))
    }

    @Test
    fun theFirstLetterIsCapitalizedForALanguageThatWritesItsMonthsInLowercase() {
        val text = formatMonthPeriod(listOf(3, 4, 9), { french[it - 1] }, { first, last -> "$first à $last" }, { before, after -> "$before, $after" })

        assertEquals("Mars à avril, septembre", text)
    }

    @Test
    fun theRunsFollowTheYearAndTheOneThroughDecemberComesLast() {
        assertEquals(listOf(MonthRun(5, 8)), monthRuns(setOf(5, 6, 7, 8)))
        assertEquals(listOf(MonthRun(3, 4), MonthRun(9, 9)), monthRuns(setOf(3, 4, 9)))
        assertEquals(listOf(MonthRun(5, 5), MonthRun(11, 2)), monthRuns(setOf(1, 2, 5, 11, 12)))
        assertEquals(listOf(MonthRun(1, 12)), monthRuns((1..12).toSet()))
    }
}
