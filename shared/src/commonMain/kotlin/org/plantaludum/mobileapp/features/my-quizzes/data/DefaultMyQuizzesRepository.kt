package org.plantaludum.mobileapp.features.`my-quizzes`.data

import kotlinx.coroutines.flow.Flow
import org.plantaludum.mobileapp.core.auth.service.AccountGate
import org.plantaludum.mobileapp.core.auth.service.ProfileSource
import org.plantaludum.mobileapp.core.data.AccountSectionCache
import org.plantaludum.mobileapp.core.database.profile.AccountProfileSection
import org.plantaludum.mobileapp.core.database.profile.AccountProfileSectionDao
import org.plantaludum.mobileapp.core.domain.Calendar
import org.plantaludum.mobileapp.core.domain.DataError
import org.plantaludum.mobileapp.core.domain.EmptyResult
import org.plantaludum.mobileapp.core.domain.Result
import org.plantaludum.mobileapp.core.domain.map
import org.plantaludum.mobileapp.features.explore.data.network.QuizPageDto
import org.plantaludum.mobileapp.features.explore.data.network.QuizSearchRemoteDataSource
import org.plantaludum.mobileapp.features.`my-quizzes`.domain.MY_QUIZZES_PAGE_SIZE
import org.plantaludum.mobileapp.features.`my-quizzes`.domain.MY_QUIZZES_PREVIEW_LIMIT
import org.plantaludum.mobileapp.features.`my-quizzes`.domain.MyQuizPage
import org.plantaludum.mobileapp.features.`my-quizzes`.domain.MyQuizzesFilter
import org.plantaludum.mobileapp.features.`my-quizzes`.domain.MyQuizzesPreview
import org.plantaludum.mobileapp.features.`my-quizzes`.domain.MyQuizzesRepository

/**
 * Reads the quizzes of the signed-in user from the search of the API, with their subject as
 * author: the search then returns their quizzes of every visibility, the latest created first.
 */
class DefaultMyQuizzesRepository(
    private val remote: QuizSearchRemoteDataSource,
    private val accountGate: AccountGate,
    dao: AccountProfileSectionDao,
    profileSource: ProfileSource,
    calendar: Calendar,
) : MyQuizzesRepository {

    private val preview = AccountSectionCache(
        section = AccountProfileSection.MY_QUIZZES,
        dao = dao,
        profileSource = profileSource,
        accountGate = accountGate,
        calendar = calendar,
        encode = ::encodePreview,
        decode = ::decodePreview,
    )

    override suspend fun page(filter: MyQuizzesFilter, page: Int): Result<MyQuizPage, DataError.Remote> {
        val subject = accountGate.currentSubject() ?: return Result.Success(MyQuizPage(emptyList(), page, totalPages = 0, total = 0))
        val answer = remote.quizzesOfAuthor(subject, filter.visibility?.toSearchParameter(), page, MY_QUIZZES_PAGE_SIZE)
        // The page was read with the token of [subject]: it must not be listed for an account that signed in meanwhile.
        if (accountGate.currentSubject() != subject) return Result.Success(MyQuizPage(emptyList(), page, totalPages = 0, total = 0))
        return answer.map { it.toMyQuizPage() }
    }

    override fun observePreview(): Flow<MyQuizzesPreview?> = preview.observe()

    override suspend fun refreshPreview(): EmptyResult<DataError> = preview.refresh { subject ->
        remote.quizzesOfAuthor(subject, visibility = null, page = 0, size = MY_QUIZZES_PREVIEW_LIMIT)
            .map { MyQuizzesPreview(total = it.totalElements.toInt(), quizzes = it.items.map { quiz -> quiz.toMyQuiz() }) }
    }

    private fun QuizPageDto.toMyQuizPage() = MyQuizPage(
        quizzes = items.map { it.toMyQuiz() },
        page = page,
        totalPages = totalPages,
        total = totalElements.toInt(),
    )
}
