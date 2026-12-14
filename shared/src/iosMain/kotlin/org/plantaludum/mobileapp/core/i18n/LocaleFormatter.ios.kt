package org.plantaludum.mobileapp.core.i18n

import platform.Foundation.NSDateFormatter
import platform.Foundation.NSDateFormatterMediumStyle
import platform.Foundation.NSDateFormatterNoStyle
import platform.Foundation.NSLocale
import platform.Foundation.NSLocaleCountryCode
import platform.Foundation.NSTimeZone
import platform.Foundation.ISOCountryCodes
import platform.Foundation.currentLocale
import platform.Foundation.timeZoneWithName

actual object PlatformLocaleFormatter : LocaleFormatter {
    actual override fun countryName(isoCode: String): String? = countryName(isoCode, NSLocale.currentLocale)

    actual override fun formatDate(isoDate: String): String = formatDate(isoDate, NSLocale.currentLocale)

    actual override fun formatTime(isoTime: String): String? = hourMinute(isoTime)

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
