package org.plantaludum.mobileapp.core.domain

enum class DevicePlatform { Android, Ios }

/** [systemVersion] and [model] are what the system states, and can be blank. */
data class Device(
    val platform: DevicePlatform,
    val systemVersion: String,
    val model: String,
)

/** The device the app runs on. Each platform reads its own. */
fun interface DeviceInfo {
    fun device(): Device
}
