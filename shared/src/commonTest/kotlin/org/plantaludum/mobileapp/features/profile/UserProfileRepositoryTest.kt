package org.plantaludum.mobileapp.features.profile

import kotlinx.coroutines.test.runTest
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.plus
import org.plantaludum.api.sdk.model.MediaDtoOut
import org.plantaludum.api.sdk.model.QuizDtoOut
import org.plantaludum.api.sdk.model.QuizSpeciesDtoOut
import org.plantaludum.mobileapp.core.domain.DataError
import org.plantaludum.mobileapp.core.domain.FixedCalendar
import org.plantaludum.mobileapp.core.domain.Result
import org.plantaludum.mobileapp.features.explore.data.network.QuizPageDto
import org.plantaludum.mobileapp.features.explore.data.network.QuizSearchRemoteDataSource
import org.plantaludum.mobileapp.features.explore.domain.QuizFilters
import org.plantaludum.mobileapp.features.profile.data.DefaultUserProfileRepository
import org.plantaludum.mobileapp.features.profile.domain.AccountWeekDay
import org.plantaludum.mobileapp.features.profile.domain.PublicQuiz
import org.plantaludum.mobileapp.features.profile.domain.PublicQuizPhoto
import org.plantaludum.mobileapp.features.profile.domain.UserProfileError
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Instant

private fun species(taxonId: String, photo: Boolean) = QuizSpeciesDtoOut(
    taxonId = taxonId,
    observationIds = emptyList(),
    preview = if (photo) MediaDtoOut("https://example.org/$taxonId.jpg", "StillImage", "Alex — CC_BY", "CC_BY", allowsReuse = true) else null,
    taxon = null,
)

private fun quizDto(id: String, species: List<QuizSpeciesDtoOut> = listOf(species("t1", photo = false), species("t2", photo = true))) =
    QuizDtoOut(
        id = id,
        name = "Quiz $id",
        type = QuizDtoOut.Type.USER_REGISTERED,
        visibility = QuizDtoOut.Visibility.GLOBAL,
        species = species,
        createdAt = "2026-01-01T10:00:00",
        updatedAt = "2026-01-01T10:00:00",
    )

private class FakePublicQuizzesRemote : QuizSearchRemoteDataSource {
    data class Call(val authorId: String, val visibility: String?, val page: Int, val size: Int, val communityOnly: Boolean)

    val calls = mutableListOf<Call>()
    var answer: Result<QuizPageDto, DataError.Remote> =
        Result.Success(QuizPageDto(items = emptyList(), page = 0, size = 20, totalElements = 0, totalPages = 0))

    override suspend fun searchQuizzes(name: String?, filters: QuizFilters, authorId: String?, page: Int, size: Int): Result<QuizPageDto, DataError.Remote> =
        error("the public quizzes of a user are never read through the search by name")

    override suspend fun quizzesOfAuthor(authorId: String, visibility: String?, page: Int, size: Int, communityOnly: Boolean): Result<QuizPageDto, DataError.Remote> {
        calls += Call(authorId, visibility, page, size, communityOnly)
        return answer
    }
}

class UserProfileRepositoryTest {

    private val remote = FakeUserProfileRemote()
    private val quizzes = FakePublicQuizzesRemote()
    private val calendar = FixedCalendar(localTime(WED), paris)
    private val repository = DefaultUserProfileRepository(remote, quizzes, calendar)

    @Test
    fun theFiguresAreWhatBothRequestsAnswered() = runTest {
        remote.statistics = Result.Success(statisticsDto(completed = 318, counts = listOf(1, 2, 1, 0, 3, 1, 0)))

        val figures = (repository.figures(AUTHOR) as Result.Success).data

        assertEquals("flora_montana", figures.profile.username)
        assertEquals(Instant.parse("2024-03-14T09:30:00Z"), figures.profile.memberSince)
        assertEquals(318, figures.play.completedGameCount)
        assertEquals(List(7) { AccountWeekDay(MONDAY.plus(DatePeriod(days = it)), listOf(1, 2, 1, 0, 3, 1, 0)[it]) }, figures.play.week)
    }

    @Test
    fun bothRequestsNameTheUserAndTheZoneOfTheDeviceIsSentByItsId() = runTest {
        repository.figures(AUTHOR)

        assertEquals(listOf(AUTHOR), remote.profileCalls)
        assertEquals(listOf(AUTHOR to "Europe/Paris"), remote.statisticsCalls)
    }

    @Test
    fun aProfileThatDoesNotExistIsNotFoundEvenWhenTheStatisticsOnlyFailed() = runTest {
        remote.profile = Result.Error(UserProfileError.NOT_FOUND)
        remote.statistics = Result.Error(UserProfileError.NO_INTERNET)

        assertEquals(Result.Error(UserProfileError.NOT_FOUND), repository.figures(AUTHOR))
    }

    @Test
    fun statisticsThatSayTheProfileDoesNotExistAreNotFoundEvenWhenTheProfileWasReceived() = runTest {
        remote.statistics = Result.Error(UserProfileError.NOT_FOUND)

        assertEquals(Result.Error(UserProfileError.NOT_FOUND), repository.figures(AUTHOR))
    }

    @Test
    fun aMissingConnectionOfEitherRequestIsNoInternet() = runTest {
        remote.profile = Result.Error(UserProfileError.NO_INTERNET)
        assertEquals(Result.Error(UserProfileError.NO_INTERNET), repository.figures(AUTHOR))

        remote.profile = Result.Error(UserProfileError.OTHER)
        remote.statistics = Result.Error(UserProfileError.NO_INTERNET)
        assertEquals(Result.Error(UserProfileError.NO_INTERNET), repository.figures(AUTHOR))
    }

    @Test
    fun aFailureOfOneRequestFailsTheFigures() = runTest {
        remote.statistics = Result.Error(UserProfileError.OTHER)

        assertEquals(Result.Error(UserProfileError.OTHER), repository.figures(AUTHOR))
    }

    @Test
    fun aMemberSinceDateThatCannotBeReadIsLeftOutAndTheFiguresAreKept() = runTest {
        remote.profile = Result.Success(userProfileDto(memberSince = "last spring"))

        val figures = (repository.figures(AUTHOR) as Result.Success).data

        assertNull(figures.profile.memberSince)
        assertEquals(318, figures.play.completedGameCount)
    }

    @Test
    fun theAvatarAddressIsMadeAbsoluteAndAMissingOrBlankOneIsNone() = runTest {
        remote.profile = Result.Success(userProfileDto(avatarUrl = "/api/v1/user-profiles/$AUTHOR/avatar?v=2"))
        val address = (repository.figures(AUTHOR) as Result.Success).data.profile.avatarUrl
        assertEquals(true, address?.endsWith("/api/v1/user-profiles/$AUTHOR/avatar?v=2"))
        assertEquals(true, address?.contains("://"))

        remote.profile = Result.Success(userProfileDto(avatarUrl = null))
        assertNull((repository.figures(AUTHOR) as Result.Success).data.profile.avatarUrl)

        remote.profile = Result.Success(userProfileDto(avatarUrl = ""))
        assertNull((repository.figures(AUTHOR) as Result.Success).data.profile.avatarUrl)
    }

    @Test
    fun aDayOfTheWeekThatCannotBeReadFailsTheFigures() = runTest {
        val week = statisticsDto().week
        remote.statistics = Result.Success(statisticsDto().copy(week = week.take(6) + week.last().copy(date = "sunday")))

        assertEquals(Result.Error(UserProfileError.OTHER), repository.figures(AUTHOR))
    }

    @Test
    fun theServerIsAskedAgainAtEachRead() = runTest {
        repository.figures(AUTHOR)
        remote.profile = Result.Error(UserProfileError.NO_INTERNET)
        remote.statistics = Result.Error(UserProfileError.NO_INTERNET)

        // Nothing of the first answer is kept: without a connection the second read has no content.
        assertEquals(Result.Error(UserProfileError.NO_INTERNET), repository.figures(AUTHOR))
        assertEquals(2, remote.profileCalls.size)
        assertEquals(2, remote.statisticsCalls.size)
    }

    @Test
    fun theFirstQuizzesAreTheTenLatestPublicCommunityQuizzesOfTheAuthor() = runTest {
        repository.firstQuizzes(AUTHOR)

        assertEquals(listOf(FakePublicQuizzesRemote.Call(AUTHOR, "GLOBAL", page = 0, size = 10, communityOnly = true)), quizzes.calls)
    }

    @Test
    fun aPageIsTwentyPublicCommunityQuizzesOfTheAuthor() = runTest {
        repository.quizzesPage(AUTHOR, page = 2)

        assertEquals(listOf(FakePublicQuizzesRemote.Call(AUTHOR, "GLOBAL", page = 2, size = 20, communityOnly = true)), quizzes.calls)
    }

    @Test
    fun aQuizCarriesItsNameItsPlantCountAndThePhotoOfItsFirstPlantThatHasOne() = runTest {
        quizzes.answer = Result.Success(
            QuizPageDto(
                items = listOf(quizDto("a"), quizDto("b", species = listOf(species("t9", photo = false)))),
                page = 0, size = 10, totalElements = 12, totalPages = 2,
            ),
        )

        val page = (repository.firstQuizzes(AUTHOR) as Result.Success).data

        assertEquals(12, page.total)
        assertEquals(2, page.totalPages)
        assertEquals(
            listOf(
                PublicQuiz("a", "Quiz a", plantCount = 2, photo = PublicQuizPhoto("https://example.org/t2.jpg", "Alex — CC_BY", "CC_BY")),
                PublicQuiz("b", "Quiz b", plantCount = 1, photo = null),
            ),
            page.quizzes,
        )
    }

    @Test
    fun aFailureOfTheQuizzesIsReturnedAsItIs() = runTest {
        quizzes.answer = Result.Error(DataError.Remote.NO_INTERNET)

        assertEquals(Result.Error(DataError.Remote.NO_INTERNET), repository.firstQuizzes(AUTHOR))
        assertEquals(Result.Error(DataError.Remote.NO_INTERNET), repository.quizzesPage(AUTHOR, 0))
    }
}
