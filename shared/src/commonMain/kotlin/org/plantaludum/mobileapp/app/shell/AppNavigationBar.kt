package org.plantaludum.mobileapp.app.shell

import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavBackStackEntry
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
    val origin = originOf(currentDestination?.pushedRoute())
    val hierarchy = currentDestination?.destination?.hierarchy
    val selectedTab = selectedTab(origin) { route -> hierarchy?.any { it.hasRoute(route) } == true }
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

/** The route of this entry when it carries an origin, null otherwise. */
private fun NavBackStackEntry.pushedRoute(): Any? = when {
    destination.hasRoute(QuizDetailRoute::class) -> toRoute<QuizDetailRoute>()
    destination.hasRoute(FavoritesRoute::class) -> toRoute<FavoritesRoute>()
    destination.hasRoute(ProfileRoute::class) -> toRoute<ProfileRoute>()
    destination.hasRoute(MyQuizzesRoute::class) -> toRoute<MyQuizzesRoute>()
    destination.hasRoute(GameHistoryRoute::class) -> toRoute<GameHistoryRoute>()
    destination.hasRoute(SettingsRoute::class) -> toRoute<SettingsRoute>()
    destination.hasRoute(AccountRoute::class) -> toRoute<AccountRoute>()
    destination.hasRoute(FeedbackRoute::class) -> toRoute<FeedbackRoute>()
    destination.hasRoute(CreateQuizRoute::class) -> toRoute<CreateQuizRoute>()
    destination.hasRoute(UserProfileRoute::class) -> toRoute<UserProfileRoute>()
    destination.hasRoute(PublicQuizzesRoute::class) -> toRoute<PublicQuizzesRoute>()
    else -> null
}

// The species selection carries no origin: it hides the bar, so its tab is never seen.
private val EXPLORE_PUSHED_ROUTES = listOf(SpeciesSelectRoute::class)

/**
 * The tab shown as selected, or null when the screen belongs to none. [origin] is the tab that the
 * pushed screen shown was opened from, if it carries one; [isCurrent] tells whether the screen
 * shown belongs to the given route.
 */
internal fun selectedTab(origin: TopLevelDestination?, isCurrent: (KClass<*>) -> Boolean): TopLevelDestination? =
    origin
        ?: TopLevelDestination.entries.firstOrNull { isCurrent(it.route::class) }
        ?: TopLevelDestination.Explore.takeIf { EXPLORE_PUSHED_ROUTES.any(isCurrent) }
