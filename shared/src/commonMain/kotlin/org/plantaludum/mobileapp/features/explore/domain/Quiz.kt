package org.plantaludum.mobileapp.features.explore.domain

/** A quiz shown in the explore feed, made of the species the player has to recognize. */
data class Quiz(
    val id: String,
    val name: String,
    val species: List<QuizSpecies>,
    /** Server creation timestamp (ISO-8601); the default list order is `createdAt DESC, id ASC`. */
    val createdAt: String = "",
    /**
     * Author username as published by the API (`includeAuthor=true`); null when unknown, and
     * always null for official or system quizzes. Shown raw, never interpreted.
     */
    val authorName: String? = null,
    /** Official (EDITORIAL) quiz. Drives the "Official" badge, which wins over any author name. */
    val isOfficial: Boolean = false,
    /**
     * Id of the author of a community quiz, which the profile of the author is read by. Null for
     * an official or system quiz, and on a card stored before the id was kept.
     */
    val authorId: String? = null,
)

data class QuizSpecies(
    val taxonId: String,
    val scientificName: String,
    val vernacularName: String? = null,
    val imageUrl: String? = null,
    val attributionText: String? = null,
    val licenseType: String? = null,
) {
    /**
     * Name shown on the card: the preferred French vernacular name when known, otherwise
     * the scientific name. A blank vernacular is treated as missing.
     */
    val displayName: String
        get() = vernacularName?.takeIf { it.isNotBlank() } ?: scientificName
}
