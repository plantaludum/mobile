package org.plantaludum.mobileapp.app.shell

import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavController
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.toRoute
import org.jetbrains.compose.resources.stringResource

/** Switches to a top-level tab, preserving each tab's own back stack and state. */
fun NavController.navigateToTab(route: Any) = navigate(route) {
    popUpTo(graph.findStartDestination().id) { saveState = true }
    launchSingleTop = true
    restoreState = true
}

/** Bottom navigation bar driving the shell's nested [navController]. */
@Composable
fun AppNavigationBar(
    navController: NavController,
    modifier: Modifier = Modifier,
) {
    val currentDestination by navController.currentBackStackEntryAsState()
    val detailTab = currentDestination
        ?.takeIf { it.destination.hasRoute(QuizDetailRoute::class) }
        ?.toRoute<QuizDetailRoute>()
        ?.origin
        ?.selectedTab()
    NavigationBar(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        TopLevelDestination.entries.forEach { dest ->
            val hierarchy = currentDestination?.destination?.hierarchy
            // Screens pushed from Explore keep Explore selected. SpeciesSelectRoute is the species
            // screen of the creation form, not the "Species" tab (SpeciesRoute).
            val selected = if (detailTab != null) dest == detailTab else hierarchy?.any {
                it.hasRoute(dest.route::class) ||
                    (dest == TopLevelDestination.Explore && EXPLORE_PUSHED_ROUTES.any { route -> it.hasRoute(route) })
            } == true
            val label = stringResource(dest.labelRes)
            NavigationBarItem(
                selected = selected,
                onClick = { navController.navigateToTab(dest.route) },
                icon = { Icon(imageVector = dest.icon, contentDescription = label) },
                label = { Text(text = label) },
            )
        }
    }
}

private val EXPLORE_PUSHED_ROUTES = listOf(FavoritesRoute::class, CreateQuizRoute::class, SpeciesSelectRoute::class)
