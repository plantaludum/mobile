package org.plantaludum.mobileapp.core.i18n

/** BCP 47 tag of the language the user prefers on this device, for example `fr-FR`. */
expect fun getSystemLanguageTag(): String

/** Primary language subtag of [getSystemLanguageTag], for example `fr`. */
expect fun getSystemLanguage(): String

/**
 * BCP 47 tags of the languages the user prefers on this device, in the order of preference, for
 * example `fr-FR`, `en-US`. Never empty: `en` when the device reports no language.
 */
expect fun getSystemLanguageTags(): List<String>

/** The device languages as an injectable value, so that a test can change them between two calls. */
fun interface DeviceLanguage {
    fun tags(): List<String>
}

/** The tag of the first preferred language. */
fun DeviceLanguage.tag(): String = tags().first()

/**
 * The primary subtags of the current tags, in the order of preference, each one once, joined by
 * commas: `fr,de` for `fr-FR`, `fr-CH`, `de-DE`. It is the marker of a cached plant name, because
 * a name served as a fallback depends on the whole list.
 */
fun DeviceLanguage.languages(): String = tags().map(::primaryLanguageSubtag).distinct().joinToString(",")

internal fun primaryLanguageSubtag(tag: String): String = tag.substringBefore('-').lowercase()
