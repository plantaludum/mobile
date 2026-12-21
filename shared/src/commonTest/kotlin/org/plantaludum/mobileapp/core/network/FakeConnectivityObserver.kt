package org.plantaludum.mobileapp.core.network

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow

/**
 * A network that a test turns on and off. It goes through the same rule as the platform
 * observers, and repeats a state when asked, as a platform does.
 */
internal class FakeConnectivityObserver : ConnectivityObserver {
    private val isOnline = MutableSharedFlow<Boolean>(extraBufferCapacity = 64)

    override val networkBack: Flow<Unit> = isOnline.networkBack()

    fun setOnline(online: Boolean) {
        check(isOnline.tryEmit(online))
    }
}
