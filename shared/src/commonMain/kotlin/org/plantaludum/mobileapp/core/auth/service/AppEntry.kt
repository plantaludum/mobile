package org.plantaludum.mobileapp.core.auth.service

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import org.plantaludum.mobileapp.core.auth.model.SessionState

/** Where the app opens. */
enum class AppEntryPoint {
    /** The stored session or the guest choice is not known yet: neither screen may be shown. */
    Loading,
    Welcome,
    Main,
}

/**
 * Decides the first screen from the session and the guest choice. The choice is forgotten at
 * every sign-in, so a session that ends, at launch or later, leads to the Welcome screen
 * without a rule of its own.
 */
class AppEntry(session: SessionRepository, guestChoice: GuestChoiceStore) {
    val entryPoint: Flow<AppEntryPoint> = combine(session.state, guestChoice.remembered) { state, remembered ->
        when (state) {
            SessionState.Loading -> AppEntryPoint.Loading
            is SessionState.Authenticated -> AppEntryPoint.Main
            SessionState.Unauthenticated -> if (remembered) AppEntryPoint.Main else AppEntryPoint.Welcome
        }
    }.distinctUntilChanged()
}
