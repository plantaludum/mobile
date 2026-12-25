package org.plantaludum.mobileapp.features.profile.data

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import org.plantaludum.mobileapp.core.auth.service.ProfileSource
import org.plantaludum.mobileapp.features.profile.domain.AccountProfileRepository

/**
 * Asks for the profile of the account once each time a session starts: at a sign-in and at a
 * launch with a session. Without it the profile would be asked only by the profile screen, and a
 * user who never opens it would keep the initials as their avatar. A failure is left to the next
 * session start or to the profile screen; what is kept stays.
 */
class AccountProfileSessionRefresh(
    profileSource: ProfileSource,
    repository: AccountProfileRepository,
    scope: CoroutineScope,
) {
    init {
        scope.launch {
            profileSource.profile
                .map { it?.subject }
                .distinctUntilChanged()
                .filterNotNull()
                .collect { repository.refresh() }
        }
    }
}
