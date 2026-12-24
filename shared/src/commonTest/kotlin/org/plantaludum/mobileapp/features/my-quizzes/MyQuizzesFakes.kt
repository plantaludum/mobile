package org.plantaludum.mobileapp.features.`my-quizzes`

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import org.plantaludum.mobileapp.core.domain.DataError
import org.plantaludum.mobileapp.core.domain.EmptyResult
import org.plantaludum.mobileapp.core.domain.Result
import org.plantaludum.mobileapp.features.`my-quizzes`.domain.MyQuiz
import org.plantaludum.mobileapp.features.`my-quizzes`.domain.MyQuizPage
import org.plantaludum.mobileapp.features.`my-quizzes`.domain.MyQuizPhoto
import org.plantaludum.mobileapp.features.`my-quizzes`.domain.MyQuizzesFilter
import org.plantaludum.mobileapp.features.`my-quizzes`.domain.MyQuizzesPreview
import org.plantaludum.mobileapp.features.`my-quizzes`.domain.MyQuizzesRepository
import org.plantaludum.mobileapp.features.`my-quizzes`.domain.QuizVisibility
import kotlin.time.Instant

internal fun myQuiz(
    id: String,
    visibility: QuizVisibility = QuizVisibility.PUBLIC,
    photo: MyQuizPhoto? = MyQuizPhoto("https://example.org/$id.jpg", "Alex — CC_BY", "CC_BY"),
    updatedAt: Instant? = Instant.fromEpochMilliseconds(0),
) = MyQuiz(id = id, name = "Quiz $id", plantCount = 7, photo = photo, visibility = visibility, updatedAt = updatedAt)

internal fun myQuizPage(vararg quizzes: MyQuiz, page: Int = 0, totalPages: Int = 1, total: Int = quizzes.size) =
    MyQuizPage(quizzes.toList(), page, totalPages, total)

/**
 * [answers] is the server, by filter then by page: a missing entry is a missing connection.
 * [beforePage] runs inside each page request, so that a test can hold an answer back. [kept] is
 * the preview that the device holds, and [onRefresh] the request.
 */
internal class FakeMyQuizzesRepository : MyQuizzesRepository {
    val answers = mutableMapOf<Pair<MyQuizzesFilter, Int>, Result<MyQuizPage, DataError.Remote>>()
    val pageCalls = mutableListOf<Pair<MyQuizzesFilter, Int>>()
    var beforePage: suspend (filter: MyQuizzesFilter, page: Int) -> Unit = { _, _ -> }
    val kept = MutableStateFlow<MyQuizzesPreview?>(null)
    var refreshCalls = 0
    var onRefresh: suspend () -> EmptyResult<DataError> = { Result.Success(Unit) }

    override suspend fun page(filter: MyQuizzesFilter, page: Int): Result<MyQuizPage, DataError.Remote> {
        pageCalls += filter to page
        beforePage(filter, page)
        return answers[filter to page] ?: Result.Error(DataError.Remote.NO_INTERNET)
    }

    override fun observePreview(): Flow<MyQuizzesPreview?> = kept

    override suspend fun refreshPreview(): EmptyResult<DataError> {
        refreshCalls++
        return onRefresh()
    }
}
