package org.plantaludum.mobileapp.features.`quiz-create`

import kotlinx.coroutines.CompletableDeferred
import org.plantaludum.mobileapp.core.domain.EmptyResult
import org.plantaludum.mobileapp.core.domain.Result
import org.plantaludum.mobileapp.features.`quiz-create`.domain.QuizDeleteError
import org.plantaludum.mobileapp.features.`quiz-create`.domain.QuizDeleteRepository

internal class FakeQuizDeleteRepository(var answer: EmptyResult<QuizDeleteError> = Result.Success(Unit)) : QuizDeleteRepository {
    val deleted = mutableListOf<String>()

    /** When set, a deletion waits for it, so that a test can act while the request is in flight. */
    var gate: CompletableDeferred<Unit>? = null

    override suspend fun delete(quizId: String): EmptyResult<QuizDeleteError> {
        deleted += quizId
        gate?.await()
        return answer
    }
}
