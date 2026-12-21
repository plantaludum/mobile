package org.plantaludum.mobileapp.features.`quiz-play`

import androidx.room.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.plantaludum.api.sdk.model.GameSettingsDto
import org.plantaludum.mobileapp.core.auth.service.AccountGate
import org.plantaludum.mobileapp.core.database.PlantaludumDatabase
import org.plantaludum.mobileapp.core.database.PlantaludumDatabaseConstructor
import org.plantaludum.mobileapp.core.database.game.QuizGameSyncStatus
import org.plantaludum.mobileapp.core.domain.Result
import org.plantaludum.mobileapp.core.domain.TimeProvider
import org.plantaludum.mobileapp.features.favorites.FakeProfileSource
import org.plantaludum.mobileapp.features.`quiz-play`.data.DefaultGameSync
import org.plantaludum.mobileapp.features.`quiz-play`.data.network.RecordOutcome
import org.plantaludum.mobileapp.features.`quiz-play`.data.repository.DefaultQuizGameRepository
import org.plantaludum.mobileapp.features.`quiz-play`.domain.GameLevel
import org.plantaludum.mobileapp.features.`quiz-play`.domain.GameRules
import org.plantaludum.mobileapp.features.`quiz-play`.domain.GameSettings
import org.plantaludum.mobileapp.features.`quiz-play`.domain.GameStatus
import org.plantaludum.mobileapp.features.`quiz-play`.domain.NameDisplay
import org.plantaludum.mobileapp.features.`quiz-play`.domain.PlantPhoto
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/**
 * The sending and the restoring of the games on a real Room database (bundled SQLite), which only
 * runs on iOS in this project, with the repository that the Games screen reads.
 */
class QuizGameSyncStoreTest {

    private val database = Room.inMemoryDatabaseBuilder<PlantaludumDatabase>(
        factory = { PlantaludumDatabaseConstructor.initialize() },
    ).setDriver(BundledSQLiteDriver()).setQueryCoroutineContext(Dispatchers.IO).build()

    private val profile = FakeProfileSource()
    private var now = 1_000L
    private val games = DefaultQuizGameRepository(database.quizGameDao(), profile, TimeProvider { now++ })
    private val remote = FakeGameRemote()
    private val sync = DefaultGameSync(database.quizGameSyncDao(), remote, AccountGate(profile) {}, CoroutineScope(SupervisorJob()))

    @AfterTest
    fun close() = database.close()

    private suspend fun recent() = games.recentQuizzes.first()

    private suspend fun finish(id: String, quizId: String, settings: GameSettings = GameSettings.Level(GameLevel.INTERMEDIATE)) {
        games.start(savedGame(id, quizId, settings))
        games.complete(finishedGame(id, quizId, settings = settings))
    }

    /** The row of a game whatever its account, which the repository never gives. */
    private suspend fun row(id: String) = listOf(null, "user-a", "user-b").firstNotNullOf { database.quizGameDao().getGame(id, it) }

    @Test
    fun theFinishedGuestGamesJoinTheAccountAtSignInEvenWithoutNetwork() = runBlocking {
        games.start(savedGame("abandoned", "q3"))
        finish("guest-done", "q1")
        games.start(savedGame("guest-going", "q2"))
        remote.outcomes["guest-done"] = RecordOutcome.UNREACHABLE

        profile.signIn("user-a")
        sync.sync()

        assertEquals("user-a", row("guest-done").ownerSubject)
        assertEquals(QuizGameSyncStatus.PENDING, row("guest-done").syncStatus)
        assertNull(row("guest-going").ownerSubject)
        assertNull(row("abandoned").ownerSubject)
        assertEquals(listOf("q1"), recent().map { it.quizId })

        // The game now belongs to the account: a guest and another account do not see it.
        profile.signIn(null)
        assertEquals(emptyList(), recent())
        assertEquals("guest-going", games.gameInProgress.first()!!.gameId)
        profile.signIn("user-b")
        sync.sync()
        assertEquals(emptyList(), recent())
        assertEquals(listOf("guest-done"), remote.recordedIds)
    }

    @Test
    fun theFinishedGamesOfTheAccountLeaveOldestFirstAndOnce() = runBlocking {
        profile.signIn("user-b")
        finish("of-b", "q9")
        profile.signIn("user-a")
        finish("first", "q1")
        games.start(savedGame("abandoned", "q2"))
        finish("second", "q2")
        finish("third", "q1")
        games.start(savedGame("going", "q3"))

        sync.sync()
        sync.sync()

        assertEquals(listOf("first", "second", "third"), remote.recordedIds)
        assertEquals(QuizGameSyncStatus.SENT, row("third").syncStatus)
        assertEquals(QuizGameSyncStatus.PENDING, row("of-b").syncStatus)
        assertEquals(QuizGameSyncStatus.PENDING, row("abandoned").syncStatus)
        assertEquals(GameStatus.ABANDONED, games.load("abandoned")!!.status)
    }

    @Test
    fun aRefusedGameStaysListedAndIsNotSentAgain() = runBlocking {
        profile.signIn("user-a")
        finish("refused", "q1")
        finish("next", "q2")
        remote.outcomes["refused"] = RecordOutcome.REFUSED

        sync.sync()
        sync.sync()

        assertEquals(listOf("refused", "next"), remote.recordedIds)
        assertEquals(QuizGameSyncStatus.REFUSED, row("refused").syncStatus)
        assertEquals(listOf("q2", "q1"), recent().map { it.quizId })
    }

    @Test
    fun aGuestGameFinishedAfterTheSignInJoinsTheAccount() = runBlocking {
        games.start(savedGame("g1", "q1"))
        profile.signIn("user-a")
        sync.sync()
        assertNull(row("g1").ownerSubject)

        games.complete(finishedGame("g1", "q1"))
        sync.sync()

        assertEquals("user-a", row("g1").ownerSubject)
        assertEquals(listOf("g1"), remote.recordedIds)
        assertEquals(QuizGameSyncStatus.SENT, row("g1").syncStatus)
    }

    @Test
    fun theGamesOfTheAccountAreListedWithThoseOfTheDeviceByDate() = runBlocking {
        finish("local", "q-local")
        remote.pages = listOf(
            Result.Success(
                historyPage(
                    historyItem("restored-new", "q-new", finishedAt = "2026-07-06T20:00:00Z"),
                    // The same id as a game of the device, which the server names differently.
                    historyItem("local", "q-local", finishedAt = "2026-07-05T20:00:00Z", quizName = "Renamed"),
                    historyItem("restored-old", "q-old", finishedAt = "1970-01-01T00:00:00.500Z", photo = null),
                ),
            ),
        )

        profile.signIn("user-a")
        sync.sync()
        sync.sync()

        val lines = recent()
        assertEquals(listOf("q-new", "q-local", "q-old"), lines.map { it.quizId })
        assertEquals("Quiz q-local", lines[1].quizName)
        assertEquals(1_783_368_000_000, lines[0].endedAt)
        assertEquals(GameSettings.Level(GameLevel.DISCOVERY), lines[0].settings)
        assertEquals(PlantPhoto(0, "https://example.org/q-new.jpg", "Alex", "CC_BY"), lines[0].photo)
        assertNull(lines[2].photo)
        // Only the game of the device leaves; a restored game is already on the account.
        assertEquals(listOf("local"), remote.recordedIds)
        assertEquals(QuizGameSyncStatus.SENT, row("restored-new").syncStatus)
        // A restored game has no content: it gives no game to open, and no game in progress.
        assertNull(games.load("restored-new"))
        assertNull(games.gameInProgress.first())

        profile.signIn(null)
        assertEquals(emptyList(), recent())
    }

    @Test
    fun aRestoredGameMoreRecentThanTheOneOfTheDeviceGivesTheLineAndTheSettingsOfAReplay() = runBlocking {
        profile.signIn("user-a")
        finish("local", "q1")
        remote.pages = listOf(
            Result.Success(
                historyPage(
                    historyItem(
                        "elsewhere", "q1", finishedAt = "2026-07-06T20:00:00Z",
                        settings = GameSettingsDto(GameSettingsDto.Level.CUSTOM, 9, 1, GameSettingsDto.Names.SCIENTIFIC, timeLimitSeconds = 20),
                    ),
                    historyItem("expert", "q2", finishedAt = "2026-07-05T20:00:00Z", settings = GameSettingsDto(GameSettingsDto.Level.EXPERT, 12, 1, GameSettingsDto.Names.SCIENTIFIC, 20)),
                ),
            ),
        )

        sync.sync()

        val (first, second) = recent()
        assertEquals("elsewhere", first.gameId)
        assertEquals(GameSettings.Custom(GameRules(9, 1, NameDisplay.SCIENTIFIC, timeLimited = true)), first.settings)
        assertEquals(GameSettings.Level(GameLevel.EXPERT), second.settings)
    }

    @Test
    fun withoutNetworkTheGamesOfTheDeviceAreStillListed() = runBlocking {
        profile.signIn("user-a")
        finish("local", "q1")
        remote.outcomes["local"] = RecordOutcome.UNREACHABLE
        remote.pages = emptyList()

        sync.sync()

        assertEquals(listOf("q1"), recent().map { it.quizId })
    }
}
