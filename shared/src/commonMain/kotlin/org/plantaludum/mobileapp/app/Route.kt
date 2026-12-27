package org.plantaludum.mobileapp.app

import kotlinx.serialization.Serializable

sealed interface Route {

    @Serializable
    data object OnboardingGraph: Route

    @Serializable
    data object Welcome: Route

    /**
     * App shell hosting the bottom-nav tabs. Reachable signed in or as a guest.
     *
     * [opensProfile] is set when the shell is rebuilt after a sign-in from the guest profile or from
     * the settings of a guest: the shell then opens on the Profile tab.
     */
    @Serializable
    data class Main(val opensProfile: Boolean = false): Route
}
