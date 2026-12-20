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
import kotlin.reflect.KClass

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
    val detailOrigin = currentDestination
        ?.takeIf { it.destination.hasRoute(QuizDetailRoute::class) }
        ?.toRoute<QuizDetailRoute>()
        ?.origin
    val hierarchy = currentDestination?.destination?.hierarchy
    val selectedTab = selectedTab(detailOrigin) { route -> hierarchy?.any { it.hasRoute(route) } == true }
    NavigationBar(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        TopLevelDestination.entries.forEach { dest ->
            val label = stringResource(dest.labelRes)
            NavigationBarItem(
                selected = dest == selectedTab,
                onClick = { navController.navigateToTab(dest.route) },
                icon = { Icon(imageVector = dest.icon, contentDescription = label) },
                label = { Text(text = label) },
            )
        }
    }
}

private val EXPLORE_PUSHED_ROUTES = listOf(FavoritesRoute::class, ProfileRoute::class, CreateQuizRoute::class, SpeciesSelectRoute::class)

/**
 * The tab shown as selected, or null when the screen belongs to none. [detailOrigin] is the origin
 * of the quiz detail on screen, if any; [isCurrent] tells whether the screen shown belongs to the
 * given route.
 */
internal fun selectedTab(detailOrigin: DetailOrigin?, isCurrent: (KClass<*>) -> Boolean): TopLevelDestination? =
    detailOrigin?.selectedTab()
        ?: TopLevelDestination.entries.firstOrNull { isCurrent(it.route::class) }
        ?: TopLevelDestination.Explore.takeIf { EXPLORE_PUSHED_ROUTES.any(isCurrent) }
