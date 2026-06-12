package org.plantaludum.mobileapp.features.`debug-profile`.presentation

import org.plantaludum.mobileapp.core.auth.model.UserProfile

data class DebugProfileState(
    val profile: UserProfile? = null,
    val isCallingApi: Boolean = false,
    val apiResult: String? = null,
    val apiError: String? = null,
)