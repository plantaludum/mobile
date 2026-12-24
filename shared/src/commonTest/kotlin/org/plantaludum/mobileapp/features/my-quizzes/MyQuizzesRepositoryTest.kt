package org.plantaludum.mobileapp.features.`my-quizzes`

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.plantaludum.api.sdk.model.MediaDtoOut
import org.plantaludum.api.sdk.model.QuizDtoOut
import org.plantaludum.api.sdk.model.QuizSpeciesDtoOut
import org.plantaludum.mobileapp.core.auth.service.AccountGate
import org.plantaludum.mobileapp.core.data.FakeAccountProfileSectionDao
import org.plantaludum.mobileapp.core.database.profile.AccountProfileSection
import org.plantaludum.mobileapp.core.database.profile.AccountProfileSectionEntity
import org.plantaludum.mobileapp.core.domain.DataError
import org.plantaludum.mobileapp.core.domain.FixedCalendar
import org.plantaludum.mobileapp.core.domain.Result
import org.plantaludum.mobileapp.features.explore.data.network.QuizPageDto
import org.plantaludum.mobileapp.features.explore.data.network.QuizSearchRemoteDataSource
import org.plantaludum.mobileapp.features.explore.domain.QuizFilters
import org.plantaludum.mobileapp.features.favorites.FakeProfileSource
import org.plantaludum.mobileapp.features.`my-quizzes`.data.DefaultMyQuizzesRepository
import org.plantaludum.mobileapp.features.`my-quizzes`.data.serverDateTime
import org.plantaludum.mobileapp.features.`my-quizzes`.domain.MyQuizPage
import org.plantaludum.mobileapp.features.`my-quizzes`.domain.MyQuizPhoto
import org.plantaludum.mobileapp.features.`my-quizzes`.domain.MyQuizzesFilter
import org.plantaludum.mobileapp.features.`my-quizzes`.domain.QuizVisibility
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.time.Instant

private const val USER = "user-a"
private const val OTHER = "user-b"

private fun species(taxonId: String, photo: Boolean) = QuizSpeciesDtoOut(
    taxonId = taxonId,
    observationIds = emptyList(),
    preview = if (photo) MediaDtoOut("https://example.org/$taxonId.jpg", "StillImage", "Alex — CC_BY", "CC_BY", allowsReuse = true) else null,
    taxon = null,
)

private fun quizDto(
    id: String,
    visibility: QuizDtoOut.Visibility = QuizDtoOut.Visibility.GLOBAL,
    species: List<QuizSpeciesDtoOut> = listOf(species("t1", photo = false), species("t2", photo = true), species("t3", photo = true)),
    updatedAt: String = "2026-12-22T18:30:00",
) = QuizDtoOut(
    id = id,
    name = "Quiz $id",
    type = QuizDtoOut.Type.USER_REGISTERED,
    visibility = visibility,
    species = species,
    createdAt = "2026-01-01T10:00:00",
    updatedAt = updatedAt,
)

private fun page(vararg quizzes: QuizDtoOut, page: Int = 0, total: Long = quizzes.size.toLong(), totalPages: Int = 1) =
    QuizPageDto(items = quizzes.toList(), page = page, size = 20, totalElements = total, totalPages = totalPages)

private class FakeAuthorRemote : QuizSearchRemoteDataSource {
    data class Call(val authorId: String, val visibility: String?, val page: Int, val size: Int)

    val calls = mutableListOf<Call>()
    var answer: Result<QuizPageDto, DataError.Remote> = Result.Success(page())
    var beforeAnswer: () -> Unit = {}

    override suspend fun searchQuizzes(name: String?, filters: QuizFilters, authorId: String?, page: Int, size: Int): Result<QuizPageDto, DataError.Remote> =
        error("the quizzes of the user are never read through the search by name")

    override suspend fun quizzesOfAuthor(authorId: String, visibility: String?, page: Int, size: Int, communityOnly: Boolean): Result<QuizPageDto, DataError.Remote> {
        calls += Call(authorId, visibility, page, size)
        beforeAnswer()
        return answer
    }
}

class MyQuizzesRepositoryTest {

    private val dao = FakeAccountProfileSectionDao()
    private val remote = FakeAuthorRemote()
    private val profile = FakeProfileSource(USER)
    private val calendar = FixedCalendar(Instant.fromEpochMilliseconds(5_000))
    private val repository = DefaultMyQuizzesRepository(remote, AccountGate(profile) {}, dao, profile, calendar)

    private fun <T> Result<T, *>.data(): T = assertIs<Result.Success<T>>(this).data

    @Test
    fun eachFilterSendsTheSubjectAsAuthorAndItsVisibility() = runTest {
        MyQuizzesFilter.entries.forEach { repository.page(it, page = 2) }

        assertEquals(
            listOf(
                FakeAuthorRemote.Call(USER, null, 2, 20),
                FakeAuthorRemote.Call(USER, "GLOBAL", 2, 20),
                FakeAuthorRemote.Call(USER, "PRIVATE", 2, 20),
                FakeAuthorRemote.Call(USER, "UNLISTED", 2, 20),
            ),
            remote.calls,
        )
    }

    @Test
    fun aGuestGetsAnEmptyPageAndNoRequestIsSent() = runTest {
        profile.signIn(null)

        assertEquals(MyQuizPage(emptyList(), page = 0, totalPages = 0, total = 0), repository.page(MyQuizzesFilter.ALL, 0).data())
        assertIs<Result.Success<Unit>>(repository.refreshPreview())
        assertNull(repository.observePreview().first())
        assertEquals(emptyList(), remote.calls)
        assertEquals(emptyMap(), dao.rows.value)
    }

    @Test
    fun aQuizCarriesItsPlantsItsFirstPhotoWithTheCreditItsVisibilityAndItsEditInstant() = runTest {
        remote.answer = Result.Success(page(quizDto("q1", QuizDtoOut.Visibility.UNLISTED), page = 1, total = 25, totalPages = 2))

        val answer = repository.page(MyQuizzesFilter.ALL, 1).data()
        val quiz = answer.quizzes.single()

        assertEquals("q1", quiz.id)
        assertEquals("Quiz q1", quiz.name)
        assertEquals(3, quiz.plantCount)
        assertEquals(MyQuizPhoto("https://example.org/t2.jpg", "Alex — CC_BY", "CC_BY"), quiz.photo)
        assertEquals(QuizVisibility.UNLISTED, quiz.visibility)
        // The date of the server has no zone: it is read as UTC.
        assertEquals(Instant.parse("2026-12-22T18:30:00Z"), quiz.updatedAt)
        assertEquals(1, answer.page)
        assertEquals(2, answer.totalPages)
        assertEquals(25, answer.total)
    }

    @Test
    fun aQuizWhosePlantsHaveNoPhotoHasNone() = runTest {
        remote.answer = Result.Success(page(quizDto("q1", species = listOf(species("t1", photo = false)))))

        assertNull(repository.page(MyQuizzesFilter.ALL, 0).data().quizzes.single().photo)
    }

    @Test
    fun eachVisibilityOfTheServerIsReadAndAnUnknownOneIsPrivate() = runTest {
        val expected = mapOf(
            QuizDtoOut.Visibility.GLOBAL to QuizVisibility.PUBLIC,
            QuizDtoOut.Visibility.PRIVATE to QuizVisibility.PRIVATE,
            QuizDtoOut.Visibility.UNLISTED to QuizVisibility.UNLISTED,
            QuizDtoOut.Visibility.FRIEND to QuizVisibility.FRIENDS,
            QuizDtoOut.Visibility.UNKNOWN_DEFAULT_OPEN_API to QuizVisibility.PRIVATE,
        )
        assertEquals(QuizDtoOut.Visibility.entries.toSet(), expected.keys)
        remote.answer = Result.Success(page(*expected.keys.mapIndexed { index, visibility -> quizDto("q$index", visibility) }.toTypedArray()))

        assertEquals(expected.values.toList(), repository.page(MyQuizzesFilter.ALL, 0).data().quizzes.map { it.visibility })
    }

    @Test
    fun aDateOfTheServerIsReadAsUtcWithOrWithoutFractionAndAnOffsetIsKept() {
        assertEquals(Instant.parse("2026-12-22T18:30:00Z"), serverDateTime("2026-12-22T18:30:00"))
        assertEquals(Instant.parse("2026-12-22T18:30:00.123456Z"), serverDateTime("2026-12-22T18:30:00.123456"))
        assertEquals(Instant.parse("2026-12-22T16:30:00Z"), serverDateTime("2026-12-22T18:30:00+02:00"))
        assertNull(serverDateTime("yesterday"))
        assertNull(serverDateTime(""))
    }

    @Test
    fun aMissingConnectionAndAnAnswerOfTheServerAreToldApart() = runTest {
        remote.answer = Result.Error(DataError.Remote.NO_INTERNET)
        assertEquals(Result.Error(DataError.Remote.NO_INTERNET), repository.page(MyQuizzesFilter.ALL, 0))

        remote.answer = Result.Error(DataError.Remote.SERVER)
        assertEquals(Result.Error(DataError.Remote.SERVER), repository.page(MyQuizzesFilter.PRIVATE, 0))
    }

    @Test
    fun aPageAnsweredForAnAccountThatSignedOutMeanwhileListsNothing() = runTest {
        remote.answer = Result.Success(page(quizDto("q1")))
        remote.beforeAnswer = { profile.signIn(OTHER) }

        assertEquals(emptyList(), repository.page(MyQuizzesFilter.ALL, 0).data().quizzes)
    }

    // ---- The section kept for the profile ----

    @Test
    fun theRefreshAsksForTheTenLatestQuizzesOfEveryVisibilityAndKeepsThemWithTheTotal() = runTest {
        remote.answer = Result.Success(
            page(quizDto("q1", QuizDtoOut.Visibility.PRIVATE), quizDto("q2", species = emptyList(), updatedAt = "unreadable"), total = 14),
        )

        assertIs<Result.Success<Unit>>(repository.refreshPreview())

        assertEquals(listOf(FakeAuthorRemote.Call(USER, null, 0, 10)), remote.calls)
        val kept = repository.observePreview().first()!!
        assertEquals(14, kept.total)
        // What is read back is what a page gives for the same quizzes.
        assertEquals(repository.page(MyQuizzesFilter.ALL, 0).data().quizzes, kept.quizzes)
        assertEquals(5_000, dao.row(USER, AccountProfileSection.MY_QUIZZES)?.fetchedAt)
        assertEquals(setOf(USER to AccountProfileSection.MY_QUIZZES.name), dao.rows.value.keys)
    }

    @Test
    fun aUserWithoutAnyQuizKeepsAnEmptySection() = runTest {
        repository.refreshPreview()

        val kept = repository.observePreview().first()!!
        assertEquals(0, kept.total)
        assertEquals(emptyList(), kept.quizzes)
    }

    @Test
    fun theSectionKeptForOneAccountIsNeverObservedByAnother() = runTest {
        remote.answer = Result.Success(page(quizDto("q1")))
        repository.refreshPreview()

        profile.signIn(OTHER)
        assertNull(repository.observePreview().first())

        profile.signIn(USER)
        assertEquals(listOf("q1"), repository.observePreview().first()?.quizzes?.map { it.id })
    }

    @Test
    fun aFailedRefreshIsReturnedAndLeavesTheSectionKept() = runTest {
        remote.answer = Result.Success(page(quizDto("q1")))
        repository.refreshPreview()
        val kept = repository.observePreview().first()
        remote.answer = Result.Error(DataError.Remote.NO_INTERNET)

        assertEquals(Result.Error(DataError.Remote.NO_INTERNET), repository.refreshPreview())

        assertEquals(kept, repository.observePreview().first())
    }

    @Test
    fun anAnswerThatArrivesAfterAChangeOfAccountIsNotKept() = runTest {
        remote.answer = Result.Success(page(quizDto("q1")))
        remote.beforeAnswer = { profile.signIn(OTHER) }

        assertIs<Result.Success<Unit>>(repository.refreshPreview())

        assertEquals(emptyMap(), dao.rows.value)
    }

    @Test
    fun aRowThatCannotBeReadIsTreatedAsAbsentThenReplacedByTheNextRefresh() = runTest {
        val section = AccountProfileSection.MY_QUIZZES.name
        listOf("", "[]", """{"quizzes":[]}""", "not json").forEach { content ->
            dao.upsert(AccountProfileSectionEntity(USER, section, content, fetchedAt = 1))
            assertNull(repository.observePreview().first(), content)
        }

        remote.answer = Result.Success(page(quizDto("q1")))
        repository.refreshPreview()

        assertEquals(listOf("q1"), repository.observePreview().first()?.quizzes?.map { it.id })
    }

    @Test
    fun aVisibilityKeptThatThisVersionDoesNotKnowIsPrivate() = runTest {
        dao.upsert(
            AccountProfileSectionEntity(
                USER,
                AccountProfileSection.MY_QUIZZES.name,
                """{"total":1,"quizzes":[{"id":"q1","name":"Quiz","plants":3,"visibility":"TEAM","later":true}]}""",
                fetchedAt = 1,
            ),
        )

        val quiz = repository.observePreview().first()!!.quizzes.single()

        assertEquals(QuizVisibility.PRIVATE, quiz.visibility)
        assertNull(quiz.photo)
        assertNull(quiz.updatedAt)
    }
}
