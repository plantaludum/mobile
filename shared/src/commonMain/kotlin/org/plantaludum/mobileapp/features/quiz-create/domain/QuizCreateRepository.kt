package org.plantaludum.mobileapp.features.`quiz-create`.domain

import kotlinx.serialization.Serializable
import org.plantaludum.mobileapp.core.domain.EmptyResult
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
 * (`quiz/.../domain/Quiz.kt`); the server rejects more species with a 400, so both values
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
    /** The observations pinned to the species in the quiz being edited; empty for a species added in the form. */
    val observationIds: List<Long> = emptyList(),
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

/** A quiz as the edit form reads it from the server. */
data class EditableQuiz(
    val name: String,
    /** Null for a visibility that the form does not offer, such as `FRIEND` or `UNLISTED`. */
    val visibility: QuizVisibilityChoice?,
    /** In the order of the quiz. */
    val species: List<DraftSpecies>,
)

sealed interface QuizCreateError : Error {
    /** No answer from the server: no connection or a timeout. */
    data object Network : QuizCreateError

    /** A 5xx answer. */
    data object Server : QuizCreateError

    /** A 400: the server refused the payload that the form let through. */
    data object Validation : QuizCreateError

    /** A 401 or 403: the session is not valid or lacks the USER role. */
    data object Auth : QuizCreateError

    /** A 404: the quiz being edited no longer exists. */
    data object NotFound : QuizCreateError

    data object Unknown : QuizCreateError
}

interface QuizCreateRepository {
    /** Creates the quiz and returns the id the server gave it. */
    suspend fun create(
        name: String,
        visibility: QuizVisibilityChoice,
        taxonIds: List<String>,
    ): Result<String, QuizCreateError>

    /** Reads the quiz to edit. */
    suspend fun load(quizId: String): Result<EditableQuiz, QuizCreateError>

    /** Replaces the name, the visibility and the species of the quiz, the pinned observations included. */
    suspend fun update(
        quizId: String,
        name: String,
        visibility: QuizVisibilityChoice,
        species: List<DraftSpecies>,
    ): EmptyResult<QuizCreateError>
}
