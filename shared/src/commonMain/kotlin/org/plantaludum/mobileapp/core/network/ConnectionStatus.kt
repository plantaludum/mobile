package org.plantaludum.mobileapp.core.network

/** Whether the app can reach Plantaludum, and when it cannot, on which side the cause is. */
enum class ConnectionStatus {
    Online,

    /** The device has no network. */
    DeviceOffline,

    /** The device has a network and the last connection check failed. */
    ServiceUnreachable,
}
