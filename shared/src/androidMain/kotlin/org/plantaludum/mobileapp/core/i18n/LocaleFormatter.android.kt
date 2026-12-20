package org.plantaludum.mobileapp.core.i18n

import java.text.DateFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * `java.time` is not used: the app keeps `minSdk 24` without core library desugaring, and
 * `java.time` is missing below API 26. The `java.text` formatters are not thread-safe, so each call
 * creates its own.
 */
actual object PlatformLocaleFormatter : LocaleFormatter {
    actual override fun countryName(isoCode: String): String? = countryName(isoCode, Locale.getDefault())

    actual override fun formatDate(isoDate: String): String = formatDate(isoDate, Locale.getDefault())

    actual override fun formatTime(isoTime: String): String? = hourMinute(isoTime)

    actual override fun relativeDay(epochMillis: Long, nowEpochMillis: Long): RelativeDay =
        relativeDay(epochMillis, nowEpochMillis, Locale.getDefault(), TimeZone.getDefault())

    internal fun relativeDay(epochMillis: Long, nowEpochMillis: Long, locale: Locale, zone: TimeZone): RelativeDay {
        val date = Date(epochMillis)
        return relativeDay(
            daysAgo = dayNumber(nowEpochMillis, zone) - dayNumber(epochMillis, zone),
            weekday = { SimpleDateFormat("EEEE", locale).apply { timeZone = zone }.format(date) },
            date = { DateFormat.getDateInstance(DateFormat.MEDIUM, locale).apply { timeZone = zone }.format(date) },
        )
    }

    /**
     * Number of the calendar day of an instant in [zone]. The local date is read, then counted in
     * UTC, where every day has 24 hours: a division of the instant itself would be wrong on the
     * days when the clocks change.
     */
    private fun dayNumber(epochMillis: Long, zone: TimeZone): Long {
        val local = Calendar.getInstance(zone, Locale.ROOT).apply { timeInMillis = epochMillis }
        val utc = Calendar.getInstance(TimeZone.getTimeZone("UTC"), Locale.ROOT).apply {
            clear()
            set(local.get(Calendar.YEAR), local.get(Calendar.MONTH), local.get(Calendar.DAY_OF_MONTH))
        }
        return utc.timeInMillis / MILLIS_PER_DAY
    }

    private const val MILLIS_PER_DAY = 24 * 60 * 60 * 1000L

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
