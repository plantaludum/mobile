package org.plantaludum.mobileapp.core.i18n

/**
 * Formats API values for the device locale, without a date-time library (FR-005, FR-013).
 * Every function tolerates a bad input and never throws.
 */
interface LocaleFormatter {
    /** Country name in the device language for an ISO 3166-1 alpha-2 code; null when unknown. */
    fun countryName(isoCode: String): String?

    /** Medium date for an ISO `yyyy-MM-dd` date; the raw value when it cannot be read. */
    fun formatDate(isoDate: String): String

    /** `HH:mm` for an `HH:mm[:ss]` time (the local time of the place, seconds dropped); null when unreadable. */
    fun formatTime(isoTime: String): String?
}

/** The formatter backed by the platform: `java.util`/`java.text` on Android, Foundation on iOS. */
expect object PlatformLocaleFormatter : LocaleFormatter {
    override fun countryName(isoCode: String): String?
    override fun formatDate(isoDate: String): String
    override fun formatTime(isoTime: String): String?
}

private val ISO_COUNTRY = Regex("^[A-Z]{2}$")
private val ISO_TIME = Regex("""^(\d{2}):(\d{2})(?::(\d{2}))?""")

/** The upper-cased code when it has the ISO alpha-2 shape, else null. */
internal fun normalizedCountryCode(isoCode: String): String? =
    isoCode.trim().uppercase().takeIf { ISO_COUNTRY.matches(it) }

/** `HH:mm` from an `HH:mm[:ss]` value, or null when the hour or the minute is out of range. */
internal fun hourMinute(isoTime: String): String? {
    val (hour, minute) = ISO_TIME.find(isoTime.trim())?.destructured ?: return null
    if (hour.toInt() > 23 || minute.toInt() > 59) return null
    return "$hour:$minute"
}
