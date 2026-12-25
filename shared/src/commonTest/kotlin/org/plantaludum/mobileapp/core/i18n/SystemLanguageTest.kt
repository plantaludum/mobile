package org.plantaludum.mobileapp.core.i18n

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SystemLanguageTest {

    @Test
    fun theLanguagesOfASingleTagAreItsPrimarySubtag() {
        assertEquals("zh", DeviceLanguage { listOf("zh-Hans-CN") }.languages())
        assertEquals("nb", DeviceLanguage { listOf("nb-NO") }.languages())
        assertEquals("fr", DeviceLanguage { listOf("fr") }.languages())
    }

    @Test
    fun theLanguagesOfSeveralTagsKeepTheirOrder() {
        assertEquals("fr,de", DeviceLanguage { listOf("fr-FR", "de-DE") }.languages())
        assertEquals("de,fr", DeviceLanguage { listOf("de-DE", "fr-FR") }.languages())
        assertEquals("en,fr,de", DeviceLanguage { listOf("en-US", "fr-FR", "de-DE") }.languages())
    }

    @Test
    fun theRegionAndTheScriptDoNotChangeTheLanguages() {
        assertEquals(DeviceLanguage { listOf("fr-FR", "de-DE") }.languages(), DeviceLanguage { listOf("fr-CH", "de-AT") }.languages())
        assertEquals("fr,de", DeviceLanguage { listOf("fr-FR", "fr-CH", "de-DE") }.languages())
    }

    @Test
    fun theTagIsTheFirstPreferredOne() {
        assertEquals("fr-FR", DeviceLanguage { listOf("fr-FR", "de-DE") }.tag())
    }

    @Test
    fun thePlatformReportsATagAndItsLanguage() {
        assertTrue(getSystemLanguageTag().isNotBlank())
        assertEquals(primaryLanguageSubtag(getSystemLanguageTag()), getSystemLanguage())
    }
}
