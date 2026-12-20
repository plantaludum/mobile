package org.plantaludum.mobileapp.core.i18n

import platform.Foundation.NSCalendar
import platform.Foundation.NSCalendarIdentifierGregorian
import platform.Foundation.NSCalendarUnitDay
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
import platform.Foundation.timeZoneWithName

actual object PlatformLocaleFormatter : LocaleFormatter {
    actual override fun countryName(isoCode: String): String? = countryName(isoCode, NSLocale.currentLocale)

    actual override fun formatDate(isoDate: String): String = formatDate(isoDate, NSLocale.currentLocale)

    actual override fun formatTime(isoTime: String): String? = hourMinute(isoTime)

    actual override fun relativeDay(epochMillis: Long, nowEpochMillis: Long): RelativeDay =
        relativeDay(epochMillis, nowEpochMillis, NSLocale.currentLocale, NSTimeZone.localTimeZone)

    internal fun relativeDay(epochMillis: Long, nowEpochMillis: Long, locale: NSLocale, zone: NSTimeZone): RelativeDay {
        val calendar = NSCalendar(calendarIdentifier = NSCalendarIdentifierGregorian).apply { timeZone = zone }
        val date = NSDate.dateWithTimeIntervalSince1970(epochMillis / 1000.0)
        val now = NSDate.dateWithTimeIntervalSince1970(nowEpochMillis / 1000.0)
        // Between the starts of the two days, so that the hour of each instant does not count.
        val days = calendar.components(
            unitFlags = NSCalendarUnitDay,
            fromDate = calendar.startOfDayForDate(date),
            toDate = calendar.startOfDayForDate(now),
            options = 0u,
        ).day
        return relativeDay(
            daysAgo = days,
            weekday = {
                NSDateFormatter().apply {
                    dateFormat = "EEEE"
                    this.locale = locale
                    timeZone = zone
                }.stringFromDate(date)
            },
            date = {
                NSDateFormatter().apply {
                    dateStyle = NSDateFormatterMediumStyle
                    timeStyle = NSDateFormatterNoStyle
                    this.locale = locale
                    timeZone = zone
                }.stringFromDate(date)
            },
        )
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
