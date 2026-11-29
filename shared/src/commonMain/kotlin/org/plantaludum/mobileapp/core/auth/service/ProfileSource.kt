package org.plantaludum.mobileapp.core.auth.service

import kotlinx.coroutines.flow.StateFlow
import org.plantaludum.mobileapp.core.auth.model.UserProfile

/** Read-only view of the signed-in user, for presentation code that only displays it. */
interface ProfileSource {
    val profile: StateFlow<UserProfile?>
}
