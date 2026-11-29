package org.plantaludum.mobileapp.features.explore.data.mappers

import org.plantaludum.api.sdk.model.QuizDtoOut
import org.plantaludum.api.sdk.model.QuizSpeciesDtoOut
import org.plantaludum.mobileapp.features.explore.domain.Quiz
import org.plantaludum.mobileapp.features.explore.domain.QuizSpecies

fun QuizDtoOut.toQuiz() = Quiz(
    id = id,
    name = name,
    species = species.map { it.toQuizSpecies() },
)

// taxon/preview are populated by searchQuizzes(includeTaxon = true, includeTaxonPreview = true).
// Both stay null when the taxon isn't registered / has no cached media.
// ponytail: the API exposes no vernacular name, so commonName is left empty until an endpoint provides it.
fun QuizSpeciesDtoOut.toQuizSpecies() = QuizSpecies(
    taxonId = taxonId,
    scientificName = taxon?.scientificName.orEmpty(),
    commonName = "",
    imageUrl = preview?.url,
)
