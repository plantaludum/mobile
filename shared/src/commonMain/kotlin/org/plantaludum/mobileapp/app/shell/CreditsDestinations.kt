package org.plantaludum.mobileapp.app.shell

import androidx.compose.foundation.layout.PaddingValues
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import org.plantaludum.mobileapp.features.credits.presentation.acknowledgements.AcknowledgementsScreenRoot
import org.plantaludum.mobileapp.features.credits.presentation.credits.CreditsScreenRoot
import org.plantaludum.mobileapp.features.credits.presentation.libraries.LibrariesScreenRoot
import org.plantaludum.mobileapp.features.credits.presentation.`library-detail`.LibraryDetailScreenRoot
import org.plantaludum.mobileapp.features.credits.presentation.`photo-credits`.PhotoCreditsScreenRoot

/**
 * The Credits screen and its pages. Back returns from a page to the Credits screen, and from
 * the detail of a library to the Libraries page.
 */
internal fun NavGraphBuilder.creditsDestinations(navigation: NavController, contentPadding: PaddingValues) {
    composable<CreditsRoute>(typeMap = RouteArgumentTypes) {
        CreditsScreenRoot(
            contentPadding = contentPadding,
            onBack = { navigation.popBackStack() },
            onOpenPhotoCredits = { navigation.navigate(PhotoCreditsRoute) { launchSingleTop = true } },
            onOpenLibraries = { navigation.navigate(LibrariesRoute) { launchSingleTop = true } },
            onOpenAcknowledgements = { navigation.navigate(AcknowledgementsRoute) { launchSingleTop = true } },
        )
    }
    composable<PhotoCreditsRoute>(typeMap = RouteArgumentTypes) {
        PhotoCreditsScreenRoot(contentPadding = contentPadding, onBack = { navigation.popBackStack() })
    }
    composable<LibrariesRoute>(typeMap = RouteArgumentTypes) {
        LibrariesScreenRoot(
            contentPadding = contentPadding,
            onBack = { navigation.popBackStack() },
            onOpenLibrary = { id -> navigation.navigate(LibraryRoute(id)) { launchSingleTop = true } },
        )
    }
    composable<LibraryRoute>(typeMap = RouteArgumentTypes) { entry ->
        LibraryDetailScreenRoot(
            libraryId = entry.toRoute<LibraryRoute>().id,
            contentPadding = contentPadding,
            onBack = { navigation.popBackStack() },
        )
    }
    composable<AcknowledgementsRoute>(typeMap = RouteArgumentTypes) {
        AcknowledgementsScreenRoot(contentPadding = contentPadding, onBack = { navigation.popBackStack() })
    }
}
