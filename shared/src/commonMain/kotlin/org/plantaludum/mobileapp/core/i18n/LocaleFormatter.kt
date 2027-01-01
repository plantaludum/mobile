package org.plantaludum.mobileapp.core.i18n

import kotlinx.datetime.TimeZone
import kotlinx.datetime.daysUntil
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant

/**
 * Formats API values for the device locale.
 * Every function tolerates a bad input and never throws.
 */
interface LocaleFormatter {
    /** Country name in the device language for an ISO 3166-1 alpha-2 code; null when unknown. */
    fun countryName(isoCode: String): String?

    /** Medium date for an ISO `yyyy-MM-dd` date; the raw value when it cannot be read. */
    fun formatDate(isoDate: String): String

    /** `HH:mm` for an `HH:mm[:ss]` time (the local time of the place, seconds dropped); null when unreadable. */
    fun formatTime(isoTime: String): String?

    /**
     * The day of the instant [epochMillis] as seen at [nowEpochMillis], in the time zone of the
     * device. It counts calendar days, not spans of 24 hours: one minute before midnight is yesterday.
     */
    fun relativeDay(epochMillis: Long, nowEpochMillis: Long): RelativeDay

    /** Month in full and year of the instant [epochMillis], in the device language and time zone: "March 2026". */
    fun monthYear(epochMillis: Long): String

    /**
     * The month number [month], from 1 to 12, named alone and in full in the device language:
     * "December", "décembre". The case is the one of the language; an out-of-range number gives "".
     */
    fun monthName(month: Int): String

    /**
     * Name of the language of an ISO 639 code of two or three letters, in the device language:
     * "French", "français". The case is the one of the language; null when the platform has no
     * name for it.
     */
    fun languageName(code: String): String?
}

/** The day of a past event, as a list of recent items names it. */
sealed interface RelativeDay {
    data object Today : RelativeDay
    data object Yesterday : RelativeDay

    /** One of the five days before yesterday. [name] is the day of the week in the device language, capitalized. */
    data class Weekday(val name: String) : RelativeDay

    /** An older day. [text] is its medium date in the device language. */
    data class Date(val text: String) : RelativeDay
}

/** Last number of days before today that is named by its day of the week. */
private const val LAST_WEEKDAY_DAYS_AGO = 6

/**
 * The day [daysAgo] calendar days before today. A day in the future, as after a change of the
 * clock of the device, counts as today.
 */
internal fun relativeDay(daysAgo: Long, weekday: () -> String, date: () -> String): RelativeDay = when {
    daysAgo <= 0 -> RelativeDay.Today
    daysAgo == 1L -> RelativeDay.Yesterday
    daysAgo <= LAST_WEEKDAY_DAYS_AGO -> RelativeDay.Weekday(weekday().replaceFirstChar { it.titlecase() })
    else -> RelativeDay.Date(date())
}

/** Calendar days from the local date of [epochMillis] to the local date of [nowEpochMillis] in [zone]. */
internal fun calendarDaysAgo(epochMillis: Long, nowEpochMillis: Long, zone: TimeZone): Long {
    fun dateOf(millis: Long) = Instant.fromEpochMilliseconds(millis).toLocalDateTime(zone).date
    return dateOf(epochMillis).daysUntil(dateOf(nowEpochMillis)).toLong()
}

/** The formatter backed by the platform: `java.util`/`java.text` on Android, Foundation on iOS. */
expect object PlatformLocaleFormatter : LocaleFormatter {
    override fun countryName(isoCode: String): String?
    override fun formatDate(isoDate: String): String
    override fun formatTime(isoTime: String): String?
    override fun relativeDay(epochMillis: Long, nowEpochMillis: Long): RelativeDay
    override fun monthYear(epochMillis: Long): String
    override fun monthName(month: Int): String
    override fun languageName(code: String): String?
}

private val ISO_COUNTRY = Regex("^[A-Z]{2}$")
private val ISO_LANGUAGE = Regex("^[a-z]{2,3}$")
private val ISO_TIME = Regex("""^(\d{2}):(\d{2})(?::(\d{2}))?""")

/** The upper-cased code when it has the ISO alpha-2 shape, else null. */
internal fun normalizedCountryCode(isoCode: String): String? =
    isoCode.trim().uppercase().takeIf { ISO_COUNTRY.matches(it) }

/** The lower-cased code when it has the shape of an ISO 639 code of two or three letters, else null. */
internal fun normalizedLanguageCode(code: String): String? =
    code.trim().lowercase().takeIf { ISO_LANGUAGE.matches(it) }

/** `HH:mm` from an `HH:mm[:ss]` value, or null when the hour or the minute is out of range. */
internal fun hourMinute(isoTime: String): String? {
    val (hour, minute) = ISO_TIME.find(isoTime.trim())?.destructured ?: return null
    if (hour.toInt() > 23 || minute.toInt() > 59) return null
    return "$hour:$minute"
}
