package org.plantaludum.mobileapp.features.`quiz-create`.domain

import org.plantaludum.mobileapp.core.domain.Error
import org.plantaludum.mobileapp.core.domain.Result

/**
 * Smallest number of species a quiz can be published with. Mirrors `MIN_SPECIES` of the API
 * domain (`quiz/.../domain/Quiz.kt`); the server rejects fewer species with a 400, so both values
 * must change together.
 */
const val MIN_SPECIES = 4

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
        taxonIds: List<Long>,
    ): Result<String, QuizCreateError>
}
