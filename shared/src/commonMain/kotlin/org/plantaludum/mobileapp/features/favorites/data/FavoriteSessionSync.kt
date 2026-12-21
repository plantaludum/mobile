package org.plantaludum.mobileapp.features.favorites.data

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import org.plantaludum.mobileapp.core.auth.service.ProfileSource
import org.plantaludum.mobileapp.features.favorites.domain.FavoriteRepository

/**
 * Starts a favorites sync each time the signed-in account changes (sign-in, sign-out, switch).
 * The other triggers are the app returning to the foreground, each toggle and the favorites
 * screen; the return of the network is not one of them, so a queue filled offline is sent at the next one.
 */
class FavoriteSessionSync(
    profileSource: ProfileSource,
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
    }
}
