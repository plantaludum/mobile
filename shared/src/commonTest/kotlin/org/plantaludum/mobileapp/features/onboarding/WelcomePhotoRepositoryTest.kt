package org.plantaludum.mobileapp.features.onboarding

import kotlinx.coroutines.test.runTest
import org.plantaludum.mobileapp.core.domain.DataError
import org.plantaludum.mobileapp.core.domain.Result
import org.plantaludum.mobileapp.features.onboarding.data.cache.CachedWelcomePhotos
import org.plantaludum.mobileapp.features.onboarding.data.repository.DefaultWelcomePhotoRepository
import kotlin.test.Test
import kotlin.test.assertEquals

class WelcomePhotoRepositoryTest {

    private val now = 1_800_000_000_000L
    private val hour = 60 * 60 * 1000L
    private val oldDraw = List(8) { welcomePhoto(100 + it) }
    private val newDraw = List(8) { welcomePhoto(it) }

    private fun repository(remote: FakeWelcomePhotoDataSource, cache: InMemoryWelcomePhotoCache) =
        DefaultWelcomePhotoRepository(remote, cache) { now }

    @Test
    fun aDrawKeptTwoHoursAgoIsShownWithoutACall() = runTest {
        val remote = FakeWelcomePhotoDataSource()
        val cache = InMemoryWelcomePhotoCache(CachedWelcomePhotos(oldDraw, now - 2 * hour))

        assertEquals(Result.Success(oldDraw), repository(remote, cache).getPhotos())
        assertEquals(emptyList(), remote.requestedCounts)
    }

    @Test
    fun aDrawKeptTwentyFiveHoursAgoIsReplacedByANewOne() = runTest {
        val remote = FakeWelcomePhotoDataSource()
        val cache = InMemoryWelcomePhotoCache(CachedWelcomePhotos(oldDraw, now - 25 * hour))

        assertEquals(Result.Success(newDraw), repository(remote, cache).getPhotos())
        assertEquals(listOf(8), remote.requestedCounts)
        assertEquals(CachedWelcomePhotos(newDraw, now), cache.kept)
    }

    @Test
    fun anExpiredDrawIsStillShownWhenTheCallFails() = runTest {
        val remote = FakeWelcomePhotoDataSource(Result.Error(DataError.Remote.NO_INTERNET))
        val kept = CachedWelcomePhotos(oldDraw, now - 25 * hour)
        val cache = InMemoryWelcomePhotoCache(kept)

        assertEquals(Result.Success(oldDraw), repository(remote, cache).getPhotos())
        assertEquals(kept, cache.kept)
    }

    @Test
    fun withoutAKeptDrawAFailedCallGivesTheError() = runTest {
        val remote = FakeWelcomePhotoDataSource(Result.Error(DataError.Remote.TOO_MANY_REQUESTS))
        val cache = InMemoryWelcomePhotoCache()

        assertEquals(Result.Error(DataError.Remote.TOO_MANY_REQUESTS), repository(remote, cache).getPhotos())
        assertEquals(null, cache.kept)
    }

    @Test
    fun aDrawDatedInTheFutureCountsAsExpired() = runTest {
        val remote = FakeWelcomePhotoDataSource()
        val cache = InMemoryWelcomePhotoCache(CachedWelcomePhotos(oldDraw, now + hour))

        assertEquals(Result.Success(newDraw), repository(remote, cache).getPhotos())
        assertEquals(listOf(8), remote.requestedCounts)
    }
}
