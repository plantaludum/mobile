package org.plantaludum.mobileapp.core.network

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow

/**
 * A network that a test turns on and off. A collector first gets the last state set, as it gets
 * the current state from a platform, and a state set twice is emitted twice, as a platform does.
 */
internal class FakeConnectivityObserver(online: Boolean? = null) : ConnectivityObserver {
    private val states = MutableSharedFlow<Boolean>(replay = 1, extraBufferCapacity = 64)

    override val isOnline: Flow<Boolean> = states

    init {
        online?.let(::setOnline)
    }

    fun setOnline(online: Boolean) {
        check(states.tryEmit(online))
    }
}
