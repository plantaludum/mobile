package org.plantaludum.mobileapp.core.network

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow

/** What a screen or a sync needs from [ConnectionMonitor] to try again by itself. */
interface ConnectionRestored {
    /** One event each time the app becomes online after it was device offline or service unreachable. */
    val restored: Flow<Unit>
}

/** For a preview or a test that has no connection to restore. */
object NoConnectionRestored : ConnectionRestored {
    override val restored: Flow<Unit> = emptyFlow()
}
