package org.plantaludum.mobileapp.features.`quiz-detail`

import org.plantaludum.mobileapp.features.`quiz-detail`.domain.ObservationsAvailability
import org.plantaludum.mobileapp.features.`quiz-detail`.domain.QuizDetail
import org.plantaludum.mobileapp.features.`quiz-detail`.domain.QuizDetailRepository
import org.plantaludum.mobileapp.features.`quiz-detail`.domain.QuizDetailResult
import org.plantaludum.mobileapp.features.`quiz-detail`.domain.QuizDetailSpecies
import org.plantaludum.mobileapp.features.`quiz-detail`.domain.SpeciesObservation

internal fun speciesObservation(id: Long) = SpeciesObservation(
    id = id, imageUrl = "https://example.org/$id.jpg", attributionText = "Alex — CC_BY", licenseType = "CC_BY",
    rightsHolder = null, eventDate = "2021-05-21", eventTime = "10:59:13",
    countryCode = "ES", locality = "Madrid", institutionCode = "iNaturalist",
)

internal fun detailSpecies(taxonId: String, availability: ObservationsAvailability = ObservationsAvailability.READY) = QuizDetailSpecies(
    taxonId = taxonId, scientificName = "Taxon $taxonId", vernacularName = null, availability = availability,
    observations = if (availability == ObservationsAvailability.READY) listOf(speciesObservation(taxonId.toLong() * 10)) else emptyList(),
)

internal fun quizDetail(id: String = "q1", vararg availability: ObservationsAvailability) = QuizDetail(
    id = id, name = "Quiz $id", authorName = "alex", authorId = null, isOfficial = false, createdAt = "2026-01-01T00:00:00",
    species = availability.mapIndexed { index, a -> detailSpecies("${index + 1}", a) },
)

/** Answers in order; the last answer repeats. */
internal class FakeQuizDetailRepository(vararg answers: QuizDetailResult) : QuizDetailRepository {
    private val queue = answers.toMutableList()
    var loads = 0
    override suspend fun load(quizId: String): QuizDetailResult {
        loads++
        return if (queue.size > 1) queue.removeAt(0) else queue.single()
    }
}
