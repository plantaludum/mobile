package org.plantaludum.mobileapp.core.i18n

import java.util.Locale
import kotlin.test.Test
import kotlin.test.assertEquals

class SystemLanguageAndroidTest {

    @Test
    fun theTagsKeepTheOrderOfTheLocales() {
        val locales = listOf(Locale.forLanguageTag("en-US"), Locale.forLanguageTag("fr-FR"), Locale.forLanguageTag("de-DE"))

        assertEquals(listOf("en-US", "fr-FR", "de-DE"), languageTagsOf(locales))
    }

    @Test
    fun aLanguageChosenForTheAppAloneComesFirst() {
        val perAppThenDevice = listOf(Locale.forLanguageTag("fr-FR"), Locale.forLanguageTag("en-US"), Locale.forLanguageTag("de-DE"))

        assertEquals(listOf("fr-FR", "en-US", "de-DE"), languageTagsOf(perAppThenDevice))
    }

    @Test
    fun aSingleLocaleGivesItsTagAlone() {
        assertEquals(listOf("de-DE"), languageTagsOf(listOf(Locale.GERMANY)))
    }

    @Test
    fun noLocaleGivesEnglish() {
        assertEquals(listOf("en"), languageTagsOf(emptyList()))
    }
}
