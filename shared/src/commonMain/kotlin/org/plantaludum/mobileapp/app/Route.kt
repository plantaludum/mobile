package org.plantaludum.mobileapp.app

import kotlinx.serialization.Serializable

sealed interface Route {

    @Serializable
    data object OnboardingGraph: Route

    @Serializable
    data object Welcome: Route
}
