package org.plantaludum.mobileapp.core.domain

import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.TimeZoneContext
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.minus
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock
import kotlin.time.Instant

/**
 * The time zone of the device and the current instant. Injected so that calendar days are counted
 * against a fixed zone and clock in tests.
 */
interface Calendar {
    /** Read again at each access, so that a change of zone needs no restart. */
    val timeZone: TimeZone

    fun now(): Instant
}

fun Calendar.today(): LocalDate = now().toLocalDateTime(timeZone).date

/** The Monday of the week of this date, the week running from Monday to Sunday. */
fun LocalDate.mondayOfWeek(): LocalDate = minus(dayOfWeek.isoDayNumber - 1, DateTimeUnit.DAY)

object SystemCalendar : Calendar {
    override val timeZone: TimeZone get() = TimeZoneContext.System.currentTimeZone()

    override fun now(): Instant = Clock.System.now()
}
