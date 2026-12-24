package org.plantaludum.mobileapp.features.`quiz-detail`.domain

/** A quiz as the detail screen shows it, served by `GET /quizzes/{id}/detail`. */
data class QuizDetail(
    val id: String,
    val name: String,
    /** Username of a user-registered quiz's author; null when unknown or for an official quiz. */
    val authorName: String?,
    /** Id of the author of a user-registered quiz, known even when [authorName] is not; null for another quiz. */
    val authorId: String?,
    val isOfficial: Boolean,
    val createdAt: String,
    /** In the order of the quiz. */
    val species: List<QuizDetailSpecies>,
)

data class QuizDetailSpecies(
    val taxonId: String,
    val scientificName: String?,
    val vernacularName: String?,
    val availability: ObservationsAvailability,
    /** At most three, chosen by the API; the app never selects nor completes images. */
    val observations: List<SpeciesObservation>,
) {
    /**
     * Same rule as the feed card: the French vernacular name when known, else the scientific name.
     * A taxon that the API does not know has neither, so its id is the last resort.
     */
    val displayName: String
        get() = vernacularName?.takeIf { it.isNotBlank() }
            ?: scientificName?.takeIf { it.isNotBlank() }
            ?: taxonId.toString()
}

/** Whether the API could serve images for a species. */
enum class ObservationsAvailability {
    READY,

    /** The API is still fetching images from GBIF; asking again soon can return them. */
    PENDING,

    /** No image now, and asking again soon would not change that. */
    UNAVAILABLE,
}

/** One observation of a species: one image and the facts of the information panel. */
data class SpeciesObservation(
    val id: Long,
    val imageUrl: String,
    val attributionText: String,
    val licenseType: String,
    val rightsHolder: String?,
    /** ISO `yyyy-MM-dd`. */
    val eventDate: String,
    /** `HH:mm:ss`, local time of the place; often absent at the source. */
    val eventTime: String?,
    /** ISO 3166-1 alpha-2; the app shows the country name in the device language. */
    val countryCode: String?,
    /** Place name in the language of the source; shown as is. */
    val locality: String?,
    val institutionCode: String?,
)
