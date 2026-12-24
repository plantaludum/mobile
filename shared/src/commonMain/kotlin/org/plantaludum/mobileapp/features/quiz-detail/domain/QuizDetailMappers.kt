package org.plantaludum.mobileapp.features.`quiz-detail`.domain

import org.plantaludum.api.sdk.model.QuizDetailDtoOut
import org.plantaludum.api.sdk.model.QuizDetailSpeciesDtoOut
import org.plantaludum.api.sdk.model.SpeciesObservationDtoOut
import org.plantaludum.mobileapp.features.explore.domain.Quiz
import org.plantaludum.mobileapp.features.explore.domain.QuizSpecies

fun QuizDetailDtoOut.toDomain(): QuizDetail = QuizDetail(
    id = id,
    name = name,
    authorName = authorName?.takeIf { it.isNotBlank() },
    authorId = authorId?.takeIf { type == QuizDetailDtoOut.Type.USER_REGISTERED && it.isNotBlank() },
    isOfficial = type == QuizDetailDtoOut.Type.EDITORIAL,
    createdAt = createdAt,
    species = species.map { it.toDomain() },
)

private fun QuizDetailSpeciesDtoOut.toDomain(): QuizDetailSpecies = QuizDetailSpecies(
    taxonId = taxonId,
    scientificName = scientificName,
    vernacularName = vernacularName,
    availability = when (observationsStatus) {
        QuizDetailSpeciesDtoOut.ObservationsStatus.READY -> ObservationsAvailability.READY
        QuizDetailSpeciesDtoOut.ObservationsStatus.PENDING -> ObservationsAvailability.PENDING
        // A value added by a newer API must not crash an older app.
        QuizDetailSpeciesDtoOut.ObservationsStatus.UNAVAILABLE,
        QuizDetailSpeciesDtoOut.ObservationsStatus.UNKNOWN_DEFAULT_OPEN_API -> ObservationsAvailability.UNAVAILABLE
    },
    observations = observations.map { it.toDomain() },
)

private fun SpeciesObservationDtoOut.toDomain(): SpeciesObservation = SpeciesObservation(
    id = id,
    imageUrl = image.url,
    attributionText = image.attributionText,
    licenseType = image.licenseType,
    rightsHolder = image.rightsHolder,
    eventDate = eventDate,
    eventTime = eventTime,
    countryCode = countryCode,
    locality = locality,
    institutionCode = institutionCode,
)

/**
 * The card model that the favorites store expects when the heart is toggled from the detail. The
 * store keeps it as the offline snapshot, so each species carries the first image of the detail.
 */
fun QuizDetail.toQuiz(): Quiz = Quiz(
    id = id,
    name = name,
    createdAt = createdAt,
    authorName = authorName,
    isOfficial = isOfficial,
    authorId = authorId,
    species = species.map { s ->
        val first = s.observations.firstOrNull()
        QuizSpecies(
            taxonId = s.taxonId,
            scientificName = s.scientificName ?: s.displayName,
            vernacularName = s.vernacularName,
            imageUrl = first?.imageUrl,
            attributionText = first?.attributionText,
            licenseType = first?.licenseType,
        )
    },
)
