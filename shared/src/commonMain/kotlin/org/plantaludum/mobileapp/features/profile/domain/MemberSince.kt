package org.plantaludum.mobileapp.features.profile.domain

import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil
import kotlinx.datetime.monthsUntil
import kotlinx.datetime.yearsUntil

/** How long an account has existed, in the unit the profile names it with. */
sealed interface MemberSince {
    data object Today : MemberSince
    data class Days(val count: Int) : MemberSince
    data class Weeks(val count: Int) : MemberSince
    data class Months(val count: Int) : MemberSince
    data class Years(val count: Int) : MemberSince
}

private const val LAST_DAY_COUNTED_IN_DAYS = 6

/**
 * The time from [since] to [today], counted in calendar days, then in whole weeks below one
 * calendar month, in whole months below one calendar year, and in whole years beyond. A date
 * after [today], as when the clock of the device is late, counts as today.
 */
fun memberSince(since: LocalDate, today: LocalDate): MemberSince {
    val days = since.daysUntil(today)
    val months = since.monthsUntil(today)
    return when {
        days <= 0 -> MemberSince.Today
        days <= LAST_DAY_COUNTED_IN_DAYS -> MemberSince.Days(days)
        months < 1 -> MemberSince.Weeks(days / DAYS_PER_WEEK)
        months < 12 -> MemberSince.Months(months)
        else -> MemberSince.Years(since.yearsUntil(today))
    }
}
