package org.plantaludum.mobileapp.features.`quiz-play`.domain

/**
 * The names of one plant as [names] asks. A missing name falls back to the other one, so that the
 * label is empty only for a plant without any name. The common name starts with a capital, as
 * everywhere else in the app, because the API gives it in lower case for some sources.
 */
fun QuizPlant.label(names: NameDisplay): PlantLabel {
    val common = vernacularName?.trim()?.takeIf { it.isNotEmpty() }?.replaceFirstChar(Char::titlecase)
    val scientific = scientificName?.trim()?.takeIf { it.isNotEmpty() }
    return when (names) {
        NameDisplay.BOTH -> PlantLabel(taxonId, common, scientific)
        NameDisplay.COMMON -> if (common != null) PlantLabel(taxonId, common, null) else PlantLabel(taxonId, null, scientific)
        NameDisplay.SCIENTIFIC -> if (scientific != null) PlantLabel(taxonId, null, scientific) else PlantLabel(taxonId, common, null)
    }
}

/**
 * The answers of one question. With common names only, two plants can share a name, and the player
 * could not tell them apart, so these answers also show their scientific name.
 */
fun List<QuizPlant>.toAnswers(names: NameDisplay): List<Answer> {
    val labels = map { it.label(names) }
    val sharedCommonNames = if (names != NameDisplay.COMMON) emptySet() else labels
        .mapNotNull { it.common?.lowercase() }
        .groupingBy { it }.eachCount()
        .filterValues { it > 1 }.keys
    return mapIndexed { index, plant ->
        val label = labels[index]
        val shared = label.common?.lowercase() in sharedCommonNames
        Answer(plant.taxonId, if (shared) plant.label(NameDisplay.BOTH) else label)
    }
}
