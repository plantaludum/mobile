package org.plantaludum.mobileapp.core.i18n

import java.text.DateFormat
import java.text.SimpleDateFormat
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
