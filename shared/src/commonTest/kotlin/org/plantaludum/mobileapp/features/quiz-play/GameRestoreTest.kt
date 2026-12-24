package org.plantaludum.mobileapp.features.`quiz-play`

import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.plantaludum.api.sdk.model.GameSettingsDto
import org.plantaludum.api.sdk.model.UserQuizGameHistoryItemDtoOut
import org.plantaludum.mobileapp.core.auth.service.AccountGate
import org.plantaludum.mobileapp.core.database.game.QuizGameEntity
import org.plantaludum.mobileapp.core.database.game.QuizGameStatus
import org.plantaludum.mobileapp.core.database.game.QuizGameSummary
import org.plantaludum.mobileapp.core.database.game.QuizGameSyncStatus
import org.plantaludum.mobileapp.core.domain.DataError
import org.plantaludum.mobileapp.core.domain.Result
import org.plantaludum.mobileapp.features.favorites.FakeProfileSource
import org.plantaludum.mobileapp.features.`quiz-play`.data.DefaultGameSync
import org.plantaludum.mobileapp.features.`quiz-play`.data.local.toRecentQuizOrNull
import org.plantaludum.mobileapp.features.`quiz-play`.data.network.GameHistoryStatus
import org.plantaludum.mobileapp.features.`quiz-play`.data.local.toSavedGameOrNull
import org.plantaludum.mobileapp.features.`quiz-play`.domain.GameLevel
import org.plantaludum.mobileapp.features.`quiz-play`.domain.GameRules
import org.plantaludum.mobileapp.features.`quiz-play`.domain.GameSettings
import org.plantaludum.mobileapp.features.`quiz-play`.domain.NameDisplay
import org.plantaludum.mobileapp.features.`quiz-play`.domain.PlantPhoto
import org.plantaludum.mobileapp.features.`quiz-play`.domain.RecentQuiz
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

private const val USER = "user-1"
private const val OTHER = "user-2"

/** The games of the account brought to the device, on fakes. `QuizGameSyncStoreTest` lists them from a real database. */
class GameRestoreTest {

    private val dao = FakeQuizGameSyncDao()
    private val remote = FakeGameRemote()
    private val profile = FakeProfileSource(USER)

    private fun TestScope.gameSync() = DefaultGameSync(dao, remote, AccountGate(profile) {}, appScope = this)

    private fun QuizGameEntity.asRecentQuiz(): RecentQuiz =
        QuizGameSummary(id, quizId, quizName, settings, questionCount, rightCount, endedAt, photoJson).toRecentQuizOrNull()!!

    /** [count] games, [perQuiz] on each quiz in a row, numbered from [first]. */
    private fun games(count: Int, perQuiz: Int, first: Int = 0) = Array(count) { index ->
        val number = first + index
        historyItem("game-$number", quizId = "quiz-${number / perQuiz}")
    }

    @Test
    fun aNewDeviceGetsTheLastGameOfEachQuizOfTheAccount() = runTest {
        remote.pages = listOf(
            Result.Success(
                historyPage(
                    historyItem("latest-q1", "q1", finishedAt = "2026-07-06T20:00:00Z"),
                    historyItem("only-q2", "q2", finishedAt = "2026-07-05T08:30:00Z"),
                    historyItem("older-q1", "q1", finishedAt = "2026-07-01T10:00:00Z"),
                ),
            ),
        )

        gameSync().sync()

        assertEquals(listOf("latest-q1", "only-q2"), dao.rows.keys.toList())
        val row = dao.rows.getValue("latest-q1")
        assertEquals(USER, row.ownerSubject)
        assertEquals(QuizGameStatus.COMPLETED, row.status)
        assertEquals(QuizGameSyncStatus.SENT, row.syncStatus)
        assertEquals("", row.contentJson)
        val line = row.asRecentQuiz()
        assertEquals("Quiz q1", line.quizName)
        assertEquals(1_783_368_000_000, line.endedAt)
        assertEquals(GameSettings.Level(GameLevel.DISCOVERY), line.settings)
        assertEquals(PlantPhoto(0, "https://example.org/q1.jpg", "Alex", "CC_BY"), line.photo)
        assertEquals(listOf(0 to 100), remote.historyCalls)
    }

    @Test
    fun theRestoreAsksForTheCompletedGamesOnly() = runTest {
        remote.pages = listOf(
            Result.Success(historyPage(*games(100, perQuiz = 50), totalPages = 2)),
            Result.Success(historyPage(*games(10, perQuiz = 50, first = 100), page = 1, totalPages = 2)),
        )

        gameSync().sync()

        assertEquals(listOf(0 to 100, 1 to 100), remote.historyCalls)
        assertEquals(listOf<GameHistoryStatus?>(GameHistoryStatus.COMPLETED, GameHistoryStatus.COMPLETED), remote.historyStatuses)
    }

    @Test
    fun aRestoredGameIsNeitherSentNorOpened() = runTest {
        remote.pages = listOf(Result.Success(historyPage(historyItem("restored", "q1"))))
        val sync = gameSync()

        sync.sync()
        sync.sync()

        assertEquals(emptyList(), remote.recordedIds)
        // Its empty content gives no game instead of a failure.
        assertNull(dao.rows.getValue("restored").toSavedGameOrNull())
    }

    @Test
    fun theHistoryIsReadPageAfterPageUntilItGivesTenQuizzes() = runTest {
        remote.pages = listOf(
            // 100 games on 4 quizzes, then 100 games on 5 others, then the tenth quiz on the third page.
            Result.Success(historyPage(*games(100, perQuiz = 25), page = 0, totalPages = 5)),
            Result.Success(historyPage(*games(100, perQuiz = 20, first = 100), page = 1, totalPages = 5)),
            Result.Success(historyPage(*games(100, perQuiz = 1, first = 500), page = 2, totalPages = 5)),
            Result.Success(historyPage(*games(100, perQuiz = 1, first = 900), page = 3, totalPages = 5)),
        )

        gameSync().sync()

        assertEquals(listOf(0 to 100, 1 to 100, 2 to 100), remote.historyCalls)
        assertEquals(10, dao.rows.size)
        assertEquals(10, dao.rows.values.map { it.quizId }.toSet().size)
        // The last game of a quiz is the first one that the history gives for it.
        assertTrue(dao.rows.keys.containsAll(listOf("game-0", "game-25", "game-100", "game-500")))
    }

    @Test
    fun theHistoryIsReadToItsEndWhenItHasFewerThanTenQuizzes() = runTest {
        remote.pages = listOf(
            Result.Success(historyPage(*games(100, perQuiz = 50), page = 0, totalPages = 2)),
            Result.Success(historyPage(*games(30, perQuiz = 50, first = 150), page = 1, totalPages = 2)),
        )

        gameSync().sync()

        assertEquals(listOf(0 to 100, 1 to 100), remote.historyCalls)
        assertEquals(setOf("game-0", "game-50", "game-150"), dao.rows.keys)
    }

    @Test
    fun aQuizWithoutANameAndAnAbandonedGameAreLeftOut() = runTest {
        remote.pages = listOf(
            Result.Success(
                historyPage(
                    historyItem("private-now", "q1", quizName = null),
                    historyItem("abandoned-q2", "q2", status = UserQuizGameHistoryItemDtoOut.Status.ABANDONED),
                    historyItem("completed-q2", "q2"),
                    historyItem("abandoned-q3", "q3", status = UserQuizGameHistoryItemDtoOut.Status.ABANDONED),
                    historyItem("no-photo", "q4", photo = null),
                ),
            ),
        )

        gameSync().sync()

        assertEquals(setOf("completed-q2", "no-photo"), dao.rows.keys)
        assertNull(dao.rows.getValue("no-photo").asRecentQuiz().photo)
    }

    @Test
    fun aGameAlreadyOnTheDeviceIsLeftUnchanged() = runTest {
        val local = completedRow("same-id", "q1", owner = USER).copy(syncStatus = QuizGameSyncStatus.SENT)
        dao.add(local)
        remote.pages = listOf(Result.Success(historyPage(historyItem("same-id", "q1", quizName = "Renamed"), historyItem("other", "q2"))))

        gameSync().sync()

        assertEquals(local, dao.rows.getValue("same-id"))
        assertEquals(setOf("same-id", "other"), dao.rows.keys)
    }

    @Test
    fun withoutNetworkNothingIsRestoredAndTheNextSyncReadsTheHistoryOnce() = runTest {
        remote.pages = listOf(Result.Error(DataError.Remote.NO_INTERNET))
        val sync = gameSync()

        sync.sync()
        assertTrue(dao.rows.isEmpty())

        remote.pages = listOf(Result.Success(historyPage(historyItem("g1", "q1"))))
        sync.sync()
        assertEquals(setOf("g1"), dao.rows.keys)

        sync.sync()
        assertEquals(2, remote.historyCalls.size)
    }

    @Test
    fun aSecondPageThatFailsRestoresNothingUntilTheNextSync() = runTest {
        remote.pages = listOf(Result.Success(historyPage(historyItem("g1", "q1"), page = 0, totalPages = 2)))
        val sync = gameSync()

        sync.sync()
        assertTrue(dao.rows.isEmpty())

        remote.pages = remote.pages + Result.Success(historyPage(historyItem("g2", "q2"), page = 1, totalPages = 2))
        sync.sync()
        assertEquals(setOf("g1", "g2"), dao.rows.keys)
    }

    @Test
    fun theHistoryOfAnAccountThatLeftIsNotGivenToTheNextOne() = runTest {
        remote.pages = listOf(Result.Success(historyPage(historyItem("of-first", "q1"))))
        remote.beforeHistory = { profile.signIn(OTHER) }
        val sync = gameSync()

        sync.sync()
        assertTrue(dao.rows.isEmpty())

        remote.beforeHistory = {}
        remote.pages = listOf(Result.Success(historyPage(historyItem("of-second", "q2"))))
        sync.sync()

        assertEquals(setOf("of-second"), dao.rows.keys)
        assertEquals(OTHER, dao.rows.getValue("of-second").ownerSubject)
    }

    @Test
    fun aReplayProposesTheLevelOrTheCustomSettingsOfTheRestoredGame() = runTest {
        remote.pages = listOf(
            Result.Success(
                historyPage(
                    historyItem("expert", "q1", settings = GameSettingsDto(GameSettingsDto.Level.EXPERT, 12, 1, GameSettingsDto.Names.SCIENTIFIC, 20)),
                    historyItem("custom", "q2", settings = GameSettingsDto(GameSettingsDto.Level.CUSTOM, 9, 3, GameSettingsDto.Names.COMMON, 20)),
                    historyItem("untimed", "q3", settings = GameSettingsDto(GameSettingsDto.Level.CUSTOM, 6, 2, GameSettingsDto.Names.BOTH, null)),
                    // A level added by a later version of the API keeps its values.
                    historyItem("unknown", "q4", settings = GameSettingsDto(GameSettingsDto.Level.UNKNOWN_DEFAULT_OPEN_API, 7, 2, GameSettingsDto.Names.SCIENTIFIC, null)),
                ),
            ),
        )

        gameSync().sync()

        // `GamesViewModel` proposes `RecentQuiz.settings` when the replay button opens the settings.
        fun proposed(id: String) = dao.rows.getValue(id).asRecentQuiz().settings
        assertEquals(GameSettings.Level(GameLevel.EXPERT), proposed("expert"))
        assertEquals(GameSettings.Custom(GameRules(9, 3, NameDisplay.COMMON, timeLimited = true)), proposed("custom"))
        assertEquals(GameSettings.Custom(GameRules(6, 2, NameDisplay.BOTH, timeLimited = false)), proposed("untimed"))
        assertEquals(GameSettings.Custom(GameRules(7, 2, NameDisplay.SCIENTIFIC, timeLimited = false)), proposed("unknown"))
    }
}
