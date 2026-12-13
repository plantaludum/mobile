package org.plantaludum.mobileapp.features.`quiz-create`.domain

import kotlinx.serialization.Serializable
import org.plantaludum.mobileapp.core.domain.Error
import org.plantaludum.mobileapp.core.domain.Result

/**
 * Smallest number of species a quiz can be published with. Mirrors `MIN_SPECIES` of the API
 * domain (`quiz/.../domain/Quiz.kt`); the server rejects fewer species with a 400, so both values
 * must change together.
 */
const val MIN_SPECIES = 4

/**
 * Largest number of species a quiz can be published with. Mirrors `MAX_SPECIES` of the API domain
 * (`quiz/.../domain/Quiz.kt`, spec 008); the server rejects more species with a 400, so both values
 * must change together. The taxon search caps its excluded ids at the same value.
 */
const val MAX_SPECIES = 10

/**
 * A species of the quiz draft, with the names the form lists. Serializable because the species
 * screen hands its selection back through the saved state of the navigation entry.
 */
@Serializable
data class DraftSpecies(
    val taxonId: String,
    val vernacularName: String?,
    val scientificNameFull: String,
) {
    /** Same rule as the species cards: the French name when known, otherwise the scientific name. */
    val displayName: String
        get() = vernacularName?.takeIf { it.isNotBlank() } ?: scientificNameFull
}

/**
 * The visibilities the creation form offers. The API also accepts `FRIEND` and `UNLISTED`, but
 * friends are out of the MVP, so this type makes them impossible to send.
 */
enum class QuizVisibilityChoice { Public, Private }

sealed interface QuizCreateError : Error {
    /** No answer from the server: no connection or a timeout. */
    data object Network : QuizCreateError

    /** A 5xx answer. */
    data object Server : QuizCreateError

    /** A 400: the server refused the payload that the form let through. */
    data object Validation : QuizCreateError

    /** A 401 or 403: the session is not valid or lacks the USER role. */
    data object Auth : QuizCreateError

    data object Unknown : QuizCreateError
}

interface QuizCreateRepository {
    /** Creates the quiz and returns the id the server gave it. */
    suspend fun create(
        name: String,
        visibility: QuizVisibilityChoice,
        taxonIds: List<String>,
    ): Result<String, QuizCreateError>
}
