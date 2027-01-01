package org.plantaludum.mobileapp.core.i18n

import platform.Foundation.NSDateFormatter
import platform.Foundation.NSLocale
import platform.Foundation.NSTimeZone
import platform.Foundation.timeIntervalSince1970
import platform.Foundation.timeZoneWithName
import kotlinx.datetime.TimeZoneContext
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class LocaleFormatterIosTest {

    private val french = NSLocale(localeIdentifier = "fr_FR")
    private val english = NSLocale(localeIdentifier = "en_US")

    @Test
    fun countryNameFollowsTheRequestedLanguage() {
        assertEquals("Espagne", PlatformLocaleFormatter.countryName("ES", french))
        assertEquals("Spain", PlatformLocaleFormatter.countryName("es", english))
    }

    @Test
    fun anUnknownOrMalformedCodeHasNoName() {
        assertNull(PlatformLocaleFormatter.countryName("ZZ", french))
        assertNull(PlatformLocaleFormatter.countryName("ESP", french))
    }

    @Test
    fun dateIsFormattedForTheLocale() {
        val french = PlatformLocaleFormatter.formatDate("2021-05-21", french)
        assertTrue("2021" in french && "mai" in french, french)
        assertTrue("May" in PlatformLocaleFormatter.formatDate("2021-05-21", english))
    }

    @Test
    fun anUnreadableDateIsReturnedAsIs() {
        assertEquals("21/05/2021", PlatformLocaleFormatter.formatDate("21/05/2021", french))
    }

    private val paris = NSTimeZone.timeZoneWithName("Europe/Paris")!!

    /** The instant of a `yyyy-MM-dd HH:mm` local time in Paris. */
    private fun at(local: String): Long {
        val parser = NSDateFormatter().apply {
            dateFormat = "yyyy-MM-dd HH:mm"
            locale = NSLocale(localeIdentifier = "en_US_POSIX")
            timeZone = paris
        }
        return (parser.dateFromString(local)!!.timeIntervalSince1970 * 1000).toLong()
    }

    private fun day(event: String, now: String, locale: NSLocale = french) =
        PlatformLocaleFormatter.relativeDay(at(event), at(now), locale, TimeZoneContext.System.get("Europe/Paris"))

    @Test
    fun aMonthIsNamedAloneAndInFullInTheLanguage() {
        assertEquals("décembre", PlatformLocaleFormatter.monthName(12, french))
        assertEquals("December", PlatformLocaleFormatter.monthName(12, english))
        assertEquals("janvier", PlatformLocaleFormatter.monthName(1, french))
        assertEquals("August", PlatformLocaleFormatter.monthName(8, english))
        assertEquals(12, (1..12).map { PlatformLocaleFormatter.monthName(it, french) }.toSet().size)
        listOf(0, 13, -1).forEach { assertEquals("", PlatformLocaleFormatter.monthName(it, french)) }
    }

    @Test
    fun aLanguageIsNamedInTheRequestedLanguage() {
        assertEquals("français", PlatformLocaleFormatter.languageName("fr", french))
        assertEquals("anglais", PlatformLocaleFormatter.languageName("EN", french))
        assertEquals("French", PlatformLocaleFormatter.languageName("fr", english))
    }

    @Test
    fun aLanguageThatThePlatformCannotNameOrAMalformedCodeHasNoName() {
        assertNull(PlatformLocaleFormatter.languageName("zzz", french))
        assertNull(PlatformLocaleFormatter.languageName("", french))
        assertNull(PlatformLocaleFormatter.languageName("fr-FR", french))
    }

    @Test
    fun theMonthAndTheYearAreWrittenInTheLanguageAndTheZone() {
        val zone = TimeZoneContext.System.get("Europe/Paris")
        assertEquals("mars 2026", PlatformLocaleFormatter.monthYear(at("2026-03-14 10:30"), french, zone))
        assertEquals("March 2026", PlatformLocaleFormatter.monthYear(at("2026-03-14 10:30"), english, zone))
        // Still March in UTC: only the zone given counts.
        assertEquals("avril 2026", PlatformLocaleFormatter.monthYear(at("2026-04-01 00:30"), french, zone))
    }

    @Test
    fun aGameOfTheSameDayIsToday() {
        assertEquals(RelativeDay.Today, day("2026-03-18 09:59", now = "2026-03-18 10:00"))
        assertEquals(RelativeDay.Today, day("2026-03-18 00:00", now = "2026-03-18 23:59"))
    }

    @Test
    fun midnightSeparatesTodayFromYesterday() {
        assertEquals(RelativeDay.Yesterday, day("2026-03-17 23:59", now = "2026-03-18 00:00"))
        assertEquals(RelativeDay.Yesterday, day("2026-03-17 00:00", now = "2026-03-18 23:59"))
        // Still the 17th in UTC: only the time zone of the device counts.
        assertEquals(RelativeDay.Yesterday, day("2026-03-17 23:45", now = "2026-03-18 00:30"))
    }

    @Test
    fun aDayOfTwentyThreeHoursIsStillOneDay() {
        assertEquals(RelativeDay.Yesterday, day("2026-03-29 00:30", now = "2026-03-30 00:10"))
        assertEquals(RelativeDay.Weekday("Samedi"), day("2026-03-28 23:50", now = "2026-03-30 00:10"))
    }

    @Test
    fun theFiveDaysBeforeYesterdayAreNamedInTheLanguage() {
        assertEquals(RelativeDay.Weekday("Lundi"), day("2026-03-16 23:59", now = "2026-03-18 00:00"))
        assertEquals(RelativeDay.Weekday("Jeudi"), day("2026-03-12 00:00", now = "2026-03-18 23:59"))
        assertEquals(RelativeDay.Weekday("Thursday"), day("2026-03-12 12:00", now = "2026-03-18 10:00", english))
    }

    @Test
    fun theSeventhDayBeforeAndOlderShowTheDate() {
        val inFrench = assertIs<RelativeDay.Date>(day("2026-03-11 23:59", now = "2026-03-18 00:00")).text
        assertTrue("11" in inFrench && "mars" in inFrench && "2026" in inFrench, inFrench)
        val inEnglish = assertIs<RelativeDay.Date>(day("2026-03-11 12:00", now = "2026-03-18 10:00", english)).text
        assertTrue("11" in inEnglish && "Mar" in inEnglish, inEnglish)
        assertIs<RelativeDay.Date>(day("2025-03-18 10:00", now = "2026-03-18 10:00"))
    }

    @Test
    fun aGameAfterNowIsToday() {
        assertEquals(RelativeDay.Today, day("2026-03-19 10:00", now = "2026-03-18 10:00"))
    }

    @Test
    fun timeDropsTheSeconds() {
        assertEquals("10:59", PlatformLocaleFormatter.formatTime("10:59:13"))
        assertNull(PlatformLocaleFormatter.formatTime("noon"))
    }
}
