package org.plantaludum.mobileapp.app

import kotlinx.serialization.Serializable

sealed interface Route {

    @Serializable
    data object OnboardingGraph: Route

    @Serializable
    data object Welcome: Route

    /** Authenticated app shell hosting the bottom-nav tabs. */
    @Serializable
    data object Main: Route
}
