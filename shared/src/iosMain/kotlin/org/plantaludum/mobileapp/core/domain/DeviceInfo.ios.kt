package org.plantaludum.mobileapp.core.domain

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.alloc
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.toKString
import platform.UIKit.UIDevice
import platform.posix.uname
import platform.posix.utsname

/**
 * The model is the machine identifier, such as `iPhone15,2`: `UIDevice.model` only says "iPhone".
 * A simulator states the architecture of its host instead.
 */
@OptIn(ExperimentalForeignApi::class)
fun installedDeviceInfo() = DeviceInfo {
    Device(
        platform = DevicePlatform.Ios,
        systemVersion = UIDevice.currentDevice.systemVersion,
        model = memScoped {
            val system = alloc<utsname>()
            if (uname(system.ptr) == 0) system.machine.toKString() else ""
        },
    )
}
