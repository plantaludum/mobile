package org.plantaludum.mobileapp.core.i18n

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SystemLanguageTest {

    @Test
    fun theLanguageIsThePrimarySubtagOfTheTag() {
        assertEquals("zh", DeviceLanguage { "zh-Hans-CN" }.language())
        assertEquals("nb", DeviceLanguage { "nb-NO" }.language())
        assertEquals("fr", DeviceLanguage { "fr" }.language())
    }

    @Test
    fun thePlatformReportsATagAndItsLanguage() {
        assertTrue(getSystemLanguageTag().isNotBlank())
        assertEquals(primaryLanguageSubtag(getSystemLanguageTag()), getSystemLanguage())
    }
}
