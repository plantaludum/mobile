package org.plantaludum.mobileapp.core.i18n

import java.util.Locale

/** The default locale also follows the per-app language of Android 13. */
actual fun getSystemLanguageTag(): String = Locale.getDefault().toLanguageTag()

// Derived from the tag because `Locale.language` returns the obsolete codes `in` and `iw` on old releases.
actual fun getSystemLanguage(): String = primaryLanguageSubtag(getSystemLanguageTag())
