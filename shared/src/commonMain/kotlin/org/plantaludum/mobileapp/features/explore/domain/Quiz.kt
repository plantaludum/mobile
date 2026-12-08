package org.plantaludum.mobileapp.features.explore.domain

/** A quiz shown in the explore feed, made of the species the player has to recognize. */
data class Quiz(
    val id: String,
    val name: String,
    val species: List<QuizSpecies>,
    /** Server creation timestamp (ISO-8601); the default list order is `createdAt DESC, id ASC`. */
    val createdAt: String = "",
    /**
     * EXP-02C: author username as published by the API (`includeAuthor=true`); null when unknown,
     * and always null for official or system quizzes. Shown raw, never interpreted.
     */
    val authorName: String? = null,
    /** EXP-02C: official (EDITORIAL) quiz — drives the "Official" badge, which wins over any name. */
    val isOfficial: Boolean = false,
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
