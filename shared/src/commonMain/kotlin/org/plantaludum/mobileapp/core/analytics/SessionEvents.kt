package org.plantaludum.mobileapp.core.analytics

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.getAndUpdate

/**
 * Where the session reports that someone entered or left. An entry is not sent at once: it
 * waits here, in memory only, until [ConsentController] knows that the person agreed and has
 * tied the device to the account. An entry that is never sent is lost with the process.
 */
class SessionEvents(private val analytics: Analytics) {

    /** [subject] is the account that entered, or null for a guest. */
    data class Entry(val event: AnalyticsEvent, val subject: String?)

    private val _entry = MutableStateFlow<Entry?>(null)
    val entry: StateFlow<Entry?> = _entry.asStateFlow()

    fun entered(event: AnalyticsEvent, subject: String?) {
        _entry.value = Entry(event, subject)
    }

    /** To call while the session is still open, so that the event belongs to the account. */
    fun signedOut() {
        _entry.value = null
        analytics.capture(AnalyticsEvent.LoggedOut)
    }

    internal fun take(): Entry? = _entry.getAndUpdate { null }

    internal fun drop() {
        _entry.value = null
    }
}
