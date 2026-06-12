package org.plantaludum.mobileapp.features.onboarding.presentation.welcome

import org.plantaludum.mobileapp.features.onboarding.domain.Plant

data class WelcomeState(
    val backgroundPlants: List<Plant> = emptyList(),
    val isAuthenticating: Boolean = false,
    val isLoggedIn: Boolean = false,
    val errorMessage: String? = null,
)
