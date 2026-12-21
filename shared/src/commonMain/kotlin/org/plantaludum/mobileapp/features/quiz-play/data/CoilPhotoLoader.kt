package org.plantaludum.mobileapp.features.`quiz-play`.data

import coil3.ImageLoader
import coil3.PlatformContext
import coil3.SingletonImageLoader
import coil3.annotation.ExperimentalCoilApi
import coil3.decode.BlackholeDecoder
import coil3.request.CachePolicy
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import kotlinx.coroutines.withTimeoutOrNull
import org.plantaludum.mobileapp.features.explore.domain.displayImageUrl
import org.plantaludum.mobileapp.features.`quiz-play`.domain.PHOTO_LOAD_TIMEOUT
import org.plantaludum.mobileapp.features.`quiz-play`.domain.PhotoLoader
import org.plantaludum.mobileapp.features.`quiz-play`.domain.PlantPhoto

/**
 * Loads a photo into the disk cache of the image loader that the screens use, under the URL that
 * they display, so that a question then finds its photo without the network.
 *
 * [imageLoader] is read at each load and not when this class is created: the app sets its image
 * loader when the UI starts, and asking for it earlier would create a default one in its place.
 */
class CoilPhotoLoader(
    private val context: PlatformContext,
    private val imageLoader: () -> ImageLoader = { SingletonImageLoader.get(context) },
) : PhotoLoader {

    @OptIn(ExperimentalCoilApi::class)
    override suspend fun load(photo: PlantPhoto): Boolean {
        val request = ImageRequest.Builder(context)
            .data(displayImageUrl(photo.url))
            // Only the file is wanted: decoding it would cost memory for a photo that may never be shown.
            .memoryCachePolicy(CachePolicy.DISABLED)
            .decoderFactory(BlackholeDecoder.Factory())
            .build()
        return withTimeoutOrNull(PHOTO_LOAD_TIMEOUT) { imageLoader().execute(request) is SuccessResult } ?: false
    }
}
