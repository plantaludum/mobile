package org.plantaludum.mobileapp.core.auth.service

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableStateFlow
import okio.IOException

/** In-memory choice. [failing] makes every write throw, as a full or broken storage does. */
class FakeGuestChoiceStore(initial: Boolean = false) : GuestChoiceStore {
    override val remembered = MutableStateFlow(initial)
    var failing = false
    var rememberCalls = 0

    /** When set, [remember] waits for it, so that a test can look at the state before the write ends. */
    var rememberGate: CompletableDeferred<Unit>? = null

    override suspend fun remember() {
        rememberCalls++
        rememberGate?.await()
        if (failing) throw IOException("storage full")
        remembered.value = true
    }

    /** Called when [forget] starts, so that a test can read what was published before it. */
    var onForget: () -> Unit = {}

    override suspend fun forget() {
        onForget()
        if (failing) throw IOException("storage full")
        remembered.value = false
    }
}
