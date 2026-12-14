package org.plantaludum.mobileapp.core.i18n

/** BCP 47 tag of the language the user prefers on this device, for example `fr-FR`. */
expect fun getSystemLanguageTag(): String

/** Primary language subtag of [getSystemLanguageTag], for example `fr`. */
expect fun getSystemLanguage(): String

/** The device language as an injectable value, so that a test can change it between two calls. */
fun interface DeviceLanguage {
    fun tag(): String
}

/** Primary language subtag of the current tag. */
fun DeviceLanguage.language(): String = primaryLanguageSubtag(tag())

internal fun primaryLanguageSubtag(tag: String): String = tag.substringBefore('-').lowercase()
