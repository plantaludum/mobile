package org.plantaludum.mobileapp.core.i18n

import java.util.Locale
import kotlin.test.Test
import kotlin.test.assertEquals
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

    @Test
    fun timeDropsTheSecondsAndRejectsGarbage() {
        assertEquals("10:59", PlatformLocaleFormatter.formatTime("10:59:13"))
        assertEquals("14:35", PlatformLocaleFormatter.formatTime("14:35"))
        assertNull(PlatformLocaleFormatter.formatTime("25:00"))
        assertNull(PlatformLocaleFormatter.formatTime("noon"))
    }
}
