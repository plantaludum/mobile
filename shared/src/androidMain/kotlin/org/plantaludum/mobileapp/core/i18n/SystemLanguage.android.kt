package org.plantaludum.mobileapp.core.i18n

import android.os.LocaleList
import java.util.Locale

/** The default locale also follows the per-app language of Android 13. */
actual fun getSystemLanguageTag(): String = Locale.getDefault().toLanguageTag()

// Derived from the tag because `Locale.language` returns the obsolete codes `in` and `iw` on old releases.
actual fun getSystemLanguage(): String = primaryLanguageSubtag(getSystemLanguageTag())

/** The default locale list starts with the per-app language of Android 13, followed by the languages of the device. */
actual fun getSystemLanguageTags(): List<String> {
    val locales = LocaleList.getDefault()
    return languageTagsOf(List(locales.size()) { locales[it] })
}

internal fun languageTagsOf(locales: List<Locale>): List<String> =
    locales.map { it.toLanguageTag() }.ifEmpty { listOf("en") }
