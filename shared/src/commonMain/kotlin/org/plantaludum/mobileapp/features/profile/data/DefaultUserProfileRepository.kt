package org.plantaludum.mobileapp.features.profile.data

import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import org.plantaludum.api.sdk.model.QuizDtoOut
import org.plantaludum.mobileapp.core.domain.Calendar
import org.plantaludum.mobileapp.core.domain.DataError
import org.plantaludum.mobileapp.core.domain.Result
import org.plantaludum.mobileapp.core.domain.map
import org.plantaludum.mobileapp.features.explore.data.network.QuizSearchRemoteDataSource
import org.plantaludum.mobileapp.features.profile.domain.PUBLIC_QUIZZES_PAGE_SIZE
import org.plantaludum.mobileapp.features.profile.domain.PUBLIC_QUIZZES_PREVIEW_LIMIT
import org.plantaludum.mobileapp.features.profile.domain.PublicQuizPage
import org.plantaludum.mobileapp.features.profile.domain.UserProfileError
import org.plantaludum.mobileapp.features.profile.domain.UserProfileFigures
import org.plantaludum.mobileapp.features.profile.domain.UserProfileRepository

/**
 * Network only: the repository has no access to the database, so nothing of another account is
 * kept on the device. It asks no account gate either, because no answer depends on the session.
 */
class DefaultUserProfileRepository(
    private val remote: UserProfileRemoteDataSource,
    private val quizzes: QuizSearchRemoteDataSource,
    private val calendar: Calendar,
) : UserProfileRepository {

    override suspend fun figures(userId: String): Result<UserProfileFigures, UserProfileError> {
        val (profile, statistics) = coroutineScope {
            val profile = async { remote.profile(userId) }
            val statistics = async { remote.statistics(userId, calendar.timeZone.id) }
            profile.await() to statistics.await()
        }
        val errors = listOfNotNull((profile as? Result.Error)?.error, (statistics as? Result.Error)?.error)
        if (errors.isNotEmpty()) {
            // A missing account is final, so it is said even when the other request only failed.
            // Then a missing connection is the more useful thing to say when the two disagree.
            return Result.Error(
                errors.firstOrNull { it == UserProfileError.NOT_FOUND }
                    ?: errors.firstOrNull { it == UserProfileError.NO_INTERNET }
                    ?: errors.first(),
            )
        }
        profile as Result.Success
        statistics as Result.Success
        val play = statistics.data.toUserPlayFiguresOrNull() ?: return Result.Error(UserProfileError.OTHER)
        return Result.Success(UserProfileFigures(profile.data.toPublicUserProfile(), play))
    }

    override suspend fun firstQuizzes(userId: String): Result<PublicQuizPage, DataError.Remote> =
        publicQuizzes(userId, page = 0, size = PUBLIC_QUIZZES_PREVIEW_LIMIT)

    override suspend fun quizzesPage(userId: String, page: Int): Result<PublicQuizPage, DataError.Remote> =
        publicQuizzes(userId, page, size = PUBLIC_QUIZZES_PAGE_SIZE)

    /**
     * The public visibility is always sent. Without it the server would also list, to a friend
     * of the account and to its owner, the quizzes that only they may read.
     */
    private suspend fun publicQuizzes(userId: String, page: Int, size: Int): Result<PublicQuizPage, DataError.Remote> =
        quizzes.quizzesOfAuthor(
            authorId = userId,
            visibility = QuizDtoOut.Visibility.GLOBAL.value,
            page = page,
            size = size,
            communityOnly = true,
        ).map { it.toPublicQuizPage() }
}
