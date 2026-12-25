package org.plantaludum.mobileapp.core.i18n

import platform.Foundation.NSLocale
import platform.Foundation.preferredLanguages
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SystemLanguageIosTest {

    @Test
    fun theTagsAreThePreferredLanguagesInTheirOrder() {
        assertEquals(listOf("en-US", "fr-FR", "de-DE"), languageTagsOf(listOf("en-US", "fr-FR", "de-DE")))
        assertEquals(listOf("de-DE"), languageTagsOf(listOf("de-DE")))
    }

    @Test
    fun noPreferredLanguageGivesEnglish() {
        assertEquals(listOf("en"), languageTagsOf(emptyList<String>()))
    }

    @Test
    fun theDeviceReportsItsPreferredLanguages() {
        val tags = getSystemLanguageTags()

        assertTrue(tags.isNotEmpty() && tags.none { it.isBlank() }, tags.toString())
        assertEquals(NSLocale.preferredLanguages.filterIsInstance<String>().ifEmpty { listOf("en") }, tags)
        assertEquals(getSystemLanguageTag(), tags.first())
    }
}
