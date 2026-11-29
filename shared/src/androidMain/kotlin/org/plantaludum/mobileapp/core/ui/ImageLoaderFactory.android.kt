package org.plantaludum.mobileapp.core.ui

import coil3.PlatformContext
import okio.Path
import okio.Path.Companion.toOkioPath

// PlatformContext is an Android Context here.
actual fun imageCacheDir(context: PlatformContext): Path =
    context.cacheDir.resolve("image_cache").toOkioPath()
