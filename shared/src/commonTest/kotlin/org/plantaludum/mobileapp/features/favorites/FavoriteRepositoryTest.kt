package org.plantaludum.mobileapp.features.favorites

import org.plantaludum.mobileapp.core.analytics.AnalyticsCall
import org.plantaludum.mobileapp.core.analytics.AnalyticsEvent
import org.plantaludum.mobileapp.core.analytics.RecordingAnalytics
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.plantaludum.mobileapp.core.auth.service.AccountGate
import org.plantaludum.mobileapp.core.database.favorite.FavoritePendingOpEntity
import org.plantaludum.mobileapp.core.database.favorite.FavoriteQuizEntity
import org.plantaludum.mobileapp.core.domain.DataError
import org.plantaludum.mobileapp.core.i18n.DeviceLanguage
import org.plantaludum.mobileapp.features.explore.data.local.QuizLocalDataSource
import org.plantaludum.mobileapp.features.explore.domain.TaxonMetadata
import org.plantaludum.api.sdk.model.ClassificationDtoOut
import org.plantaludum.api.sdk.model.QuizSpeciesDtoOut
import org.plantaludum.api.sdk.model.QuizTaxonDtoOut
import org.plantaludum.mobileapp.core.domain.Result
import org.plantaludum.mobileapp.features.favorites.data.local.likedAtOf
import org.plantaludum.mobileapp.core.domain.TimeProvider
import org.plantaludum.mobileapp.features.explore.data.network.QuizPageDto
import org.plantaludum.mobileapp.features.explore.data.repository.TaxonMetadataResolver
import org.plantaludum.mobileapp.features.favorites.data.network.LikeOutcome
import org.plantaludum.mobileapp.features.favorites.data.repository.DefaultFavoriteRepository
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

private const val USER = "user-1"
private const val OTHER = "user-2"

class FavoriteRepositoryTest {

    private val dao = FakeFavoriteDao()
    private val remote = FakeFavoriteRemote()
    private val profile = FakeProfileSource()
    private var now = 1_000L
    private var deviceTags = listOf("fr-FR")
    private var local: QuizLocalDataSource = EmptyQuizLocalDataSource()
    private val accountChanges = mutableListOf<String?>()
    private val analytics = RecordingAnalytics().apply { setEnabled(true) }

    private fun TestScope.repository() = DefaultFavoriteRepository(
        favoriteDao = dao,
        remote = remote,
        profileSource = profile,
        taxonMetadataResolver = TaxonMetadataResolver(local),
        deviceLanguage = DeviceLanguage { deviceTags },
        // The test scope itself, not backgroundScope: advanceUntilIdle() skips background tasks,
        // and the sync launched by a toggle must run before the assertions.
        appScope = this,
        timeProvider = TimeProvider { now++ },
        accountGate = AccountGate(profile) { accountChanges += profile.profile.value?.subject },
        analytics = analytics,
    )

    @Test
    fun anAnonymousToggleIsLocalOnly() = runTest {
        val repo = repository()

        repo.toggle(quiz("q1"))
        advanceUntilIdle()

        assertEquals(setOf("q1"), repo.favoriteIds.first())
        assertNull(dao.favorites.value.getValue("q1").ownerSubject)
        assertTrue(dao.ops.isEmpty())
        assertEquals(emptyList(), remote.calls)
    }

    @Test
    fun aSignedInToggleIsQueuedThenSent() = runTest {
        profile.signIn(USER)
        val repo = repository()

        repo.toggle(quiz("q1"))
        assertEquals(setOf("q1"), repo.favoriteIds.first())
        advanceUntilIdle()

        assertEquals(listOf("like:q1", "likes"), remote.calls.take(2))
        assertTrue(dao.ops.isEmpty())
    }

    @Test
    fun aDoubleTapKeepsOnlyTheLastAction() = runTest {
        profile.signIn(USER)
        remote.outcomes["q1"] = LikeOutcome.RETRY
        val repo = repository()

        repo.toggle(quiz("q1"))
        repo.toggle(quiz("q1"))

        assertEquals(listOf(false), dao.ops.values.map { it.liked })
        assertEquals(emptySet(), repo.favoriteIds.first())
    }

    @Test
    fun outcomesOfTheQueue() = runTest {
        profile.signIn(USER)
        listOf("done", "gone", "refused", "retry", "after").forEach {
            dao.upsertFavorite(FavoriteQuizEntity(it, "2026", USER))
        }
        dao.upsertPendingOp(FavoritePendingOpEntity("done", USER, true, 1))
        dao.upsertPendingOp(FavoritePendingOpEntity("gone", USER, true, 2))
        dao.upsertPendingOp(FavoritePendingOpEntity("refused", USER, true, 3))
        dao.upsertPendingOp(FavoritePendingOpEntity("retry", USER, true, 4))
        dao.upsertPendingOp(FavoritePendingOpEntity("after", USER, true, 5))
        remote.outcomes += mapOf("gone" to LikeOutcome.GONE, "refused" to LikeOutcome.REJECTED, "retry" to LikeOutcome.RETRY)

        repository().sync()

        assertEquals(listOf("like:done", "like:gone", "like:refused", "like:retry"), remote.calls)
        assertEquals(setOf("retry", "after"), dao.ops.keys)
        assertEquals(setOf("done", "retry", "after"), dao.favorites.value.keys)
        assertEquals(0, remote.likesCalls)
    }

    @Test
    fun aTogglePerformedDuringTheRequestIsNotLost() = runTest {
        profile.signIn(USER)
        dao.upsertFavorite(FavoriteQuizEntity("q1", "2026", USER))
        dao.upsertPendingOp(FavoritePendingOpEntity("q1", USER, true, 1))
        remote.beforeCall = {
            if (dao.ops["q1"]?.liked == true) dao.ops["q1"] = FavoritePendingOpEntity("q1", USER, false, 2)
        }

        repository().sync()

        // The newer unlike is not dropped by the answer to the older like: it is sent next.
        assertEquals(listOf("like:q1", "likes", "unlike:q1"), remote.calls)
        assertTrue(dao.ops.isEmpty())
    }

    @Test
    fun mergeAtSignInPushesAnonymousFavoritesAndAppliesTheServer() = runTest {
        val repo = repository()
        repo.toggle(quiz("anon-1"))
        // 1 s later, so that a millisecond fraction is compared with a whole second.
        now += 999
        repo.toggle(quiz("anon-2"))
        dao.upsertFavorite(FavoriteQuizEntity("removed-elsewhere", "2025", USER))
        remote.server["server-only"] = "2026-02-01T00:00:00"

        profile.signIn(USER)
        repo.sync()

        assertEquals(listOf("likes", "like:anon-1", "like:anon-2"), remote.calls)
        assertEquals(setOf("anon-1", "anon-2", "server-only"), dao.favorites.value.keys)
        assertTrue(dao.favorites.value.values.all { it.ownerSubject == USER })
        assertTrue(dao.ops.isEmpty())
    }

    @Test
    fun anotherAccountNeverReceivesTheFavoritesOfThePreviousOne() = runTest {
        profile.signIn(USER)
        val repo = repository()
        dao.upsertFavorite(FavoriteQuizEntity("from-a", "2026", USER))

        profile.signIn(OTHER)
        repo.sync()

        assertEquals(emptySet(), dao.favorites.value.keys)
        assertTrue(remote.calls.none { it.startsWith("like:") })
    }

    @Test
    fun aRemovalWhileAnonymousIsReplayedForItsAccount() = runTest {
        dao.upsertFavorite(FavoriteQuizEntity("q1", "2026", USER))
        val repo = repository()

        repo.toggle(quiz("q1"))
        advanceUntilIdle()
        assertEquals(listOf(FavoritePendingOpEntity("q1", USER, false, dao.ops.getValue("q1").queuedAt)), dao.ops.values.toList())
        assertEquals(emptyList(), remote.calls)

        profile.signIn(USER)
        repo.sync()
        assertEquals("unlike:q1", remote.calls.first())
        assertTrue(dao.ops.isEmpty())
    }

    @Test
    fun aPendingOperationSurvivesReconciliation() = runTest {
        profile.signIn(USER)
        remote.outcomes["q1"] = LikeOutcome.RETRY
        val repo = repository()
        repo.toggle(quiz("q1"))
        advanceUntilIdle()

        // The like is still queued when the session hydrates, so the empty server list cannot drop it.
        remote.outcomes["q1"] = LikeOutcome.RETRY
        repo.sync()
        assertEquals(setOf("q1"), dao.favorites.value.keys)
        assertEquals(0, remote.likesCalls)

        remote.outcomes.remove("q1")
        repo.sync()
        assertEquals(setOf("q1"), dao.favorites.value.keys)
        assertTrue(dao.ops.isEmpty())
    }

    @Test
    fun theServerLikesAreReadOncePerSessionAndRetriedAfterAFailure() = runTest {
        profile.signIn(USER)
        remote.likesError = DataError.Remote.NO_INTERNET
        val repo = repository()

        repo.sync()
        remote.likesError = null
        repo.sync()
        repo.sync()

        assertEquals(2, remote.likesCalls)
    }

    @Test
    fun theCachedTokenIsDroppedBeforeAnyRequestOfANewAccount() = runTest {
        val repo = repository()
        repo.sync()
        profile.signIn(USER)
        remote.beforeCall = { assertEquals(profile.profile.value?.subject, accountChanges.last()) }
        repo.sync()
        profile.signIn(OTHER)
        repo.sync()

        assertEquals(listOf(null, USER, OTHER), accountChanges)
    }

    @Test
    fun aSwitchOfAccountWithFavoritesWaitingSendsThemOnlyForTheirAccountAfterTheTokenIsDropped() = runTest {
        profile.signIn(USER)
        remote.outcomes["q1"] = LikeOutcome.RETRY
        val repo = repository()
        repo.toggle(quiz("q1"))
        advanceUntilIdle()
        assertEquals(setOf("q1"), dao.ops.keys)
        remote.outcomes.clear()
        remote.calls.clear()
        remote.beforeCall = { assertEquals(profile.profile.value?.subject, accountChanges.last()) }

        profile.signIn(OTHER)
        repo.sync()

        assertEquals(listOf<String?>(USER, OTHER), accountChanges)
        assertTrue(remote.calls.none { it.startsWith("like:") })
        assertEquals(USER, dao.ops.getValue("q1").subject)

        profile.signIn(USER)
        repo.sync()

        assertEquals(listOf<String?>(USER, OTHER, USER), accountChanges)
        assertEquals(listOf("like:q1"), remote.calls.filter { it.startsWith("like:") })
        assertTrue(dao.ops.isEmpty())
    }

    @Test
    fun offlineWithAnExpiredTokenEverythingStaysQueuedAndIsReplayedLater() = runTest {
        profile.signIn(USER)
        remote.outcomes += mapOf("q1" to LikeOutcome.RETRY, "q2" to LikeOutcome.RETRY)
        val repo = repository()
        repo.toggle(quiz("q1"))
        repo.toggle(quiz("q2"))
        advanceUntilIdle()
        assertEquals(setOf("q1", "q2"), dao.ops.keys)

        remote.outcomes.clear()
        repo.sync()

        assertTrue(dao.ops.isEmpty())
        assertEquals(setOf("q1", "q2"), dao.favorites.value.keys)
    }

    @Test
    fun snapshotsOnlyUpdateExistingFavoritesAndRenderTheCard() = runTest {
        val repo = repository()
        dao.upsertFavorite(FavoriteQuizEntity("q1", "2026", null))

        repo.rememberSnapshots(listOf(quiz("q1"), quiz("not-favorite")))

        assertEquals(setOf("q1"), dao.favorites.value.keys)
        val card = repo.observeFavoriteQuizzes().first().single()
        assertEquals(quiz("q1"), card)
    }

    @Test
    fun aFavoriteWithoutSnapshotIsNotRenderedLocally() = runTest {
        dao.upsertFavorite(FavoriteQuizEntity("q1", "2026", USER))
        assertEquals(emptyList(), repository().observeFavoriteQuizzes().first())
    }

    @Test
    fun theLikedPageStoresMissingFavoritesWithTheirSnapshot() = runTest {
        profile.signIn(USER)
        remote.page = Result.Success(QuizPageDto(listOf(quizDto("s1")), page = 0, size = 20, totalElements = 1, totalPages = 1))

        val page = repository().likedPage(0, 20)

        assertEquals(listOf("s1"), (page as Result.Success).data.quizzes.map { it.id })
        assertEquals("Quiz s1", dao.favorites.value.getValue("s1").name)
        assertEquals(USER, dao.favorites.value.getValue("s1").ownerSubject)
    }

    @Test
    fun theLikedPageRebuildsTheSnapshotInTheNewLanguage() = runTest {
        profile.signIn(USER)
        local = object : QuizLocalDataSource by EmptyQuizLocalDataSource() {
            override suspend fun getTaxons(taxonIds: List<String>) = listOf(
                TaxonMetadata("1", "Bellis perennis", "Gänseblümchen", "de", null, null, null, null, null, cachedAt = now),
            )
        }
        val species = QuizSpeciesDtoOut(
            taxonId = "1",
            observationIds = emptyList(),
            taxon = QuizTaxonDtoOut(
                id = "1",
                scientificName = "Bellis perennis",
                classification = ClassificationDtoOut(),
                vernacularName = "Pâquerette",
            ),
        )
        remote.page = Result.Success(
            QuizPageDto(listOf(quizDto("s1").copy(species = listOf(species))), page = 0, size = 20, totalElements = 1, totalPages = 1),
        )

        repository().likedPage(0, 20)

        val snapshot = repository().observeFavoriteQuizzes().first().single()
        assertEquals("Pâquerette", snapshot.species.single().vernacularName)
    }

    private suspend fun TestScope.vernacularNameOfTheLikedCard(cachedFor: String, tags: List<String>): String? {
        profile.signIn(USER)
        deviceTags = tags
        local = object : QuizLocalDataSource by EmptyQuizLocalDataSource() {
            override suspend fun getTaxons(taxonIds: List<String>) = listOf(
                TaxonMetadata("1", "Bellis perennis", "Cached name", cachedFor, null, null, null, null, null, cachedAt = now),
            )
        }
        val species = QuizSpeciesDtoOut(
            taxonId = "1",
            observationIds = emptyList(),
            taxon = QuizTaxonDtoOut(id = "1", scientificName = "Bellis perennis", classification = ClassificationDtoOut(), vernacularName = "Remote name"),
        )
        remote.page = Result.Success(
            QuizPageDto(listOf(quizDto("s1").copy(species = listOf(species))), page = 0, size = 20, totalElements = 1, totalPages = 1),
        )
        val page = repository().likedPage(0, 20) as Result.Success
        return page.data.quizzes.single().species.single().vernacularName
    }

    @Test
    fun aNameCachedForTheSameLanguagesInTheSameOrderIsKept() = runTest {
        assertEquals("Cached name", vernacularNameOfTheLikedCard(cachedFor = "fr,de", tags = listOf("fr-FR", "de-DE")))
    }

    @Test
    fun aNameCachedBeforeTheSecondLanguageChangedIsReplaced() = runTest {
        assertEquals("Remote name", vernacularNameOfTheLikedCard(cachedFor = "fr,de", tags = listOf("fr-FR", "it-IT")))
    }

    @Test
    fun aNameCachedForAnotherRegionOfTheSameLanguageIsKept() = runTest {
        assertEquals("Cached name", vernacularNameOfTheLikedCard(cachedFor = "fr", tags = listOf("fr-CH")))
    }

    @Test
    fun aNameCachedForASingleLanguageIsReplacedOnADeviceWithSeveral() = runTest {
        assertEquals("Remote name", vernacularNameOfTheLikedCard(cachedFor = "fr", tags = listOf("fr-FR", "de-DE")))
    }

    @Test
    fun likeTimesAreFixedWidthSoThatTheirTextOrderIsTheirTimeOrder() {
        assertEquals("2026-01-01T10:00:00.000Z", likedAtOf("2026-01-01T10:00:00"))
        assertEquals("2026-01-01T10:00:00.120Z", likedAtOf("2026-01-01T10:00:00.12"))
        assertEquals("2026-01-01T10:00:00.123Z", likedAtOf("2026-01-01T10:00:00.123456"))
        assertEquals("2026-01-01T09:00:00.000Z", likedAtOf("2026-01-01T10:00:00+01:00"))
        assertTrue(likedAtOf("2026-01-01T10:00:00") < likedAtOf("2026-01-01T10:00:00.001"))
    }

    @Test
    fun aForbiddenLikeKeepsTheFavoriteAndItsOperationForALaterAttempt() = runTest {
        profile.signIn(USER)
        remote.outcomes["q1"] = LikeOutcome.RETRY
        val repo = repository()

        repo.toggle(quiz("q1"))
        advanceUntilIdle()

        assertEquals(setOf("q1"), dao.favorites.value.keys)
        assertEquals(setOf("q1"), dao.ops.keys)
    }

    @Test
    fun aFavoriteAddedThenRemovedIsReportedOnceEachWhateverTheServerWrites() = runTest {
        profile.signIn(USER)
        val repo = repository()

        repo.toggle(quiz("q1"))
        advanceUntilIdle()
        repo.toggle(quiz("q1"))
        advanceUntilIdle()
        // The queue was sent and the likes of the server were read: none of it is an action of the user.
        repo.sync()

        assertTrue(remote.calls.isNotEmpty())
        assertEquals(
            listOf(AnalyticsEvent.FavoriteAdded("q1"), AnalyticsEvent.FavoriteRemoved("q1")),
            analytics.events,
        )
    }

    @Test
    fun theFavoriteOfAGuestIsReportedToo() = runTest {
        repository().toggle(quiz("q1"))
        advanceUntilIdle()

        assertEquals(listOf<AnalyticsEvent>(AnalyticsEvent.FavoriteAdded("q1")), analytics.events)
    }

    @Test
    fun aForgottenQuizLeavesTheDeviceWithItsPendingOperationAndNothingIsSent() = runTest {
        dao.upsertFavorite(FavoriteQuizEntity(quizId = "q1", likedAt = "2026-01-01T00:00:00.000Z", ownerSubject = USER))
        dao.upsertFavorite(FavoriteQuizEntity(quizId = "q2", likedAt = "2026-01-02T00:00:00.000Z", ownerSubject = USER))
        dao.upsertPendingOp(FavoritePendingOpEntity("q1", USER, true, 1))
        dao.upsertPendingOp(FavoritePendingOpEntity("q2", USER, true, 2))
        val repo = repository()

        repo.forget("q1")
        advanceUntilIdle()

        assertEquals(setOf("q2"), repo.favoriteIds.first())
        assertEquals(setOf("q2"), dao.ops.keys.toSet())
        assertEquals(emptyList(), remote.calls)
    }
}
