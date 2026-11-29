package org.plantaludum.mobileapp.features.explore.domain

import org.plantaludum.mobileapp.core.domain.DataError
import org.plantaludum.mobileapp.core.domain.Result

interface QuizRepository {
    suspend fun getQuizzes(count: Int): Result<List<Quiz>, DataError.Remote>
}
