package org.plantaludum.mobileapp.core.i18n

import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import kotlinx.datetime.TimeZoneContext
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class LocaleFormatterAndroidTest {

    @Test
    fun countryNameFollowsTheRequestedLanguage() {
        assertEquals("Espagne", PlatformLocaleFormatter.countryName("ES", Locale.FRENCH))
        assertEquals("Spain", PlatformLocaleFormatter.countryName("es", Locale.ENGLISH))
    }

    @Test
    fun anUnknownOrMalformedCodeHasNoName() {
        assertNull(PlatformLocaleFormatter.countryName("ZZ", Locale.FRENCH))
        assertNull(PlatformLocaleFormatter.countryName("ESP", Locale.FRENCH))
        assertNull(PlatformLocaleFormatter.countryName("", Locale.FRENCH))
    }

    @Test
    fun dateIsFormattedForTheLocaleAndRepeatedCallsAgree() {
        val first = PlatformLocaleFormatter.formatDate("2021-05-21", Locale.FRENCH)
        assertTrue("2021" in first && "mai" in first, first)
        assertEquals(first, PlatformLocaleFormatter.formatDate("2021-05-21", Locale.FRENCH))
        assertTrue("May" in PlatformLocaleFormatter.formatDate("2021-05-21", Locale.ENGLISH))
    }

    @Test
    fun anUnreadableDateIsReturnedAsIs() {
        assertEquals("21/05/2021", PlatformLocaleFormatter.formatDate("21/05/2021", Locale.FRENCH))
    }

    private val paris = TimeZone.getTimeZone("Europe/Paris")

    /** The instant of a `yyyy-MM-dd HH:mm` local time in Paris. */
    private fun at(local: String): Long =
        SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.ROOT).apply { timeZone = paris }.parse(local)!!.time

    private fun day(event: String, now: String, locale: Locale = Locale.FRENCH) =
        PlatformLocaleFormatter.relativeDay(at(event), at(now), locale, TimeZoneContext.System.get(paris.id))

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
        assertEquals(RelativeDay.Weekday("Thursday"), day("2026-03-12 12:00", now = "2026-03-18 10:00", Locale.ENGLISH))
    }

    @Test
    fun theSeventhDayBeforeAndOlderShowTheDate() {
        val french = assertIs<RelativeDay.Date>(day("2026-03-11 23:59", now = "2026-03-18 00:00")).text
        assertTrue("11" in french && "mars" in french && "2026" in french, french)
        val english = assertIs<RelativeDay.Date>(day("2026-03-11 12:00", now = "2026-03-18 10:00", Locale.ENGLISH)).text
        assertTrue("11" in english && "Mar" in english, english)
        assertIs<RelativeDay.Date>(day("2025-03-18 10:00", now = "2026-03-18 10:00"))
    }

    @Test
    fun aGameAfterNowIsToday() {
        assertEquals(RelativeDay.Today, day("2026-03-19 10:00", now = "2026-03-18 10:00"))
    }

    @Test
    fun aMonthIsNamedAloneAndInFullInTheLanguage() {
        assertEquals("décembre", PlatformLocaleFormatter.monthName(12, Locale.FRENCH))
        assertEquals("December", PlatformLocaleFormatter.monthName(12, Locale.ENGLISH))
        assertEquals("janvier", PlatformLocaleFormatter.monthName(1, Locale.FRENCH))
        assertEquals("August", PlatformLocaleFormatter.monthName(8, Locale.ENGLISH))
        assertEquals(12, (1..12).map { PlatformLocaleFormatter.monthName(it, Locale.FRENCH) }.toSet().size)
        listOf(0, 13, -1).forEach { assertEquals("", PlatformLocaleFormatter.monthName(it, Locale.FRENCH)) }
    }

    @Test
    fun aLanguageIsNamedInTheRequestedLanguage() {
        assertEquals("français", PlatformLocaleFormatter.languageName("fr", Locale.FRENCH))
        assertEquals("anglais", PlatformLocaleFormatter.languageName("EN", Locale.FRENCH))
        assertEquals("French", PlatformLocaleFormatter.languageName("fr", Locale.ENGLISH))
    }

    @Test
    fun aLanguageThatThePlatformCannotNameOrAMalformedCodeHasNoName() {
        assertNull(PlatformLocaleFormatter.languageName("zzz", Locale.FRENCH))
        assertNull(PlatformLocaleFormatter.languageName("", Locale.FRENCH))
        assertNull(PlatformLocaleFormatter.languageName("fr-FR", Locale.FRENCH))
    }

    @Test
    fun theMonthAndTheYearAreWrittenInTheLanguageAndTheZone() {
        val zone = TimeZoneContext.System.get(paris.id)
        assertEquals("mars 2026", PlatformLocaleFormatter.monthYear(at("2026-03-14 10:30"), Locale.FRENCH, zone))
        assertEquals("March 2026", PlatformLocaleFormatter.monthYear(at("2026-03-14 10:30"), Locale.ENGLISH, zone))
        // Still March in UTC: only the zone given counts.
        assertEquals("avril 2026", PlatformLocaleFormatter.monthYear(at("2026-04-01 00:30"), Locale.FRENCH, zone))
    }

    @Test
    fun timeDropsTheSecondsAndRejectsGarbage() {
        assertEquals("10:59", PlatformLocaleFormatter.formatTime("10:59:13"))
        assertEquals("14:35", PlatformLocaleFormatter.formatTime("14:35"))
        assertNull(PlatformLocaleFormatter.formatTime("25:00"))
        assertNull(PlatformLocaleFormatter.formatTime("noon"))
    }
}
