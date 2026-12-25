package org.plantaludum.mobileapp.features.profile

import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus
import org.plantaludum.api.sdk.model.UserProfileDtoOut
import org.plantaludum.api.sdk.model.UserQuizStatisticsDtoOut
import org.plantaludum.mobileapp.core.domain.DataError
import org.plantaludum.mobileapp.core.domain.Result
import org.plantaludum.mobileapp.features.profile.data.UserProfileRemoteDataSource
import org.plantaludum.mobileapp.features.profile.domain.AccountWeekDay
import org.plantaludum.mobileapp.features.profile.domain.PublicQuiz
import org.plantaludum.mobileapp.features.profile.domain.PublicQuizPage
import org.plantaludum.mobileapp.features.profile.domain.PublicQuizPhoto
import org.plantaludum.mobileapp.features.profile.domain.PublicUserProfile
import org.plantaludum.mobileapp.features.profile.domain.UserPlayFigures
import org.plantaludum.mobileapp.features.profile.domain.UserProfileError
import org.plantaludum.mobileapp.features.profile.domain.UserProfileFigures
import org.plantaludum.mobileapp.features.profile.domain.UserProfileRepository
import kotlin.time.Instant

internal const val AUTHOR = "author-0001"

internal fun userProfileDto(
    id: String = AUTHOR,
    username: String = "flora_montana",
    memberSince: String? = "2024-03-14T09:30:00Z",
    avatarUrl: String? = null,
) = UserProfileDtoOut(id = id, username = username, memberSince = memberSince, avatarUrl = avatarUrl)

/** Scripted server: each endpoint has its own answer, and [beforeAnswer] runs inside each request. */
internal class FakeUserProfileRemote : UserProfileRemoteDataSource {
    var profile: Result<UserProfileDtoOut, UserProfileError> = Result.Success(userProfileDto())
    var statistics: Result<UserQuizStatisticsDtoOut, UserProfileError> = Result.Success(statisticsDto(completed = 318))
    val profileCalls = mutableListOf<String>()
    val statisticsCalls = mutableListOf<Pair<String, String>>()
    var beforeAnswer: suspend () -> Unit = {}

    override suspend fun profile(userId: String): Result<UserProfileDtoOut, UserProfileError> {
        profileCalls += userId
        beforeAnswer()
        return profile
    }

    override suspend fun statistics(userId: String, timeZone: String): Result<UserQuizStatisticsDtoOut, UserProfileError> {
        statisticsCalls += userId to timeZone
        beforeAnswer()
        return statistics
    }
}

internal fun userProfileFigures(
    username: String = "flora_montana",
    memberSince: Instant? = Instant.parse("2024-03-14T09:30:00Z"),
    completed: Int = 318,
    monday: LocalDate = MONDAY,
    counts: List<Int> = listOf(1, 2, 1, 0, 3, 1, 0),
    avatarUrl: String? = null,
) = UserProfileFigures(
    profile = PublicUserProfile(username, memberSince, avatarUrl),
    play = UserPlayFigures(completed, counts.mapIndexed { day, count -> AccountWeekDay(monday.plus(DatePeriod(days = day)), count) }),
)

internal fun publicQuiz(id: String, photo: Boolean = true) = PublicQuiz(
    id = id,
    name = "Quiz $id",
    plantCount = 12,
    photo = if (photo) PublicQuizPhoto("https://example.org/$id.jpg", "Alex — CC_BY", "CC_BY") else null,
)

internal fun publicQuizPage(quizzes: List<PublicQuiz>, page: Int = 0, totalPages: Int = 1, total: Int = quizzes.size) =
    PublicQuizPage(quizzes, page, totalPages, total)

/**
 * The server as the screens see it. [quizPages] is keyed by page, and a missing page is a
 * missing connection. [beforeFigures], [beforeFirstQuizzes] and [beforePage] run inside each
 * request, so that a test can hold an answer back.
 */
internal class FakeUserProfileRepository : UserProfileRepository {
    var figures: Result<UserProfileFigures, UserProfileError> = Result.Success(userProfileFigures())
    var firstQuizzes: Result<PublicQuizPage, DataError.Remote> = Result.Success(publicQuizPage(emptyList()))
    val quizPages = mutableMapOf<Int, Result<PublicQuizPage, DataError.Remote>>()
    val figuresCalls = mutableListOf<String>()
    val firstQuizzesCalls = mutableListOf<String>()
    val pageCalls = mutableListOf<Pair<String, Int>>()
    var beforeFigures: suspend () -> Unit = {}
    var beforeFirstQuizzes: suspend () -> Unit = {}
    var beforePage: suspend (page: Int) -> Unit = {}

    override suspend fun figures(userId: String): Result<UserProfileFigures, UserProfileError> {
        figuresCalls += userId
        beforeFigures()
        return figures
    }

    override suspend fun firstQuizzes(userId: String): Result<PublicQuizPage, DataError.Remote> {
        firstQuizzesCalls += userId
        beforeFirstQuizzes()
        return firstQuizzes
    }

    override suspend fun quizzesPage(userId: String, page: Int): Result<PublicQuizPage, DataError.Remote> {
        pageCalls += userId to page
        beforePage(page)
        return quizPages[page] ?: Result.Error(DataError.Remote.NO_INTERNET)
    }
}
