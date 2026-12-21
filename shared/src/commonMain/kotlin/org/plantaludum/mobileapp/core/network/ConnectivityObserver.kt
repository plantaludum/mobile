package org.plantaludum.mobileapp.core.network

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

/**
 * Tells when the network comes back, so that work that waited for it can be tried again. It is
 * only a trigger: it does not say whether a request will succeed, and no screen reads it.
 */
interface ConnectivityObserver {
    /** One event each time the device has a network again after it had none. */
    val networkBack: Flow<Unit>
}

/**
 * One event for each change from offline to online of this flow of "the device has a network".
 * A first value gives no event, because nothing waited for the network before the observation
 * started, and a repeated value gives none either.
 */
internal fun Flow<Boolean>.networkBack(): Flow<Unit> = flow {
    var wasOnline: Boolean? = null
    collect { isOnline ->
        if (isOnline && wasOnline == false) emit(Unit)
        wasOnline = isOnline
    }
}
