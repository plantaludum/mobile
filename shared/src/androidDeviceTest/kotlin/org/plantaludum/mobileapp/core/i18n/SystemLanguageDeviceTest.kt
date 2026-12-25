package org.plantaludum.mobileapp.core.i18n

import android.os.LocaleList
import kotlin.test.Test
import kotlin.test.assertEquals

class SystemLanguageDeviceTest {

    private fun tagsWhenTheDefaultListIs(tags: String): List<String> {
        val before = LocaleList.getDefault()
        LocaleList.setDefault(LocaleList.forLanguageTags(tags))
        try {
            return getSystemLanguageTags()
        } finally {
            LocaleList.setDefault(before)
        }
    }

    @Test
    fun theTagsAreTheDefaultLocaleListInItsOrder() {
        assertEquals(listOf("en-US", "fr-FR", "de-DE"), tagsWhenTheDefaultListIs("en-US,fr-FR,de-DE"))
        assertEquals(listOf("de-DE"), tagsWhenTheDefaultListIs("de-DE"))
    }

    // Android puts a language chosen for the app alone at the head of the default list of its
    // process, before the languages of the device.
    @Test
    fun aLanguageChosenForTheAppAloneComesFirst() {
        assertEquals(listOf("fr-FR", "en-US", "de-DE"), tagsWhenTheDefaultListIs("fr-FR,en-US,de-DE"))
    }
}
