package org.plantaludum.mobileapp.features.`quiz-play`.data

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import org.plantaludum.mobileapp.core.auth.service.ProfileSource
import org.plantaludum.mobileapp.core.network.ConnectivityObserver
import org.plantaludum.mobileapp.features.`quiz-play`.domain.GameSync

/**
 * Asks for a sync of the games each time the signed-in account changes (sign-in, sign-out,
 * switch) and each time the network comes back. The two other triggers are the app returning to
 * the foreground, in `AppShell`, and the end of a game, in the game screen.
 */
class GameSyncTriggers(
    profileSource: ProfileSource,
    connectivity: ConnectivityObserver,
    gameSync: GameSync,
    scope: CoroutineScope,
) {
    init {
        scope.launch {
            profileSource.profile
                .map { it?.subject }
                .distinctUntilChanged()
                .collect { gameSync.requestSync() }
        }
        scope.launch { connectivity.networkBack.collect { gameSync.requestSync() } }
    }
}
