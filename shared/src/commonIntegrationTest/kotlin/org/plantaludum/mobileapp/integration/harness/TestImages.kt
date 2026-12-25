package org.plantaludum.mobileapp.integration.harness

import coil3.ImageLoader
import coil3.SingletonImageLoader
import coil3.annotation.DelicateCoilApi
import coil3.network.httpHeaders
import coil3.request.ErrorResult
import coil3.svg.SvgDecoder
import coil3.test.FakeImage
import coil3.test.FakeImageLoaderEngine
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

/** One image request of the app: its address and the names of the HTTP headers it would send. */
internal data class ImageRequested(val url: String, val headers: Set<String>)

/**
 * Replaces the image loader of the process, the one the production composables use, so that no
 * image request reaches the network. Every URL loads a blank image, except [failing] ones.
 * [requested] lists the requests in the order they were made.
 */
@OptIn(DelicateCoilApi::class)
internal class TestImages(failing: Set<String>) : AutoCloseable {
    private val requests = MutableStateFlow<List<ImageRequested>>(emptyList())

    val requested: List<ImageRequested> get() = requests.value

    init {
        val engine = FakeImageLoaderEngine.Builder()
            .addInterceptor { chain ->
                val request = chain.request
                requests.update { it + ImageRequested(request.data.toString(), request.httpHeaders.asMap().keys) }
                null
            }
            .intercept(
                predicate = { data -> data.toString() in failing },
                interceptor = { chain -> ErrorResult(image = null, request = chain.request, throwable = IllegalStateException("scripted image failure")) },
            )
            .default(FakeImage())
            .build()
        SingletonImageLoader.setUnsafe { context ->
            ImageLoader.Builder(context).components {
                add(engine)
                add(SvgDecoder.Factory())
            }.build()
        }
    }

    override fun close() = SingletonImageLoader.reset()
}
