package org.plantaludum.mobileapp.features.`quiz-play`.domain

import org.plantaludum.mobileapp.features.`quiz-detail`.domain.ObservationsAvailability
import org.plantaludum.mobileapp.features.`quiz-detail`.domain.QuizDetail

/**
 * The quiz as the settings of a game see it, to say which plants can be played. A species whose
 * images the API is still fetching has no photo here, like a species without any: a game cannot
 * wait for them. A game does not play these photos: `GamePreparer` draws its own.
 */
fun QuizDetail.toPlayableQuiz(): PlayableQuiz = PlayableQuiz(
    id = id,
    name = name,
    plants = species.map { species ->
        QuizPlant(
            taxonId = species.taxonId,
            scientificName = species.scientificName,
            vernacularName = species.vernacularName,
            photos = if (species.availability != ObservationsAvailability.READY) emptyList() else species.observations.map {
                PlantPhoto(id = it.id, url = it.imageUrl, attributionText = it.attributionText, licenseType = it.licenseType)
            },
        )
    },
)
