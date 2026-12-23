package org.plantaludum.mobileapp.core.domain

import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.TimeZoneContext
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

object SystemCalendar : Calendar {
    override val timeZone: TimeZone get() = TimeZoneContext.System.currentTimeZone()

    override fun now(): Instant = Clock.System.now()
}
