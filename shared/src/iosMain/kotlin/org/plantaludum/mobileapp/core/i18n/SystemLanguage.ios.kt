package org.plantaludum.mobileapp.core.i18n

import platform.Foundation.NSLocale
import platform.Foundation.preferredLanguages

/**
 * The first preferred language of the user. `NSLocale.currentLocale` must not replace it: it is limited
 * to the localizations of the app bundle, so it reports `en` on a German device.
 */
actual fun getSystemLanguageTag(): String = NSLocale.preferredLanguages.firstOrNull() as? String ?: "en"

actual fun getSystemLanguage(): String = primaryLanguageSubtag(getSystemLanguageTag())

actual fun getSystemLanguageTags(): List<String> = languageTagsOf(NSLocale.preferredLanguages)

internal fun languageTagsOf(preferredLanguages: List<*>): List<String> =
    preferredLanguages.filterIsInstance<String>().ifEmpty { listOf("en") }
