package org.plantaludum.mobileapp.core.auth.service

import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.plantaludum.mobileapp.core.database.game.QuizGameSyncStatus
import org.plantaludum.mobileapp.core.domain.TimeProvider
import org.plantaludum.mobileapp.core.i18n.DeviceLanguage
import org.plantaludum.mobileapp.features.explore.data.repository.TaxonMetadataResolver
import org.plantaludum.mobileapp.features.favorites.EmptyQuizLocalDataSource
import org.plantaludum.mobileapp.features.favorites.FakeFavoriteDao
import org.plantaludum.mobileapp.features.favorites.FakeFavoriteRemote
import org.plantaludum.mobileapp.features.favorites.FakeProfileSource
import org.plantaludum.mobileapp.features.favorites.data.network.LikeOutcome
import org.plantaludum.mobileapp.features.favorites.data.repository.DefaultFavoriteRepository
import org.plantaludum.mobileapp.features.favorites.quiz
import org.plantaludum.mobileapp.features.`quiz-play`.FakeGameRemote
import org.plantaludum.mobileapp.features.`quiz-play`.FakeQuizGameSyncDao
import org.plantaludum.mobileapp.features.`quiz-play`.completedRow
import org.plantaludum.mobileapp.features.`quiz-play`.data.DefaultGameSync
import org.plantaludum.mobileapp.features.`quiz-play`.data.network.RecordOutcome
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private const val FIRST = "user-1"
private const val SECOND = "user-2"

/** The favorites and the games share one [AccountGate], as they do in the app. */
class AccountSwitchSyncTest {

    private val profile = FakeProfileSource()
    private val tokenDrops = mutableListOf<String?>()
    private val gate = AccountGate(profile) { tokenDrops += profile.profile.value?.subject }
    private val favoriteDao = FakeFavoriteDao()
    private val favoriteRemote = FakeFavoriteRemote()
    private val gameDao = FakeQuizGameSyncDao()
    private val gameRemote = FakeGameRemote()
    private var now = 1_000L

    private fun TestScope.favorites() = DefaultFavoriteRepository(
        favoriteDao = favoriteDao,
        remote = favoriteRemote,
        profileSource = profile,
        taxonMetadataResolver = TaxonMetadataResolver(EmptyQuizLocalDataSource()),
        deviceLanguage = DeviceLanguage { listOf("fr-FR") },
        appScope = this,
        timeProvider = TimeProvider { now++ },
        accountGate = gate,
    )

    private fun TestScope.games() = DefaultGameSync(gameDao, gameRemote, gate, appScope = this)

    @Test
    fun aSwitchWithFavoritesAndGamesWaitingDropsTheTokenOnceAndSendsNothingOfTheFirstAccount() = runTest {
        val favorites = favorites()
        val games = games()
        // The first account goes offline with a favorite and a game that wait.
        profile.signIn(FIRST)
        favoriteRemote.outcomes["q1"] = LikeOutcome.RETRY
        gameRemote.outcomes["g1"] = RecordOutcome.UNREACHABLE
        favorites.toggle(quiz("q1"))
        advanceUntilIdle()
        gameDao.add(completedRow("g1", owner = FIRST))
        games.sync()
        assertEquals(listOf<String?>(FIRST), tokenDrops)
        favoriteRemote.outcomes.clear()
        favoriteRemote.calls.clear()
        gameRemote.outcomes.clear()
        gameRemote.recorded.clear()
        // Every request that follows must leave after the token of the account that left was dropped.
        val tokenIsOfTheCurrentAccount = { assertEquals(profile.profile.value?.subject, tokenDrops.last()) }
        favoriteRemote.beforeCall = tokenIsOfTheCurrentAccount
        gameRemote.beforeRecord = { tokenIsOfTheCurrentAccount() }
        gameRemote.beforeHistory = tokenIsOfTheCurrentAccount

        profile.signIn(SECOND)
        favorites.sync()
        games.sync()

        // One drop for the switch: the second feature to notice it does not drop the token again.
        assertEquals(listOf<String?>(FIRST, SECOND), tokenDrops)
        assertTrue(favoriteRemote.calls.none { it.startsWith("like:") })
        assertEquals(emptyList(), gameRemote.recordedIds)
        assertEquals(FIRST, favoriteDao.ops.getValue("q1").subject)
        assertEquals(FIRST, gameDao.rows.getValue("g1").ownerSubject)
        assertEquals(QuizGameSyncStatus.PENDING, gameDao.syncStatusOf("g1"))

        profile.signIn(FIRST)
        games.sync()
        favorites.sync()

        assertEquals(listOf<String?>(FIRST, SECOND, FIRST), tokenDrops)
        assertEquals(listOf("like:q1"), favoriteRemote.calls.filter { it.startsWith("like:") })
        assertEquals(listOf("g1"), gameRemote.recordedIds)
        assertTrue(favoriteDao.ops.isEmpty())
        assertEquals(QuizGameSyncStatus.SENT, gameDao.syncStatusOf("g1"))
    }
}
