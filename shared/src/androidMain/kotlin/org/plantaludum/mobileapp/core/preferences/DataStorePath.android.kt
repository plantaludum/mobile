package org.plantaludum.mobileapp.core.preferences

import android.content.Context
import org.koin.mp.KoinPlatform

actual fun dataStorePath(): String =
    KoinPlatform.getKoin().get<Context>().filesDir.resolve("plantaludum.preferences_pb").absolutePath
