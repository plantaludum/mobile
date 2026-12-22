package org.plantaludum.mobileapp.features.onboarding.data.repository

import org.plantaludum.mobileapp.core.domain.DataError
import org.plantaludum.mobileapp.core.domain.Result
import org.plantaludum.mobileapp.core.domain.TimeProvider
import org.plantaludum.mobileapp.features.onboarding.data.cache.WelcomePhotoCache
import org.plantaludum.mobileapp.features.onboarding.data.mappers.toWelcomePhoto
import org.plantaludum.mobileapp.features.onboarding.data.network.WelcomePhotoDataSource
import org.plantaludum.mobileapp.features.onboarding.domain.WELCOME_PHOTO_COUNT
import org.plantaludum.mobileapp.features.onboarding.domain.WelcomePhoto
import org.plantaludum.mobileapp.features.onboarding.domain.WelcomePhotoRepository

class DefaultWelcomePhotoRepository(
    private val remote: WelcomePhotoDataSource,
    private val cache: WelcomePhotoCache,
    private val timeProvider: TimeProvider,
) : WelcomePhotoRepository {

    override suspend fun getPhotos(): Result<List<WelcomePhoto>, DataError.Remote> {
        val kept = cache.read()
        val now = timeProvider.nowMillis()
        // A draw dated in the future (the clock was set back) counts as expired.
        if (kept != null && now - kept.fetchedAtMillis in 0 until FRESHNESS_MILLIS) return Result.Success(kept.photos)

        return when (val drawn = remote.getRandomPhotos(WELCOME_PHOTO_COUNT)) {
            is Result.Success -> {
                val photos = drawn.data.map { it.toWelcomePhoto() }
                cache.write(photos, now)
                Result.Success(photos)
            }
            is Result.Error -> kept?.let { Result.Success(it.photos) } ?: drawn
        }
    }

    companion object {
        const val FRESHNESS_MILLIS = 24L * 60 * 60 * 1000
    }
}
