package org.plantaludum.mobileapp.features.favorites.data.local

import kotlin.time.ExperimentalTime
import kotlin.time.Instant

/**
 * Like times are stored as fixed-width UTC text (`YYYY-MM-DDTHH:MM:SS.mmmZ`) because the store
 * orders favorites with a SQL string sort. `Instant.toString()` drops a zero fraction, and then
 * `...:01Z` would sort after `...:01.001Z`.
 */
@OptIn(ExperimentalTime::class)
fun likedAtOf(instant: Instant): String {
    val iso = Instant.fromEpochMilliseconds(instant.toEpochMilliseconds()).toString().removeSuffix("Z")
    val seconds = iso.substringBefore('.')
    val fraction = iso.substringAfter('.', missingDelimiterValue = "")
    return "$seconds.${fraction.padEnd(3, '0').take(3)}Z"
}

/**
 * Normalizes a like time sent by the server. The API sends a local date-time without offset; it is
 * read as UTC, which keeps the relative order of the server likes. An unreadable value is kept as is.
 */
@OptIn(ExperimentalTime::class)
fun likedAtOf(serverValue: String): String {
    val hasOffset = serverValue.endsWith("Z") || OFFSET.containsMatchIn(serverValue)
    return runCatching { likedAtOf(Instant.parse(if (hasOffset) serverValue else serverValue + "Z")) }
        .getOrDefault(serverValue)
}

private val OFFSET = Regex("[+-]\\d{2}:\\d{2}$")
