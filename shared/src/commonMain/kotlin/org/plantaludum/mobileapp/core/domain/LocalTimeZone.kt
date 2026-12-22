package org.plantaludum.mobileapp.core.domain

/**
 * The time zone of the device, reduced to its offset, so that calendar days can be counted in
 * common code without a date-time library and against a fixed zone in tests.
 */
fun interface LocalTimeZone {
    /** Milliseconds to add to the UTC instant [epochMillis] to get the local time at that instant. */
    fun offsetMillisAt(epochMillis: Long): Long
}

private const val MILLIS_PER_DAY = 24 * 60 * 60 * 1000L

/**
 * Number of the local calendar day of an instant, counted from 1970-01-01. The offset is the one
 * in force at the instant itself, so the days on which the clocks change are counted right.
 */
fun LocalTimeZone.dayNumber(epochMillis: Long): Long =
    (epochMillis + offsetMillisAt(epochMillis)).floorDiv(MILLIS_PER_DAY)

/** Reads the zone of the device at each call, so that a change of zone needs no restart. */
expect object DeviceTimeZone : LocalTimeZone {
    override fun offsetMillisAt(epochMillis: Long): Long
}
