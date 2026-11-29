package org.plantaludum.mobileapp.features.explore.domain

/** A quiz shown in the explore feed, made of the species the player has to recognize. */
data class Quiz(
    val id: String,
    val name: String,
    val species: List<QuizSpecies>,
    /** Server creation timestamp (ISO-8601); the default list order is `createdAt DESC, id ASC`. */
    val createdAt: String = "",
)

data class QuizSpecies(
    val taxonId: Long,
    val scientificName: String,
    val vernacularName: String? = null,
    val imageUrl: String? = null,
    val attributionText: String? = null,
    val licenseType: String? = null,
) {
    /**
     * Name shown on the card: the preferred French vernacular name when known, otherwise
     * the scientific name (NQ1=A). A blank vernacular is treated as missing.
     */
    val displayName: String
        get() = vernacularName?.takeIf { it.isNotBlank() } ?: scientificName
}
