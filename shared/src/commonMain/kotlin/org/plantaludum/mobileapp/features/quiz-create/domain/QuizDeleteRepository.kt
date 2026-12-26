package org.plantaludum.mobileapp.features.`quiz-create`.domain

import org.plantaludum.mobileapp.core.domain.EmptyResult
import org.plantaludum.mobileapp.core.domain.Error

enum class QuizDeleteError : Error {
    /** No answer from the server: no connection or a timeout. */
    NO_CONNECTION,
    OTHER,
}

interface QuizDeleteRepository {
    /**
     * Deletes the quiz of the signed-in user, and its favorite from the device. A quiz that the
     * server no longer knows counts as deleted. A failure changes nothing and nothing is sent later.
     */
    suspend fun delete(quizId: String): EmptyResult<QuizDeleteError>
}
