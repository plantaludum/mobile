package org.plantaludum.mobileapp.core.domain

import kotlinx.datetime.TimeZone
import kotlin.time.Instant

internal class FixedCalendar(
    var instant: Instant = Instant.fromEpochMilliseconds(0),
    override var timeZone: TimeZone = TimeZone.UTC,
) : Calendar {
    override fun now(): Instant = instant
}
