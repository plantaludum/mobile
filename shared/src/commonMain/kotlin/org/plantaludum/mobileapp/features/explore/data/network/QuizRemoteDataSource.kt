package org.plantaludum.mobileapp.features.explore.data.network

import org.plantaludum.api.sdk.model.QuizDtoOut
import org.plantaludum.mobileapp.core.domain.DataError
import org.plantaludum.mobileapp.core.domain.Result

interface QuizRemoteDataSource {
    suspend fun searchQuizzes(count: Int): Result<List<QuizDtoOut>, DataError.Remote>
}
