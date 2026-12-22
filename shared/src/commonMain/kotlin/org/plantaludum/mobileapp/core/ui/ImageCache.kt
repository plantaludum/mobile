package org.plantaludum.mobileapp.core.ui

import coil3.PlatformContext
import coil3.SingletonImageLoader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.withContext

/** The photos the app keeps on the device, in memory and on disk. */
fun interface ImageCache {
    suspend fun clear()
}

class CoilImageCache(private val context: PlatformContext) : ImageCache {
    override suspend fun clear() {
        val loader = SingletonImageLoader.get(context)
        loader.memoryCache?.clear()
        withContext(Dispatchers.IO) { loader.diskCache?.clear() }
    }
}
