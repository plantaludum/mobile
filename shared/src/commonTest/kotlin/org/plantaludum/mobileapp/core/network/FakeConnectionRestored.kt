package org.plantaludum.mobileapp.core.network

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow

/** A connection that a test restores when it wants. */
internal class FakeConnectionRestored : ConnectionRestored {
    private val events = MutableSharedFlow<Unit>(extraBufferCapacity = 16)

    override val restored: Flow<Unit> = events

    fun restore() {
        check(events.tryEmit(Unit))
    }
}
