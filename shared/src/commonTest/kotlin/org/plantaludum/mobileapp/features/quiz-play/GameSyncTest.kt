package org.plantaludum.mobileapp.features.`quiz-play`

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runTest
import org.plantaludum.api.sdk.model.GameSettingsDto
import org.plantaludum.api.sdk.model.UserQuizGameErrorDtoIn
import org.plantaludum.mobileapp.core.auth.service.AccountGate
import org.plantaludum.mobileapp.core.database.game.QuizGameStatus
import org.plantaludum.mobileapp.core.database.game.QuizGameSyncStatus
import org.plantaludum.mobileapp.features.favorites.FakeProfileSource
import org.plantaludum.mobileapp.features.`quiz-play`.data.DefaultGameSync
import org.plantaludum.mobileapp.features.`quiz-play`.data.network.RecordOutcome
import org.plantaludum.mobileapp.features.`quiz-play`.domain.GameLevel
import org.plantaludum.mobileapp.features.`quiz-play`.domain.GameRules
import org.plantaludum.mobileapp.features.`quiz-play`.domain.GameSettings
import org.plantaludum.mobileapp.features.`quiz-play`.domain.NameDisplay
import org.plantaludum.mobileapp.features.`quiz-play`.domain.Outcome
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds

private const val USER = "user-1"
private const val OTHER = "user-2"

/** The sending of the games, on fakes. The restoring of the games of the account is in [GameRestoreTest]. */
@OptIn(ExperimentalCoroutinesApi::class)
class GameSyncTest {

    private val dao = FakeQuizGameSyncDao()
    private val remote = FakeGameRemote()
    private val profile = FakeProfileSource()
    private val tokenDrops = mutableListOf<String?>()

    private fun TestScope.gameSync() = DefaultGameSync(
        dao = dao,
        remote = remote,
        accountGate = AccountGate(profile) { tokenDrops += profile.profile.value?.subject },
        // The test scope itself, not backgroundScope: advanceUntilIdle() skips background tasks.
        appScope = this,
    )

    @Test
    fun aGuestSendsNothingAndKeepsItsGames() = runTest {
        dao.add(completedRow("g1"))

        gameSync().sync()

        assertEquals(emptyList(), remote.recordedIds)
        assertEquals(emptyList(), remote.historyCalls)
        assertNull(dao.rows.getValue("g1").ownerSubject)
        assertEquals(QuizGameSyncStatus.PENDING, dao.syncStatusOf("g1"))
    }

    @Test
    fun signInGivesTheFinishedGuestGamesToTheAccountEvenWithoutNetwork() = runTest {
        dao.add(
            completedRow("done-1"),
            completedRow("done-2", endedAt = 3_000),
            completedRow("in-progress").copy(status = QuizGameStatus.IN_PROGRESS, endedAt = null),
            completedRow("other", owner = OTHER),
        )
        remote.outcomes += mapOf("done-1" to RecordOutcome.UNREACHABLE)
        profile.signIn(USER)

        gameSync().sync()

        assertEquals(USER, dao.rows.getValue("done-1").ownerSubject)
        assertEquals(USER, dao.rows.getValue("done-2").ownerSubject)
        assertNull(dao.rows.getValue("in-progress").ownerSubject)
        assertEquals(OTHER, dao.rows.getValue("other").ownerSubject)
    }

    @Test
    fun theGamesThatWaitLeaveOldestFirst() = runTest {
        profile.signIn(USER)
        dao.add(
            completedRow("third", owner = USER, endedAt = 3_000),
            completedRow("first", owner = USER, endedAt = 1_500),
            completedRow("guest-second", endedAt = 2_000),
        )

        gameSync().sync()

        assertEquals(listOf("first", "guest-second", "third"), remote.recordedIds)
        assertTrue(dao.rows.values.all { it.syncStatus == QuizGameSyncStatus.SENT })
    }

    @Test
    fun aGameAlreadySentIsNotSentAgain() = runTest {
        profile.signIn(USER)
        dao.add(completedRow("g1", owner = USER))
        val sync = gameSync()

        sync.sync()
        sync.sync()

        assertEquals(listOf("g1"), remote.recordedIds)
    }

    @Test
    fun everyAnswerOfTheServer() = runTest {
        profile.signIn(USER)
        listOf("recorded", "refused", "failed", "after-failed", "unreachable", "after-unreachable").forEachIndexed { index, id ->
            dao.add(completedRow(id, owner = USER, endedAt = 2_000L + index))
        }
        remote.outcomes += mapOf(
            "refused" to RecordOutcome.REFUSED,
            "failed" to RecordOutcome.FAILED,
            "unreachable" to RecordOutcome.UNREACHABLE,
        )
        val sync = gameSync()

        sync.sync()

        // A refused or failed game does not hold the next one; an unreachable server stops the queue.
        assertEquals(listOf("recorded", "refused", "failed", "after-failed", "unreachable"), remote.recordedIds)
        assertEquals(
            mapOf(
                "recorded" to QuizGameSyncStatus.SENT,
                "refused" to QuizGameSyncStatus.REFUSED,
                "failed" to QuizGameSyncStatus.PENDING,
                "after-failed" to QuizGameSyncStatus.SENT,
                "unreachable" to QuizGameSyncStatus.PENDING,
                "after-unreachable" to QuizGameSyncStatus.PENDING,
            ),
            dao.rows.mapValues { it.value.syncStatus },
        )
        // The history is not asked from a server that could not be reached.
        assertEquals(emptyList(), remote.historyCalls)

        remote.outcomes.clear()
        remote.recorded.clear()
        sync.sync()

        assertEquals(listOf("failed", "unreachable", "after-unreachable"), remote.recordedIds)
        assertEquals(QuizGameSyncStatus.REFUSED, dao.syncStatusOf("refused"))
        assertEquals(1, remote.historyCalls.size)
    }

    @Test
    fun aRefusedGameStaysOnTheDeviceAndLetsTheNextOneLeave() = runTest {
        profile.signIn(USER)
        dao.add(completedRow("quiz-deleted", quizId = "gone", owner = USER, endedAt = 2_000), completedRow("next", owner = USER, endedAt = 3_000))
        remote.outcomes["quiz-deleted"] = RecordOutcome.REFUSED

        gameSync().sync()

        assertEquals(listOf("quiz-deleted", "next"), remote.recordedIds)
        assertEquals(QuizGameStatus.COMPLETED, dao.rows.getValue("quiz-deleted").status)
        assertEquals(QuizGameSyncStatus.REFUSED, dao.syncStatusOf("quiz-deleted"))
        assertEquals(QuizGameSyncStatus.SENT, dao.syncStatusOf("next"))
    }

    @Test
    fun aSwitchOfAccountInTheMiddleKeepsTheOtherGamesForTheirAccount() = runTest {
        profile.signIn(USER)
        dao.add(completedRow("g1", owner = USER, endedAt = 2_000), completedRow("g2", owner = USER, endedAt = 3_000))
        remote.beforeRecord = { profile.signIn(OTHER) }
        val sync = gameSync()

        sync.sync()

        assertEquals(listOf("g1"), remote.recordedIds)
        assertEquals(QuizGameSyncStatus.PENDING, dao.syncStatusOf("g2"))
        assertEquals(USER, dao.rows.getValue("g2").ownerSubject)
        // The token of the first account is dropped when the switch is noticed, before any request of the second.
        assertEquals(listOf<String?>(USER, OTHER), tokenDrops)
        assertEquals(emptyList(), remote.historyCalls)

        remote.beforeRecord = {}
        sync.sync()
        assertEquals(listOf("g1"), remote.recordedIds)

        profile.signIn(USER)
        sync.sync()
        assertEquals(listOf("g1", "g2"), remote.recordedIds)
    }

    @Test
    fun anExpiredSessionKeepsTheGameUntilTheNextSignIn() = runTest {
        profile.signIn(USER)
        dao.add(completedRow("g1", owner = USER))
        // What a 401 gives.
        remote.outcomes["g1"] = RecordOutcome.UNREACHABLE
        val sync = gameSync()

        sync.sync()
        assertEquals(QuizGameSyncStatus.PENDING, dao.syncStatusOf("g1"))

        profile.signIn(null)
        sync.sync()
        assertEquals(listOf("g1"), remote.recordedIds)

        remote.outcomes.clear()
        profile.signIn(USER)
        sync.sync()

        assertEquals(listOf("g1", "g1"), remote.recordedIds)
        assertEquals(QuizGameSyncStatus.SENT, dao.syncStatusOf("g1"))
    }

    @Test
    fun anAbandonedGameAndAGameInProgressAreNeverSent() = runTest {
        profile.signIn(USER)
        dao.add(
            completedRow("abandoned", owner = USER).copy(status = QuizGameStatus.ABANDONED),
            completedRow("guest-abandoned").copy(status = QuizGameStatus.ABANDONED),
            completedRow("in-progress", owner = USER).copy(status = QuizGameStatus.IN_PROGRESS, endedAt = null),
        )

        gameSync().sync()

        assertEquals(emptyList(), remote.recordedIds)
        assertTrue(dao.rows.values.all { it.syncStatus == QuizGameSyncStatus.PENDING })
    }

    @Test
    fun theBodyOfAGameCarriesItsNumbersItsSettingsAndItsMistakesInOrder() = runTest {
        profile.signIn(USER)
        val played = listOf(Played.WRONG, Played.RIGHT, Played.SKIPPED, Played.TIME_UP) + List(4) { Played.RIGHT }
        // 2026-07-06T20:00:00Z, then 95.5 s later.
        val row = completedRow("g1", "quiz-9", owner = USER, played = played, startedAt = 1_783_368_000_000, endedAt = 1_783_368_095_500)
        dao.add(row)

        gameSync().sync()

        val game = savedGame("g1", "quiz-9", played = played)
        val questions = game.state.questions
        val body = remote.recorded.single()
        assertEquals("g1", body.id)
        assertEquals("quiz-9", body.quizId)
        assertEquals("COMPLETED", body.status.value)
        assertEquals(
            GameSettingsDto(GameSettingsDto.Level.INTERMEDIATE, plantCount = 4, photosPerQuestion = 2, names = GameSettingsDto.Names.BOTH, timeLimitSeconds = null),
            body.settings,
        )
        assertEquals(8, body.questionCount)
        assertEquals(5, body.rightAnswerCount)
        assertEquals(84, body.durationSeconds)
        assertEquals("2026-07-06T20:00:00Z", body.startedAt)
        assertEquals("2026-07-06T20:01:35.500Z", body.finishedAt)
        assertEquals(
            listOf(
                UserQuizGameErrorDtoIn(
                    questions[0].plant.taxonId,
                    UserQuizGameErrorDtoIn.Reason.WRONG_ANSWER,
                    answeredTaxonId = (game.state.outcomes[0] as Outcome.Wrong).given.taxonId,
                ),
                UserQuizGameErrorDtoIn(questions[2].plant.taxonId, UserQuizGameErrorDtoIn.Reason.SKIPPED),
                UserQuizGameErrorDtoIn(questions[3].plant.taxonId, UserQuizGameErrorDtoIn.Reason.TIME_UP),
            ),
            body.errors,
        )
    }

    @Test
    fun aGameFinishedWithThePreviousVersionIsSent() = runTest {
        profile.signIn(USER)
        val played = listOf(Played.WRONG, Played.RIGHT, Played.SKIPPED, Played.TIME_UP) + List(4) { Played.RIGHT }
        val row = completedRow("old", played = played)
        val given = (savedGame("old", played = played).state.outcomes[0] as Outcome.Wrong).given.taxonId
        // What the version without NOT_SHOWN and without a sync status wrote for this game.
        val previous = """[{"type":"WRONG","given":"$given"},{"type":"RIGHT"},{"type":"SKIPPED"},{"type":"TIME_UP"},""" +
            """{"type":"RIGHT"},{"type":"RIGHT"},{"type":"RIGHT"},{"type":"RIGHT"}]"""
        assertEquals(previous, row.outcomesJson)
        assertEquals(QuizGameSyncStatus.PENDING, row.syncStatus)
        dao.add(row)

        gameSync().sync()

        val body = remote.recorded.single()
        assertEquals(8, body.questionCount)
        assertEquals(body.questionCount, body.rightAnswerCount + body.errors.size)
        assertEquals(
            listOf(UserQuizGameErrorDtoIn.Reason.WRONG_ANSWER, UserQuizGameErrorDtoIn.Reason.SKIPPED, UserQuizGameErrorDtoIn.Reason.TIME_UP),
            body.errors.map { it.reason },
        )
        assertEquals(USER, dao.rows.getValue("old").ownerSubject)
        assertEquals(QuizGameSyncStatus.SENT, dao.syncStatusOf("old"))
    }

    @Test
    fun aQuestionPassedWithoutAPhotoIsLeftOutOfTheNumbersSent() = runTest {
        profile.signIn(USER)
        val played = listOf(Played.RIGHT, Played.NOT_SHOWN, Played.SKIPPED, Played.NOT_SHOWN) + List(4) { Played.RIGHT }
        val row = completedRow("g1", owner = USER, played = played)
        // The column counts every question, which the server must not receive.
        assertEquals(8, row.questionCount)
        dao.add(row)

        gameSync().sync()

        val body = remote.recorded.single()
        assertEquals(6, body.questionCount)
        assertEquals(5, body.rightAnswerCount)
        assertEquals(listOf(UserQuizGameErrorDtoIn.Reason.SKIPPED), body.errors.map { it.reason })
        // Every plant asked, so that the two questions per plant of the server still hold.
        assertEquals(4, body.settings.plantCount)
    }

    @Test
    fun expertAndCustomSettingsAreSentWithTheirLevel() = runTest {
        profile.signIn(USER)
        val custom = GameSettings.Custom(GameRules(plantCount = 9, photosPerQuestion = 3, names = NameDisplay.COMMON, timeLimited = false))
        dao.add(
            completedRow("expert", owner = USER, endedAt = 2_000, settings = GameSettings.Level(GameLevel.EXPERT)),
            completedRow("custom", owner = USER, endedAt = 3_000, settings = custom),
        )

        gameSync().sync()

        val (expert, sentCustom) = remote.recorded.map { it.settings }
        // The plants really played, not the "all plants" of the level nor the 9 that were asked for.
        assertEquals(GameSettingsDto(GameSettingsDto.Level.EXPERT, 4, 1, GameSettingsDto.Names.SCIENTIFIC, timeLimitSeconds = 20), expert)
        assertEquals(GameSettingsDto(GameSettingsDto.Level.CUSTOM, 4, 3, GameSettingsDto.Names.COMMON, timeLimitSeconds = null), sentCustom)
    }

    @Test
    fun aGameThatCannotBeReadIsSetAsideAndLetsTheNextOneLeave() = runTest {
        profile.signIn(USER)
        dao.add(completedRow("broken", owner = USER, endedAt = 2_000).copy(contentJson = "not json"), completedRow("next", owner = USER, endedAt = 3_000))
        val sync = gameSync()

        sync.sync()
        sync.sync()

        assertEquals(listOf("next"), remote.recordedIds)
        assertEquals(QuizGameSyncStatus.REFUSED, dao.syncStatusOf("broken"))
    }

    @Test
    fun aFailureOfTheDatabaseIsNotThrown() = runTest {
        profile.signIn(USER)
        dao.add(completedRow("g1", owner = USER))
        dao.fails = true
        val sync = gameSync()

        sync.sync()
        assertEquals(emptyList(), remote.recordedIds)

        dao.fails = false
        sync.sync()
        assertEquals(listOf("g1"), remote.recordedIds)
    }

    @Test
    fun aRequestedSyncReturnsBeforeASlowServerAnswers() = runTest {
        profile.signIn(USER)
        dao.add(completedRow("g1", owner = USER))
        remote.beforeRecord = { delay(20.seconds) }
        val sync = gameSync()

        sync.requestSync()

        // The caller goes on at once: nothing was sent yet, and no time has passed.
        assertEquals(0, currentTime)
        assertEquals(emptyList(), remote.recordedIds)
        assertEquals(QuizGameSyncStatus.PENDING, dao.syncStatusOf("g1"))

        advanceUntilIdle()

        assertEquals(20_000, currentTime)
        assertEquals(QuizGameSyncStatus.SENT, dao.syncStatusOf("g1"))
    }

    @Test
    fun aGameFinishedWhileAnotherIsBeingSentLeavesAfterIt() = runTest {
        profile.signIn(USER)
        dao.add(completedRow("g1", owner = USER, endedAt = 2_000))
        remote.beforeRecord = { if (it == "g1") delay(20.seconds) }
        val sync = gameSync()

        sync.requestSync()
        testScheduler.advanceTimeBy(5_000)
        dao.add(completedRow("g2", endedAt = 3_000))
        sync.requestSync()
        advanceUntilIdle()

        assertEquals(listOf("g1", "g2"), remote.recordedIds)
        assertEquals(USER, dao.rows.getValue("g2").ownerSubject)
    }

    private fun TestScope.signals(sync: DefaultGameSync): List<Unit> {
        val signals = mutableListOf<Unit>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { sync.gamesSent.collect { signals += it } }
        return signals
    }

    @Test
    fun aPassThatSentAGameSignalsItOnce() = runTest {
        profile.signIn(USER)
        dao.add(completedRow("g1", owner = USER), completedRow("g2", owner = USER, endedAt = 3_000))
        val sync = gameSync()
        val signals = signals(sync)

        sync.sync()

        assertEquals(listOf("g1", "g2"), remote.recordedIds)
        assertEquals(1, signals.size)
    }

    @Test
    fun aPassThatSentNothingSignalsNothing() = runTest {
        dao.add(completedRow("guest"))
        val sync = gameSync()
        val signals = signals(sync)

        // A guest, then an account without any game that waits.
        sync.sync()
        profile.signIn(USER)
        dao.rows.clear()
        sync.sync()
        // A refused game and a server that cannot be reached send nothing either.
        dao.add(completedRow("refused", owner = USER), completedRow("unreachable", owner = USER, endedAt = 3_000))
        remote.outcomes += mapOf("refused" to RecordOutcome.REFUSED, "unreachable" to RecordOutcome.UNREACHABLE)
        sync.sync()

        assertEquals(emptyList(), signals)
    }

    @Test
    fun eachPassThatSentAGameSignalsIt() = runTest {
        profile.signIn(USER)
        dao.add(completedRow("g1", owner = USER))
        val sync = gameSync()
        val signals = signals(sync)

        sync.sync()
        sync.sync()
        dao.add(completedRow("g2", owner = USER, endedAt = 3_000))
        sync.sync()

        assertEquals(2, signals.size)
    }

    @Test
    fun aGameSentBeforeTheServerBecameUnreachableIsSignalled() = runTest {
        profile.signIn(USER)
        dao.add(completedRow("g1", owner = USER), completedRow("g2", owner = USER, endedAt = 3_000))
        remote.outcomes += mapOf("g2" to RecordOutcome.UNREACHABLE)
        val sync = gameSync()
        val signals = signals(sync)

        sync.sync()

        assertEquals(1, signals.size)
    }
}
