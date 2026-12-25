package org.plantaludum.mobileapp.core.ui

import coil3.ImageLoader
import coil3.PlatformContext
import coil3.disk.DiskCache
import coil3.network.ktor3.KtorNetworkFetcherFactory
import coil3.svg.SvgDecoder
import okio.Path

// Per-platform cache directory for the 256 MB image disk cache.
expect fun imageCacheDir(context: PlatformContext): Path

/**
 * Singleton [ImageLoader] with an enlarged (256 MB) disk cache so already-seen taxon images stay
 * available offline. The Ktor fetcher is added explicitly so network loading works regardless of
 * per-platform auto-registration. The SVG decoder reads the account avatars; it only takes the
 * images whose content is SVG, so the other formats keep their decoder.
 */
fun createImageLoader(context: PlatformContext): ImageLoader =
    ImageLoader.Builder(context)
        .components {
            add(KtorNetworkFetcherFactory())
            add(SvgDecoder.Factory())
        }
        .diskCache {
            DiskCache.Builder()
                .directory(imageCacheDir(context))
                .maxSizeBytes(256L * 1024 * 1024)
                .build()
        }
        .build()
