package org.plantaludum.mobileapp.core.data

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import org.plantaludum.mobileapp.core.auth.service.ProfileSource
import org.plantaludum.mobileapp.core.database.profile.AccountProfileDao

/**
 * The address of the avatar of the account signed in now, for the screens outside the profile
 * feature. Null for a guest and while no address is kept for the account. It follows a change of
 * account and never gives the address of another one.
 */
fun interface AccountAvatarSource {
    fun observe(): Flow<String?>
}

/** Reads the address from the `account_profile` row of the signed-in subject. */
class StoredAccountAvatarSource(
    private val profileSource: ProfileSource,
    private val dao: AccountProfileDao,
) : AccountAvatarSource {

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun observe(): Flow<String?> = profileSource.profile
        .map { it?.subject }
        .distinctUntilChanged()
        .flatMapLatest { subject -> if (subject == null) flowOf(null) else dao.observeAvatarUrl(subject) }
        .distinctUntilChanged()
}
