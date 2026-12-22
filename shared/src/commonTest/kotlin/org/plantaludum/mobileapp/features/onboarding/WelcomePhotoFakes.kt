package org.plantaludum.mobileapp.features.onboarding

import org.plantaludum.api.sdk.model.MediaDtoOut
import org.plantaludum.mobileapp.core.domain.DataError
import org.plantaludum.mobileapp.core.domain.Result
import org.plantaludum.mobileapp.features.onboarding.data.cache.CachedWelcomePhotos
import org.plantaludum.mobileapp.features.onboarding.data.cache.WelcomePhotoCache
import org.plantaludum.mobileapp.features.onboarding.data.network.WelcomePhotoDataSource
import org.plantaludum.mobileapp.features.onboarding.domain.WelcomePhoto

fun media(index: Int) = MediaDtoOut(
    url = "https://example.org/$index.jpg",
    type = "STILL_IMAGE",
    attributionText = "Author $index — CC_BY",
    licenseType = "CC_BY",
    allowsReuse = true,
)

fun welcomePhoto(index: Int) = WelcomePhoto(
    url = "https://example.org/$index.jpg",
    attributionText = "Author $index — CC_BY",
    licenseType = "CC_BY",
)

class FakeWelcomePhotoDataSource(
    var answer: Result<List<MediaDtoOut>, DataError.Remote> = Result.Success(List(8) { media(it) }),
) : WelcomePhotoDataSource {
    val requestedCounts = mutableListOf<Int>()

    override suspend fun getRandomPhotos(count: Int): Result<List<MediaDtoOut>, DataError.Remote> {
        requestedCounts += count
        return answer
    }
}

class InMemoryWelcomePhotoCache(var kept: CachedWelcomePhotos? = null) : WelcomePhotoCache {
    override suspend fun read(): CachedWelcomePhotos? = kept

    override suspend fun write(photos: List<WelcomePhoto>, fetchedAtMillis: Long) {
        kept = CachedWelcomePhotos(photos, fetchedAtMillis)
    }
}
