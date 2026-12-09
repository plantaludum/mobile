package org.plantaludum.mobileapp.core.i18n

import platform.Foundation.NSLocale
import kotlin.test.Test
import kotlin.test.assertEquals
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

    @Test
    fun timeDropsTheSeconds() {
        assertEquals("10:59", PlatformLocaleFormatter.formatTime("10:59:13"))
        assertNull(PlatformLocaleFormatter.formatTime("noon"))
    }
}
