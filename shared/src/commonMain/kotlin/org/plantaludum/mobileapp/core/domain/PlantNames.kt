package org.plantaludum.mobileapp.core.domain

import org.plantaludum.mobileapp.core.preferences.PlantNameDisplay

/** The names to draw for a plant: [first], then [second] when two names are shown. */
data class PlantNames(
    val first: String,
    val second: String? = null,
    /** [first] is the scientific name, which is drawn in italics. A [second] name is always scientific. */
    val firstIsScientific: Boolean = false,
)

/**
 * The names that a plant shows outside a game for [display]. This is the only place that formats
 * them: a game has its own rules, which also tell apart two answers with the same common name.
 *
 * A blank name counts as missing. A choice never hides the only name of a plant: without a
 * vernacular name the scientific name is shown, and the reverse. Null when the plant has no name
 * at all, which the caller handles.
 */
fun plantNames(vernacularName: String?, scientificName: String?, display: PlantNameDisplay): PlantNames? {
    val vernacular = vernacularName?.trim()?.takeIf { it.isNotEmpty() }?.replaceFirstChar(Char::titlecase)
    val scientific = scientificName?.trim()?.takeIf { it.isNotEmpty() }
    return when {
        vernacular == null && scientific == null -> null
        vernacular == null -> PlantNames(first = scientific!!, firstIsScientific = true)
        scientific == null -> PlantNames(first = vernacular)
        else -> when (display) {
            PlantNameDisplay.BOTH -> PlantNames(first = vernacular, second = scientific)
            PlantNameDisplay.COMMON -> PlantNames(first = vernacular)
            PlantNameDisplay.SCIENTIFIC -> PlantNames(first = scientific, firstIsScientific = true)
        }
    }
}
