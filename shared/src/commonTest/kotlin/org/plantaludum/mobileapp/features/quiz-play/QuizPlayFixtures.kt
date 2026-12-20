package org.plantaludum.mobileapp.features.`quiz-play`

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import org.plantaludum.mobileapp.core.preferences.UserPreferences
import org.plantaludum.mobileapp.features.`quiz-detail`.domain.ObservationsAvailability
import org.plantaludum.mobileapp.features.`quiz-detail`.domain.QuizDetail
import org.plantaludum.mobileapp.features.`quiz-detail`.domain.QuizDetailSpecies
import org.plantaludum.mobileapp.features.`quiz-detail`.speciesObservation
import org.plantaludum.mobileapp.features.`quiz-play`.domain.PlantPhoto
import org.plantaludum.mobileapp.features.`quiz-play`.domain.PlayableQuiz
import org.plantaludum.mobileapp.features.`quiz-play`.domain.QuizPlant

internal fun plant(
    id: Int,
    photos: Int = 3,
    scientific: String? = "Taxon $id",
    common: String? = "Plant $id",
) = QuizPlant(
    taxonId = "$id",
    scientificName = scientific,
    vernacularName = common,
    photos = List(photos) { PlantPhoto(id = id * 100L + it, url = "https://example.org/$id-$it.jpg", attributionText = "Alex", licenseType = "CC_BY") },
)

/** A quiz whose plants have the given numbers of photos, with ids starting at 1. */
internal fun playableQuiz(vararg photoCounts: Int) = PlayableQuiz(
    id = "q1",
    name = "Quiz q1",
    plants = photoCounts.mapIndexed { index, photos -> plant(index + 1, photos) },
)

/** A quiz detail whose species have the given numbers of images, with ids starting at 1. */
internal fun quizDetailWithPhotos(vararg photoCounts: Int, pending: Set<Int> = emptySet()) = QuizDetail(
    id = "q1", name = "Quiz q1", authorName = "alex", isOfficial = false, createdAt = "2026-01-01T00:00:00",
    species = photoCounts.mapIndexed { index, photos ->
        val id = index + 1
        QuizDetailSpecies(
            taxonId = "$id",
            scientificName = "Taxon $id",
            vernacularName = "Plant $id",
            availability = when {
                id in pending -> ObservationsAvailability.PENDING
                photos == 0 -> ObservationsAvailability.UNAVAILABLE
                else -> ObservationsAvailability.READY
            },
            observations = List(photos) { speciesObservation(id * 100L + it) },
        )
    },
)

internal class FakeUserPreferences(lastGameSettings: String? = null) : UserPreferences {
    private val photos = MutableStateFlow(true)
    override val showSpeciesPhotos: Flow<Boolean> = photos
    override suspend fun setShowSpeciesPhotos(show: Boolean) {
        photos.value = show
    }

    val stored = MutableStateFlow(lastGameSettings)
    override val lastGameSettings: Flow<String?> = stored
    override suspend fun setLastGameSettings(settings: String) {
        stored.value = settings
    }
}
