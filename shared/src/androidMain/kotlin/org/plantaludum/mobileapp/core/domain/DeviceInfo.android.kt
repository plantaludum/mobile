package org.plantaludum.mobileapp.core.domain

import android.os.Build

/** The model is the manufacturer and the model name, such as `Google Pixel 9`. */
fun installedDeviceInfo() = DeviceInfo {
    Device(
        platform = DevicePlatform.Android,
        systemVersion = Build.VERSION.RELEASE.orEmpty(),
        model = listOf(Build.MANUFACTURER.orEmpty(), Build.MODEL.orEmpty()).filter { it.isNotBlank() }.joinToString(" "),
    )
}
