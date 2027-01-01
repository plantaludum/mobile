package org.plantaludum.mobileapp.core.i18n

import java.text.DateFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlinx.datetime.TimeZoneContext
import kotlinx.datetime.TimeZone as CalendarTimeZone

/** The `java.text` formatters are not thread-safe, so each call creates its own. */
actual object PlatformLocaleFormatter : LocaleFormatter {
    actual override fun countryName(isoCode: String): String? = countryName(isoCode, Locale.getDefault())

    actual override fun formatDate(isoDate: String): String = formatDate(isoDate, Locale.getDefault())

    actual override fun formatTime(isoTime: String): String? = hourMinute(isoTime)

    actual override fun relativeDay(epochMillis: Long, nowEpochMillis: Long): RelativeDay =
        relativeDay(epochMillis, nowEpochMillis, Locale.getDefault(), TimeZoneContext.System.currentTimeZone())

    internal fun relativeDay(epochMillis: Long, nowEpochMillis: Long, locale: Locale, zone: CalendarTimeZone): RelativeDay {
        val date = Date(epochMillis)
        val formatZone = TimeZone.getTimeZone(zone.id)
        return relativeDay(
            daysAgo = calendarDaysAgo(epochMillis, nowEpochMillis, zone),
            weekday = { SimpleDateFormat("EEEE", locale).apply { timeZone = formatZone }.format(date) },
            date = { DateFormat.getDateInstance(DateFormat.MEDIUM, locale).apply { timeZone = formatZone }.format(date) },
        )
    }

    actual override fun monthYear(epochMillis: Long): String =
        monthYear(epochMillis, Locale.getDefault(), TimeZoneContext.System.currentTimeZone())

    // "LLLL" is the month named alone, not inside a date: some languages decline the two differently.
    internal fun monthYear(epochMillis: Long, locale: Locale, zone: CalendarTimeZone): String =
        SimpleDateFormat("LLLL yyyy", locale).apply { timeZone = TimeZone.getTimeZone(zone.id) }.format(Date(epochMillis))

    actual override fun monthName(month: Int): String = monthName(month, Locale.getDefault())

    internal fun monthName(month: Int, locale: Locale): String {
        if (month !in 1..12) return ""
        // Any day of the month in UTC, read back in UTC: no zone can move it to another month.
        val utc = TimeZone.getTimeZone("UTC")
        val midMonth = java.util.Calendar.getInstance(utc, Locale.ROOT).apply {
            clear()
            set(2001, month - 1, 15)
        }.time
        return SimpleDateFormat("LLLL", locale).apply { timeZone = utc }.format(midMonth)
    }

    actual override fun languageName(code: String): String? = languageName(code, Locale.getDefault())

    internal fun languageName(code: String, locale: Locale): String? {
        val language = normalizedLanguageCode(code) ?: return null
        // A language without a name is given back as its code.
        return Locale(language).getDisplayLanguage(locale).takeIf { it.isNotBlank() && !it.equals(language, ignoreCase = true) }
    }

    internal fun countryName(isoCode: String, locale: Locale): String? {
        val code = normalizedCountryCode(isoCode) ?: return null
        if (code !in Locale.getISOCountries()) return null
        return Locale("", code).getDisplayCountry(locale).takeIf { it.isNotBlank() && it != code }
    }

    internal fun formatDate(isoDate: String, locale: Locale): String {
        // Parsed and formatted in UTC so that a negative offset cannot move the day.
        val utc = TimeZone.getTimeZone("UTC")
        val parser = SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).apply {
            isLenient = false
            timeZone = utc
        }
        val date = runCatching { parser.parse(isoDate.trim().take(10)) }.getOrNull() ?: return isoDate
        return DateFormat.getDateInstance(DateFormat.MEDIUM, locale).apply { timeZone = utc }.format(date)
    }
}
