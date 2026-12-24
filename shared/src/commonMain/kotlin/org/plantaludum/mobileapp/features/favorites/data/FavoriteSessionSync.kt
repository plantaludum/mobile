package org.plantaludum.mobileapp.features.favorites.data

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import org.plantaludum.mobileapp.core.auth.service.ProfileSource
import org.plantaludum.mobileapp.core.network.ConnectionRestored
import org.plantaludum.mobileapp.features.favorites.domain.FavoriteRepository

/**
 * Starts a favorites sync each time the signed-in account changes (sign-in, sign-out, switch)
 * and each time the connection is restored, so that a queue filled offline is sent without any
 * other trigger. The other triggers are the app returning to the foreground, each toggle and the
 * favorites screen.
 */
class FavoriteSessionSync(
    profileSource: ProfileSource,
    connection: ConnectionRestored,
    favoriteRepository: FavoriteRepository,
    scope: CoroutineScope,
) {
    init {
        scope.launch {
            profileSource.profile
                .map { it?.subject }
                .distinctUntilChanged()
                .collect { favoriteRepository.sync() }
        }
        scope.launch { connection.restored.collect { favoriteRepository.sync() } }
    }
}
