package org.plantaludum.mobileapp.core.i18n

import kotlinx.datetime.TimeZone
import kotlinx.datetime.TimeZoneContext
import platform.Foundation.NSDate
import platform.Foundation.NSDateFormatter
import platform.Foundation.NSDateFormatterMediumStyle
import platform.Foundation.NSDateFormatterNoStyle
import platform.Foundation.NSLocale
import platform.Foundation.NSLocaleCountryCode
import platform.Foundation.NSTimeZone
import platform.Foundation.ISOCountryCodes
import platform.Foundation.currentLocale
import platform.Foundation.dateWithTimeIntervalSince1970
import platform.Foundation.localTimeZone
import platform.Foundation.localizedStringForLanguageCode
import platform.Foundation.timeZoneWithName

actual object PlatformLocaleFormatter : LocaleFormatter {
    actual override fun countryName(isoCode: String): String? = countryName(isoCode, NSLocale.currentLocale)

    actual override fun formatDate(isoDate: String): String = formatDate(isoDate, NSLocale.currentLocale)

    actual override fun formatTime(isoTime: String): String? = hourMinute(isoTime)

    actual override fun relativeDay(epochMillis: Long, nowEpochMillis: Long): RelativeDay =
        relativeDay(epochMillis, nowEpochMillis, NSLocale.currentLocale, TimeZoneContext.System.currentTimeZone())

    internal fun relativeDay(epochMillis: Long, nowEpochMillis: Long, locale: NSLocale, zone: TimeZone): RelativeDay {
        val date = NSDate.dateWithTimeIntervalSince1970(epochMillis / 1000.0)
        val formatZone = NSTimeZone.timeZoneWithName(zone.id) ?: NSTimeZone.localTimeZone
        return relativeDay(
            daysAgo = calendarDaysAgo(epochMillis, nowEpochMillis, zone),
            weekday = {
                NSDateFormatter().apply {
                    dateFormat = "EEEE"
                    this.locale = locale
                    timeZone = formatZone
                }.stringFromDate(date)
            },
            date = {
                NSDateFormatter().apply {
                    dateStyle = NSDateFormatterMediumStyle
                    timeStyle = NSDateFormatterNoStyle
                    this.locale = locale
                    timeZone = formatZone
                }.stringFromDate(date)
            },
        )
    }

    actual override fun monthYear(epochMillis: Long): String =
        monthYear(epochMillis, NSLocale.currentLocale, TimeZoneContext.System.currentTimeZone())

    internal fun monthYear(epochMillis: Long, locale: NSLocale, zone: TimeZone): String =
        NSDateFormatter().apply {
            this.locale = locale
            timeZone = NSTimeZone.timeZoneWithName(zone.id) ?: NSTimeZone.localTimeZone
            setLocalizedDateFormatFromTemplate("MMMMy")
        }.stringFromDate(NSDate.dateWithTimeIntervalSince1970(epochMillis / 1000.0))

    actual override fun monthName(month: Int): String = monthName(month, NSLocale.currentLocale)

    internal fun monthName(month: Int, locale: NSLocale): String =
        NSDateFormatter().apply { this.locale = locale }.standaloneMonthSymbols.getOrNull(month - 1) as? String ?: ""

    actual override fun languageName(code: String): String? = languageName(code, NSLocale.currentLocale)

    internal fun languageName(code: String, locale: NSLocale): String? {
        val language = normalizedLanguageCode(code) ?: return null
        return locale.localizedStringForLanguageCode(language)?.takeIf { it.isNotBlank() && !it.equals(language, ignoreCase = true) }
    }

    internal fun countryName(isoCode: String, locale: NSLocale): String? {
        val code = normalizedCountryCode(isoCode) ?: return null
        if (code !in NSLocale.ISOCountryCodes) return null
        return locale.displayNameForKey(NSLocaleCountryCode, code)?.takeIf { it.isNotBlank() && it != code }
    }

    internal fun formatDate(isoDate: String, locale: NSLocale): String {
        // Parsed and formatted in UTC so that a negative offset cannot move the day.
        val utc = NSTimeZone.timeZoneWithName("UTC")
        val parser = NSDateFormatter().apply {
            dateFormat = "yyyy-MM-dd"
            this.locale = NSLocale(localeIdentifier = "en_US_POSIX")
            timeZone = utc!!
        }
        val date = parser.dateFromString(isoDate.trim().take(10)) ?: return isoDate
        return NSDateFormatter().apply {
            dateStyle = NSDateFormatterMediumStyle
            timeStyle = NSDateFormatterNoStyle
            this.locale = locale
            timeZone = utc!!
        }.stringFromDate(date)
    }
}
