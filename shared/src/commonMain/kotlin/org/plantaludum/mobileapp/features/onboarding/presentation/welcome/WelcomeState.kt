package org.plantaludum.mobileapp.features.onboarding.presentation.welcome

import org.plantaludum.mobileapp.features.onboarding.domain.WelcomePhoto

data class WelcomeState(
    /** Empty while loading and when no photo could be loaded: the grid stays empty, nothing else changes. */
    val backgroundPhotos: List<WelcomePhoto> = emptyList(),
    val isAuthenticating: Boolean = false,
    val isLoggedIn: Boolean = false,
    /** Set once the guest choice is stored: the screen then opens the main area. */
    val enterAsGuest: Boolean = false,
)
