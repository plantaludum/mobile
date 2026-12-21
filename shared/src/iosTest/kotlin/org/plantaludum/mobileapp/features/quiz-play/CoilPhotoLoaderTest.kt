package org.plantaludum.mobileapp.features.`quiz-play`

import coil3.ImageLoader
import coil3.PlatformContext
import coil3.request.ErrorResult
import coil3.test.FakeImage
import coil3.test.FakeImageLoaderEngine
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runTest
import org.plantaludum.mobileapp.features.`quiz-play`.data.CoilPhotoLoader
import org.plantaludum.mobileapp.features.`quiz-play`.domain.PHOTO_LOAD_TIMEOUT
import org.plantaludum.mobileapp.features.`quiz-play`.domain.PlantPhoto
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

/** In `iosTest`, because an image loader needs an Android `Context` that the host tests do not have. */
@OptIn(ExperimentalCoroutinesApi::class)
class CoilPhotoLoaderTest {

    private val context = PlatformContext.INSTANCE
    private val original = "https://inaturalist-open-data.s3.amazonaws.com/photos/42/original.jpg"
    private val displayed = "https://inaturalist-open-data.s3.amazonaws.com/photos/42/large.jpg"
    private val photo = PlantPhoto(id = 42, url = original, attributionText = "Alex", licenseType = "CC_BY")

    private fun loader(engine: FakeImageLoaderEngine) =
        CoilPhotoLoader(context, imageLoader = { ImageLoader.Builder(context).components { add(engine) }.build() })

    @Test
    fun aPhotoIsLoadedUnderTheUrlThatTheScreenDisplays() = runTest {
        val requested = mutableListOf<Any>()
        val engine = FakeImageLoaderEngine.Builder()
            .addInterceptor { chain -> requested += chain.request.data; null }
            .intercept(displayed, FakeImage())
            .build()

        assertTrue(loader(engine).load(photo))
        assertEquals(listOf<Any>(displayed), requested)
    }

    @Test
    fun aPhotoThatCannotBeLoadedIsAFailure() = runTest {
        val engine = FakeImageLoaderEngine.Builder()
            .addInterceptor { chain -> ErrorResult(image = null, request = chain.request, throwable = IllegalStateException("no network")) }
            .build()

        assertFalse(loader(engine).load(photo))
    }

    @Test
    fun aPhotoNotLoadedAfterFifteenSecondsIsAFailure() = runTest {
        val engine = FakeImageLoaderEngine.Builder()
            .addInterceptor { awaitCancellation() }
            .build()

        assertFalse(loader(engine).load(photo))
        assertEquals(15.seconds, PHOTO_LOAD_TIMEOUT)
        assertEquals(PHOTO_LOAD_TIMEOUT.inWholeMilliseconds, currentTime)
    }

    @Test
    fun aPhotoLoadedJustBeforeTheLimitIsASuccess() = runTest {
        val engine = FakeImageLoaderEngine.Builder()
            .addInterceptor { delay(PHOTO_LOAD_TIMEOUT - 1.milliseconds); null }
            .intercept(displayed, FakeImage())
            .build()

        assertTrue(loader(engine).load(photo))
    }
}
