package org.plantaludum.mobileapp.features.profile

import kotlinx.datetime.LocalDate
import org.plantaludum.mobileapp.features.profile.domain.MemberSince
import org.plantaludum.mobileapp.features.profile.domain.memberSince
import kotlin.test.Test
import kotlin.test.assertEquals

class MemberSinceTest {

    private val today = LocalDate(2026, 9, 20)

    private fun since(year: Int, month: Int, day: Int) = memberSince(LocalDate(year, month, day), today)

    @Test
    fun theSameDayIsToday() {
        assertEquals(MemberSince.Today, since(2026, 9, 20))
    }

    @Test
    fun aDateAfterTodayIsToday() {
        assertEquals(MemberSince.Today, since(2026, 9, 21))
        assertEquals(MemberSince.Today, since(2027, 1, 1))
    }

    @Test
    fun upToSixDaysAreCountedInDays() {
        assertEquals(MemberSince.Days(1), since(2026, 9, 19))
        assertEquals(MemberSince.Days(6), since(2026, 9, 14))
    }

    @Test
    fun fromSevenDaysToLessThanAMonthAreCountedInWholeWeeks() {
        assertEquals(MemberSince.Weeks(1), since(2026, 9, 13))
        assertEquals(MemberSince.Weeks(1), since(2026, 9, 7))
        assertEquals(MemberSince.Weeks(2), since(2026, 9, 6))
        assertEquals(MemberSince.Weeks(3), since(2026, 8, 29))
        // The day before one month: 30 days.
        assertEquals(MemberSince.Weeks(4), since(2026, 8, 21))
    }

    @Test
    fun fromOneMonthToLessThanAYearAreCountedInWholeMonths() {
        assertEquals(MemberSince.Months(1), since(2026, 8, 20))
        assertEquals(MemberSince.Months(1), since(2026, 7, 21))
        assertEquals(MemberSince.Months(6), since(2026, 3, 14))
        assertEquals(MemberSince.Months(11), since(2025, 10, 20))
        assertEquals(MemberSince.Months(11), since(2025, 9, 21))
    }

    @Test
    fun fromOneYearAreCountedInWholeYears() {
        assertEquals(MemberSince.Years(1), since(2025, 9, 20))
        assertEquals(MemberSince.Years(1), since(2024, 9, 21))
        assertEquals(MemberSince.Years(2), since(2024, 9, 20))
        assertEquals(MemberSince.Years(2), since(2024, 3, 14))
    }

    @Test
    fun aMonthIsACalendarMonthWhateverItsLength() {
        // February 2026 has 28 days: one month on 1 March, not yet on 28 February.
        assertEquals(MemberSince.Months(1), memberSince(LocalDate(2026, 2, 1), LocalDate(2026, 3, 1)))
        assertEquals(MemberSince.Weeks(3), memberSince(LocalDate(2026, 2, 1), LocalDate(2026, 2, 28)))
        assertEquals(MemberSince.Weeks(4), memberSince(LocalDate(2026, 1, 1), LocalDate(2026, 1, 31)))
    }
}
