package org.plantaludum.mobileapp.app

import kotlinx.serialization.Serializable

sealed interface Route {

    @Serializable
    data object OnboardingGraph: Route

    @Serializable
    data object Welcome: Route

    /** App shell hosting the bottom-nav tabs. Reachable signed in or as an anonymous visitor. */
    @Serializable
    data object Main: Route
}
