package org.plantaludum.mobileapp.core.network

import kotlinx.coroutines.flow.Flow

/**
 * Tells whether the device has a network. It does not say whether a request will succeed:
 * [ConnectionMonitor] decides that, and it is the only reader.
 */
interface ConnectivityObserver {
    /**
     * Whether the device has a network. The first value is the state found when the collection
     * starts, and a platform may repeat a value.
     */
    val isOnline: Flow<Boolean>
}
