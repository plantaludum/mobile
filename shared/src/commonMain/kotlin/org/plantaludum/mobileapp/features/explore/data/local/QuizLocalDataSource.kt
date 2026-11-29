package org.plantaludum.mobileapp.features.explore.data.local

import org.plantaludum.mobileapp.features.explore.domain.Quiz

/** Local (cache) access for quizzes, in domain terms. Hides the Room DAO from the repository. */
interface QuizLocalDataSource {
    suspend fun getCachedQuizzes(): List<Quiz>
    suspend fun replaceFeed(quizzes: List<Quiz>)
}
