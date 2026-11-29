package org.plantaludum.mobileapp.features.explore.domain

/** A quiz shown in the explore feed, made of the species the player has to recognize. */
data class Quiz(
    val id: String,
    val name: String,
    val species: List<QuizSpecies>,
    val isFavorite: Boolean = false,
)

data class QuizSpecies(
    val taxonId: Long,
    val scientificName: String,
    val commonName: String,
    val imageUrl: String?,
)
