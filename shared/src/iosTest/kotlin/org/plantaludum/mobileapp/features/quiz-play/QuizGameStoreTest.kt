package org.plantaludum.mobileapp.features.`quiz-play`

import androidx.room.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.plantaludum.mobileapp.core.database.PlantaludumDatabase
import org.plantaludum.mobileapp.core.database.PlantaludumDatabaseConstructor
import org.plantaludum.mobileapp.core.domain.Result
import org.plantaludum.mobileapp.core.domain.TimeProvider
import org.plantaludum.mobileapp.features.favorites.FakeProfileSource
import org.plantaludum.mobileapp.features.`quiz-play`.data.local.toEntity
import org.plantaludum.mobileapp.features.`quiz-play`.data.repository.DefaultQuizGameRepository
import org.plantaludum.mobileapp.features.`quiz-play`.domain.GameLevel
import org.plantaludum.mobileapp.features.`quiz-play`.domain.GameSettings
import org.plantaludum.mobileapp.features.`quiz-play`.domain.GameStatus
import org.plantaludum.mobileapp.features.`quiz-play`.domain.Outcome
import org.plantaludum.mobileapp.features.`quiz-play`.domain.SavedGame
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** The repository of the games on a real Room database (bundled SQLite), which only runs on iOS in this project. */
class QuizGameStoreTest {

    private val database = Room.inMemoryDatabaseBuilder<PlantaludumDatabase>(
        factory = { PlantaludumDatabaseConstructor.initialize() },
    ).setDriver(BundledSQLiteDriver()).setQueryCoroutineContext(Dispatchers.IO).build()

    private val profile = FakeProfileSource()
    private var now = 1_000L
    private val games = DefaultQuizGameRepository(database.quizGameDao(), profile, TimeProvider { now++ })

    @AfterTest
    fun close() = database.close()

    private suspend fun inProgress() = games.gameInProgress.first()
    private suspend fun recent() = games.recentQuizzes.first()

    /** Starts a game and ends it, as the game screen does when the result appears. */
    private suspend fun finish(id: String, quizId: String, right: Int = 8, settings: GameSettings = GameSettings.Level(GameLevel.INTERMEDIATE)) {
        games.start(savedGame(id, quizId, settings))
        games.complete(finishedGame(id, quizId, right, settings))
    }

    @Test
    fun aGuestKeepsAGameAndFindsItAgain() = runBlocking {
        val game = savedGame("g1")
        assertIs<Result.Success<Unit>>(games.start(game))

        assertEquals(game, games.load("g1"))
        assertTrue(games.hasGameInProgress())
        val card = inProgress()!!
        assertEquals("g1", card.gameId)
        assertEquals("Quiz q1", card.quizName)
        assertEquals(1, card.questionNumber)
        assertEquals(8, card.questionCount)
        assertEquals(game.state.question!!.photos.first(), card.photo)
        assertEquals(emptyList(), recent())
    }

    @Test
    fun savingMovesTheGameForwardAndCompletingListsTheQuiz() = runBlocking {
        games.start(savedGame("g1"))

        val third = savedGame("g1", played = listOf(Played.RIGHT, Played.WRONG))
        games.save(third)
        assertEquals(third, games.load("g1"))
        assertEquals(3, inProgress()!!.questionNumber)

        games.complete(finishedGame("g1", right = 6))

        assertNull(inProgress())
        assertFalse(games.hasGameInProgress())
        val line = recent().single()
        assertEquals("q1", line.quizId)
        assertEquals(6, line.rightCount)
        assertEquals(8, line.questionCount)
        assertEquals(GameStatus.COMPLETED, games.load("g1")!!.status)
    }

    @Test
    fun aGameOfAnAccountIsHiddenFromAGuestAndFromAnotherAccount() = runBlocking {
        profile.signIn("user-a")
        games.start(savedGame("g-a", "q1"))
        finish("done-a", "q2")
        // Finishing started a second game, which abandoned the first one: start it again alone.
        games.start(savedGame("g-a2", "q1"))

        assertEquals("g-a2", inProgress()!!.gameId)
        assertEquals(listOf("q2"), recent().map { it.quizId })

        profile.signIn(null)
        assertNull(inProgress())
        assertFalse(games.hasGameInProgress())
        assertEquals(emptyList(), recent())
        assertNull(games.load("g-a2"))

        profile.signIn("user-b")
        assertNull(inProgress())
        assertEquals(emptyList(), recent())

        profile.signIn("user-a")
        assertEquals("g-a2", inProgress()!!.gameId)
        assertEquals(listOf("q2"), recent().map { it.quizId })
    }

    @Test
    fun theGamesOfAGuestStayVisibleAfterSignIn() = runBlocking {
        finish("guest-done", "q1")
        games.start(savedGame("guest-game", "q2"))

        profile.signIn("user-a")

        assertEquals("guest-game", inProgress()!!.gameId)
        assertEquals(listOf("q1"), recent().map { it.quizId })
    }

    @Test
    fun aGameStartedByAGuestOnASignedOutDeviceDoesNotAbandonTheGameOfTheAccount() = runBlocking {
        profile.signIn("user-a")
        games.start(savedGame("account-game", "q1"))
        profile.signIn(null)

        games.start(savedGame("guest-game", "q2"))

        assertEquals("guest-game", inProgress()!!.gameId)
        profile.signIn("user-a")
        assertEquals(GameStatus.IN_PROGRESS, games.load("account-game")!!.status)
    }

    @Test
    fun withTwoVisibleGamesInProgressTheOnePlayedLastIsOfferedAndANewGameAbandonsBoth() = runBlocking {
        profile.signIn("user-a")
        games.start(savedGame("account-game", "q1"))
        profile.signIn(null)
        games.start(savedGame("guest-game", "q2"))
        profile.signIn("user-a")
        assertEquals("guest-game", inProgress()!!.gameId)

        games.save(savedGame("account-game", "q1", played = listOf(Played.RIGHT)))
        assertEquals("account-game", inProgress()!!.gameId)

        games.start(savedGame("new-game", "q3"))

        assertEquals("new-game", inProgress()!!.gameId)
        assertEquals(GameStatus.ABANDONED, games.load("account-game")!!.status)
        assertEquals(GameStatus.ABANDONED, games.load("guest-game")!!.status)
        assertEquals(emptyList(), recent())
    }

    @Test
    fun theFlowsFollowAChangeOfAccount() = runBlocking {
        profile.signIn("user-a")
        games.start(savedGame("g-a", "q1"))
        val seen = mutableListOf<String?>()

        seen += inProgress()?.gameId
        profile.signIn("user-b")
        seen += inProgress()?.gameId
        profile.signIn("user-a")
        seen += inProgress()?.gameId

        assertEquals(listOf("g-a", null, "g-a"), seen)
    }

    @Test
    fun onlyTheTenQuizzesFinishedMostRecentlyAreListed() = runBlocking {
        (1..11).forEach { finish("g$it", "q$it") }

        assertEquals((11 downTo 2).map { "q$it" }, recent().map { it.quizId })
    }

    @Test
    fun aQuizPlayedThreeTimesIsListedOnceWithItsLastGame() = runBlocking {
        finish("first", "q1", right = 2, settings = GameSettings.Level(GameLevel.DISCOVERY))
        finish("other", "q2")
        finish("second", "q1", right = 5)
        finish("third", "q1", right = 7, settings = GameSettings.Level(GameLevel.EXPERT))

        val lines = recent()

        assertEquals(listOf("q1", "q2"), lines.map { it.quizId })
        assertEquals("third", lines[0].gameId)
        assertEquals(7, lines[0].rightCount)
        assertEquals(GameSettings.Level(GameLevel.EXPERT), lines[0].settings)
        assertTrue(lines[0].endedAt > lines[1].endedAt)
    }

    @Test
    fun anAbandonedGameIsNotListedAndIsNotBroughtBackByALateSave() = runBlocking {
        games.start(savedGame("g1"))

        games.abandon("g1")
        games.save(savedGame("g1", played = listOf(Played.RIGHT)))
        games.complete(finishedGame("g1"))

        assertNull(inProgress())
        assertEquals(emptyList(), recent())
        val kept: SavedGame = games.load("g1")!!
        assertEquals(GameStatus.ABANDONED, kept.status)
        assertEquals(0, kept.state.index)
    }

    @Test
    fun aRowThatCannotBeReadIsTreatedAsAbsent() = runBlocking {
        games.start(savedGame("g1"))
        database.quizGameDao().updateProgress(
            id = "g1", status = "IN_PROGRESS", questionIndex = 0, rightCount = 0, updatedAt = 5_000, endedAt = null,
            elapsedMs = 0, questionElapsedMs = 0, photoJson = null, outcomesJson = "not json",
        )

        assertNull(inProgress())
        assertFalse(games.hasGameInProgress())
        assertNull(games.load("g1"))
    }

    @Test
    fun startingTheSameGameTwiceReportsAFailureAndKeepsTheFirst() = runBlocking {
        games.start(savedGame("g1"))

        assertIs<Result.Error<*>>(games.start(savedGame("g1", played = listOf(Played.RIGHT))))

        assertEquals(0, games.load("g1")!!.state.index)
    }

    @Test
    fun theGamesSurviveTheCachePurgeOfASignOut() = runBlocking {
        profile.signIn("user-a")
        database.quizDao().upsertQuizKeepingFavorite("q1", "Quiz q1", 1, "2026-01-01", null, false)
        finish("done", "q1")
        games.start(savedGame("going", "q2", played = listOf(Played.RIGHT)))
        val before = database.quizGameDao().getInProgress("user-a") + listOfNotNull(database.quizGameDao().getGame("done", "user-a"))

        database.cacheMaintenanceDao().clearCache()

        assertEquals(emptyList(), database.quizDao().getQuizzesWithTaxons())
        val after = database.quizGameDao().getInProgress("user-a") + listOfNotNull(database.quizGameDao().getGame("done", "user-a"))
        assertEquals(2, after.size)
        assertEquals(before, after)
        assertEquals("going", inProgress()!!.gameId)
        assertEquals(listOf("q1"), recent().map { it.quizId })
    }

    @Test
    fun aGameWithoutAnyQuestionThatCountsIsAbandonedAndNotListed() = runBlocking {
        games.start(savedGame("g1"))

        games.complete(savedGame("g1", played = List(8) { Played.NOT_SHOWN }, status = GameStatus.COMPLETED))

        assertNull(inProgress())
        assertEquals(emptyList(), recent())
        val kept = games.load("g1")!!
        assertEquals(GameStatus.ABANDONED, kept.status)
        assertEquals(List(8) { Outcome.NotShown }, kept.state.outcomes)
    }

    @Test
    fun aGameWithAQuestionThatDoesNotCountIsCompletedWithItsRightAnswers() = runBlocking {
        games.start(savedGame("g1"))

        games.complete(savedGame("g1", played = listOf(Played.NOT_SHOWN) + List(7) { Played.RIGHT }, status = GameStatus.COMPLETED))

        assertEquals(GameStatus.COMPLETED, games.load("g1")!!.status)
        assertEquals(7, recent().single().rightCount)
    }

    private suspend fun finished() = games.observeFinishedGames().first()

    @Test
    fun aGuestCountsOnlyTheGamesFinishedWithoutAnAccount() = runBlocking {
        profile.signIn("user-a")
        finish("done-a", "q1")
        profile.signIn(null)
        finish("guest-1", "q2")
        finish("guest-2", "q3")

        val counted = finished()

        assertEquals(2, counted.size)
        assertEquals(setOf("1", "2", "3", "4"), counted.first().speciesIds)
        assertTrue(counted[0].endedAt < counted[1].endedAt)
    }

    @Test
    fun abandonedGamesAndTheGameInProgressAreNotFinishedGames() = runBlocking {
        finish("done", "q1")
        games.start(savedGame("left", "q2"))
        games.abandon("left")
        games.start(savedGame("going", "q3", played = listOf(Played.RIGHT)))

        assertEquals(1, finished().size)
    }

    @Test
    fun aQuestionPassedWithoutItsPhotoBringsNoSpecies() = runBlocking {
        val played = listOf(Played.RIGHT) + List(7) { Played.NOT_SHOWN }
        val game = savedGame("g1", played = played, status = GameStatus.COMPLETED)
        games.start(savedGame("g1"))

        games.complete(game)

        assertEquals(setOf(game.state.questions.first().plant.taxonId), finished().single().speciesIds)
    }

    @Test
    fun aFinishedGameWithUnreadableContentCountsWithoutSpecies() = runBlocking {
        val row = finishedGame("g1").toEntity(ownerSubject = null, now = 10).copy(endedAt = 20, contentJson = "not json")
        database.quizGameDao().insert(row)

        val counted = finished().single()

        assertEquals(20, counted.endedAt)
        assertEquals(emptySet(), counted.speciesIds)
    }

    @Test
    fun aGameAdoptedByAnAccountIsNoLongerCountedForAGuest() = runBlocking {
        finish("guest-done", "q1")
        assertEquals(1, finished().size)

        database.quizGameSyncDao().adoptCompleted("user-a")

        assertEquals(emptyList(), finished())
        profile.signIn("user-a")
        assertEquals(1, finished().size)
    }
}
