package org.plantaludum.mobileapp.integration.harness

import coil3.ImageLoader
import coil3.SingletonImageLoader
import coil3.annotation.DelicateCoilApi
import coil3.request.ErrorResult
import coil3.test.FakeImage
import coil3.test.FakeImageLoaderEngine

/**
 * Replaces the image loader of the process, the one the production composables use, so that no
 * image request reaches the network. Every URL loads a blank image, except [failing] ones.
 */
@OptIn(DelicateCoilApi::class)
internal class TestImages(failing: Set<String>) : AutoCloseable {
    init {
        val engine = FakeImageLoaderEngine.Builder()
            .intercept(
                predicate = { data -> data.toString() in failing },
                interceptor = { chain -> ErrorResult(image = null, request = chain.request, throwable = IllegalStateException("scripted image failure")) },
            )
            .default(FakeImage())
            .build()
        SingletonImageLoader.setUnsafe { context -> ImageLoader.Builder(context).components { add(engine) }.build() }
    }

    override fun close() = SingletonImageLoader.reset()
}
