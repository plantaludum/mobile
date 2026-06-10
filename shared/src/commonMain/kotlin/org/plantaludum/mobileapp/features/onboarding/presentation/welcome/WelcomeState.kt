package org.plantaludum.mobileapp.features.onboarding.presentation.welcome

import org.plantaludum.mobileapp.features.onboarding.domain.Plant

data class WelcomeState(
    val backgroundPlants: List<Plant> = emptyList()
)
