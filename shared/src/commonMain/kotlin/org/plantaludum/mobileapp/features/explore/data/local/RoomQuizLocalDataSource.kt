package org.plantaludum.mobileapp.features.explore.data.local

import kotlin.time.Clock
import kotlin.time.ExperimentalTime
import org.plantaludum.mobileapp.core.database.quiz.QuizDao
import org.plantaludum.mobileapp.features.explore.domain.Quiz

class RoomQuizLocalDataSource(
    private val quizDao: QuizDao,
) : QuizLocalDataSource {

    override suspend fun getCachedQuizzes(): List<Quiz> =
        quizDao.getQuizzesWithTaxons().map { it.toQuiz() }

    @OptIn(ExperimentalTime::class)
    override suspend fun replaceFeed(quizzes: List<Quiz>) {
        val rows = quizzes.toCache(Clock.System.now().toEpochMilliseconds())
        quizDao.replaceFeed(rows.quizzes, rows.taxons, rows.crossRefs)
    }
}
