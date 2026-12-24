package org.plantaludum.mobileapp.features.`quiz-play`

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.plantaludum.api.sdk.model.GameSettingsDto
import org.plantaludum.api.sdk.model.MediaDtoOut
import org.plantaludum.api.sdk.model.UserQuizGameHistoryItemDtoOut
import org.plantaludum.mobileapp.core.auth.service.AccountGate
import org.plantaludum.mobileapp.core.data.FakeAccountProfileSectionDao
import org.plantaludum.mobileapp.core.database.profile.AccountProfileSection
import org.plantaludum.mobileapp.core.database.profile.AccountProfileSectionEntity
import org.plantaludum.mobileapp.core.domain.DataError
import org.plantaludum.mobileapp.core.domain.FixedCalendar
import org.plantaludum.mobileapp.core.domain.Result
import org.plantaludum.mobileapp.features.favorites.FakeProfileSource
import org.plantaludum.mobileapp.features.`quiz-play`.data.network.GameHistoryStatus
import org.plantaludum.mobileapp.features.`quiz-play`.data.repository.DefaultGameHistoryRepository
import org.plantaludum.mobileapp.features.`quiz-play`.domain.GameLevel
import org.plantaludum.mobileapp.features.`quiz-play`.domain.GameSettings
import org.plantaludum.mobileapp.features.`quiz-play`.domain.PastGamePage
import org.plantaludum.mobileapp.features.`quiz-play`.domain.PlantPhoto
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant

private const val USER = "user-a"
private const val OTHER = "user-b"

class GameHistoryRepositoryTest {

    private val dao = FakeAccountProfileSectionDao()
    private val remote = FakeGameRemote()
    private val profile = FakeProfileSource(USER)
    private val calendar = FixedCalendar(Instant.fromEpochMilliseconds(5_000))
    private val repository = DefaultGameHistoryRepository(remote, AccountGate(profile) {}, dao, profile, calendar)

    private fun <T> Result<T, *>.data(): T = assertIs<Result.Success<T>>(this).data

    @Test
    fun aPageAsksForTwentyCompletedGamesAndListsThemAsTheServerOrdersThem() = runTest {
        remote.pages = listOf(
            Result.Error(DataError.Remote.SERVER),
            Result.Success(
                historyPage(
                    historyItem("g1", "q1", finishedAt = "2026-07-06T20:00:00Z"),
                    historyItem("g2", "q1", finishedAt = "2026-07-05T08:30:00Z"),
                    page = 1,
                    totalPages = 4,
                ),
            ),
        )

        val page = repository.page(1).data()

        assertEquals(listOf(1 to 20), remote.historyCalls)
        assertEquals(listOf<GameHistoryStatus?>(GameHistoryStatus.COMPLETED), remote.historyStatuses)
        // The same quiz is listed once per game finished on it.
        assertEquals(listOf("g1", "g2"), page.games.map { it.gameId })
        assertEquals(1, page.page)
        assertEquals(4, page.totalPages)
    }

    @Test
    fun aGameCarriesItsQuizItsEndItsLevelItsPlantsItsRightAnswersAndItsPhotoWithTheCredit() = runTest {
        remote.pages = listOf(Result.Success(historyPage(historyItem("g1", "q1", finishedAt = "2026-07-06T20:00:00Z"))))

        val game = repository.page(0).data().games.single()

        assertEquals("g1", game.gameId)
        assertEquals("q1", game.quizId)
        assertEquals("Quiz q1", game.quizName)
        assertTrue(game.isQuizAvailable)
        assertEquals(Instant.parse("2026-07-06T20:00:00Z"), game.endedAt)
        assertEquals(GameSettings.Level(GameLevel.DISCOVERY), game.settings)
        assertEquals(5, game.plantCount)
        assertEquals(7, game.rightCount)
        assertEquals(10, game.questionCount)
        assertEquals(PlantPhoto(0, "https://example.org/q1.jpg", "Alex", "CC_BY"), game.photo)
    }

    @Test
    fun customSettingsAreNotALevel() = runTest {
        val custom = GameSettingsDto(GameSettingsDto.Level.CUSTOM, plantCount = 9, photosPerQuestion = 2, names = GameSettingsDto.Names.COMMON)
        remote.pages = listOf(Result.Success(historyPage(historyItem("g1", "q1", settings = custom))))

        val game = repository.page(0).data().games.single()

        assertIs<GameSettings.Custom>(game.settings)
        assertEquals(9, game.plantCount)
    }

    @Test
    fun aQuizThatCanNoLongerBeReadIsUnavailableAndShowsNoPhotoOfIt() = runTest {
        val unreadable = historyItem("g1", "q1", quizName = null)
            .copy(quizPhoto = MediaDtoOut("https://example.org/secret.jpg", "StillImage", "Alex", "CC_BY", allowsReuse = true))
        remote.pages = listOf(Result.Success(historyPage(unreadable)))

        val game = repository.page(0).data().games.single()

        assertNull(game.quizName)
        assertTrue(!game.isQuizAvailable)
        assertNull(game.photo)
        // The rest of the game is still listed.
        assertEquals(7, game.rightCount)
        assertEquals(GameSettings.Level(GameLevel.DISCOVERY), game.settings)
    }

    @Test
    fun aGameWithoutAPhotoIsListedWithoutOne() = runTest {
        remote.pages = listOf(Result.Success(historyPage(historyItem("g1", "q1", photo = null))))

        val game = repository.page(0).data().games.single()

        assertEquals("Quiz q1", game.quizName)
        assertNull(game.photo)
    }

    @Test
    fun aGameThatIsNotCompletedOrWhoseEndCannotBeReadIsLeftOut() = runTest {
        remote.pages = listOf(
            Result.Success(
                historyPage(
                    historyItem("abandoned", "q1", status = UserQuizGameHistoryItemDtoOut.Status.ABANDONED),
                    historyItem("undated", "q1", finishedAt = "yesterday"),
                    historyItem("kept", "q2"),
                ),
            ),
        )

        assertEquals(listOf("kept"), repository.page(0).data().games.map { it.gameId })
    }

    @Test
    fun aMissingConnectionAndAnAnswerOfTheServerAreToldApart() = runTest {
        remote.pages = listOf(Result.Error(DataError.Remote.NO_INTERNET), Result.Error(DataError.Remote.SERVER))

        assertEquals(Result.Error(DataError.Remote.NO_INTERNET), repository.page(0))
        assertEquals(Result.Error(DataError.Remote.SERVER), repository.page(1))
    }

    @Test
    fun aGuestGetsAnEmptyPageAndNothingIsAsked() = runTest {
        profile.signIn(null)

        assertEquals(PastGamePage(emptyList(), page = 0, totalPages = 0), repository.page(0).data())
        assertIs<Result.Success<Unit>>(repository.refreshPreview())
        assertNull(repository.observePreview().first())
        assertEquals(emptyList(), remote.historyCalls)
        assertEquals(emptyMap(), dao.rows.value)
    }

    @Test
    fun aPageAnsweredForAnAccountThatSignedOutMeanwhileListsNothing() = runTest {
        remote.pages = listOf(Result.Success(historyPage(historyItem("g1", "q1"))))
        remote.beforeHistory = { profile.signIn(OTHER) }

        assertEquals(emptyList(), repository.page(0).data().games)
    }

    // ---- The last games kept for the profile ----

    @Test
    fun theRefreshAsksForTheThreeLastCompletedGamesAndKeepsThem() = runTest {
        remote.pages = listOf(
            Result.Success(historyPage(historyItem("g1", "q1"), historyItem("g2", "q2", quizName = null), historyItem("g3", "q3", photo = null))),
        )

        assertIs<Result.Success<Unit>>(repository.refreshPreview())

        assertEquals(listOf(0 to 3), remote.historyCalls)
        assertEquals(listOf<GameHistoryStatus?>(GameHistoryStatus.COMPLETED), remote.historyStatuses)
        // What is read back is what a page gives for the same games.
        assertEquals(repository.page(0).data().games, repository.observePreview().first())
        assertEquals(5_000, dao.row(USER, AccountProfileSection.LAST_GAMES)?.fetchedAt)
        assertEquals(setOf(USER to AccountProfileSection.LAST_GAMES.name), dao.rows.value.keys)
    }

    @Test
    fun anAccountWithoutAnyFinishedGameKeepsAnEmptyList() = runTest {
        repository.refreshPreview()

        assertEquals(emptyList(), repository.observePreview().first())
    }

    @Test
    fun theGamesKeptForOneAccountAreNeverObservedByAnother() = runTest {
        remote.pages = listOf(Result.Success(historyPage(historyItem("g1", "q1"))))
        repository.refreshPreview()

        profile.signIn(OTHER)
        assertNull(repository.observePreview().first())

        profile.signIn(USER)
        assertEquals(listOf("g1"), repository.observePreview().first()?.map { it.gameId })
    }

    @Test
    fun aFailedRefreshIsReturnedAndLeavesTheGamesKept() = runTest {
        remote.pages = listOf(Result.Success(historyPage(historyItem("g1", "q1"))))
        repository.refreshPreview()
        val kept = repository.observePreview().first()
        remote.pages = listOf(Result.Error(DataError.Remote.NO_INTERNET))

        assertEquals(Result.Error(DataError.Remote.NO_INTERNET), repository.refreshPreview())

        assertEquals(kept, repository.observePreview().first())
    }

    @Test
    fun anAnswerThatArrivesAfterAChangeOfAccountIsNotKept() = runTest {
        remote.pages = listOf(Result.Success(historyPage(historyItem("g1", "q1"))))
        remote.beforeHistory = { profile.signIn(OTHER) }

        assertIs<Result.Success<Unit>>(repository.refreshPreview())

        assertEquals(emptyMap(), dao.rows.value)
    }

    @Test
    fun aRowThatCannotBeReadIsTreatedAsAbsentThenReplacedByTheNextRefresh() = runTest {
        val section = AccountProfileSection.LAST_GAMES.name
        listOf("", "{}", """[{"id":"g1"}]""", "not json").forEach { content ->
            dao.upsert(AccountProfileSectionEntity(USER, section, content, fetchedAt = 1))
            assertNull(repository.observePreview().first(), content)
        }

        remote.pages = listOf(Result.Success(historyPage(historyItem("g1", "q1"))))
        repository.refreshPreview()

        assertEquals(listOf("g1"), repository.observePreview().first()?.map { it.gameId })
    }

    @Test
    fun aWriteThatFailsIsAnErrorOfTheDevice() = runTest {
        dao.fails = true

        assertEquals(Result.Error(DataError.Local.UNKNOWN), repository.refreshPreview())
    }
}
