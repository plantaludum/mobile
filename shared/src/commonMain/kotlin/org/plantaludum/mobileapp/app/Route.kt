package org.plantaludum.mobileapp.app

import kotlinx.serialization.Serializable

sealed interface Route {

    @Serializable
    data object OnboardingGraph: Route

    @Serializable
    data object Welcome: Route

    /** Temporary authenticated landing screen. */
    @Serializable
    data object DebugProfile: Route
}
