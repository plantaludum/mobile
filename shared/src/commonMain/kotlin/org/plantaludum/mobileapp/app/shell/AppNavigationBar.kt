package org.plantaludum.mobileapp.app.shell

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavController
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.toRoute
import org.jetbrains.compose.resources.stringResource
import org.plantaludum.mobileapp.core.ui.components.Avatar
import org.plantaludum.mobileapp.core.ui.theme.PlantaludumTheme
import kotlin.reflect.KClass

/** Switches to a top-level tab, preserving each tab's own back stack and state. */
fun NavController.navigateToTab(route: Any) = navigate(route) {
    popUpTo(graph.findStartDestination().id) { saveState = true }
    launchSingleTop = true
    restoreState = true
}

/**
 * Shows the first screen of Explore, for an action that promises its list, and drops the inner
 * screens left open in Explore. The tab left keeps its state.
 */
fun NavController.navigateToExploreList() {
    // First, while the saved screens of Explore still hold its key: without that key, the pop would
    // save the stack of the tab left under Explore too, and Explore would restore it.
    popBackStack(ExploreRoute, inclusive = false, saveState = true)
    // The screens saved above Explore are also kept under the route of the lowest one, which can be
    // any pushed route. clearBackStack(ExploreRoute) would remove Explore itself with them.
    PUSHED_ROUTES.forEach { clearBackStack(it) }
}

/**
 * Bottom navigation bar driving the shell's nested [navController]. [onScrollToTop] is called with
 * the selected tab when it is tapped while its first screen is shown. [account] is the signed-in
 * user, whose avatar replaces the icon of the Profile tab, or null for a guest.
 */
@Composable
fun AppNavigationBar(
    navController: NavController,
    onScrollToTop: (TopLevelDestination) -> Unit,
    account: TabAccount?,
    modifier: Modifier = Modifier,
) {
    val currentEntry by navController.currentBackStackEntryAsState()
    val selectedTab = currentEntry.selectedTab()

    fun onTabClick(tab: TopLevelDestination) {
        // Read at the tap and not from the composition, which is one frame late after a first tap.
        val entry = navController.currentBackStackEntry
        when (tabTapAction(tab, entry.selectedTab(), isFirstScreen = entry.shows(tab.route::class))) {
            TabTapAction.SwitchToTab -> navController.navigateToTab(tab.route)
            // The entry of the tab is under its inner screens. If it is not, the tap still opens the tab.
            TabTapAction.ReturnToFirstScreen ->
                if (!navController.popBackStack(tab.route, inclusive = false)) navController.navigateToTab(tab.route)
            TabTapAction.ScrollToTop -> onScrollToTop(tab)
        }
    }
    NavigationBar(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        TopLevelDestination.entries.forEach { dest ->
            val label = stringResource(dest.labelRes)
            NavigationBarItem(
                selected = dest == selectedTab,
                onClick = { onTabClick(dest) },
                icon = {
                    if (dest == TopLevelDestination.Profile && account != null) {
                        AccountTabIcon(account)
                    } else {
                        Icon(imageVector = dest.icon, contentDescription = label)
                    }
                },
                label = { Text(text = label) },
            )
        }
    }
}

/** What the Profile tab shows of the signed-in user. [avatarUrl] is null until an address is known. */
data class TabAccount(val initials: String, val avatarUrl: String?)

/** The avatar of [account] at the size of the icons of the other tabs. The label of the tab names it. */
@Composable
internal fun AccountTabIcon(account: TabAccount, modifier: Modifier = Modifier) {
    Avatar(
        url = account.avatarUrl,
        modifier = modifier
            .size(24.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceContainerHighest)
            // Some avatars have the very color of the mark of the selected tab as their background.
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape),
    ) {
        Text(
            text = account.initials,
            // In dp: the circle does not grow with the font size of the device, and would cut the letters.
            fontSize = with(LocalDensity.current) { 10.dp.toSp() },
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
        )
    }
}

@Preview
@Composable
private fun AccountTabIconPreview() {
    PlantaludumTheme { AccountTabIcon(TabAccount(initials = "AM", avatarUrl = null)) }
}

private fun NavBackStackEntry?.shows(route: KClass<*>): Boolean =
    this?.destination?.hierarchy?.any { it.hasRoute(route) } == true

private fun NavBackStackEntry?.selectedTab(): TopLevelDestination? =
    selectedTab(originOf(this?.pushedRoute()), isCurrent = ::shows)

/** The route of this entry when [originOf] gives its tab, null otherwise. */
private fun NavBackStackEntry.pushedRoute(): Any? = when {
    destination.hasRoute(QuizDetailRoute::class) -> toRoute<QuizDetailRoute>()
    destination.hasRoute(FavoritesRoute::class) -> toRoute<FavoritesRoute>()
    destination.hasRoute(SearchRoute::class) -> toRoute<SearchRoute>()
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
 * pushed screen shown belongs to, as [originOf] gives it; [isCurrent] tells whether the screen
 * shown belongs to the given route.
 */
internal fun selectedTab(origin: TopLevelDestination?, isCurrent: (KClass<*>) -> Boolean): TopLevelDestination? =
    origin
        ?: TopLevelDestination.entries.firstOrNull { isCurrent(it.route::class) }
        ?: TopLevelDestination.Explore.takeIf { EXPLORE_PUSHED_ROUTES.any(isCurrent) }

/** What a tap on a tab of the bottom bar does. */
internal enum class TabTapAction { SwitchToTab, ReturnToFirstScreen, ScrollToTop }

/** [isFirstScreen] tells whether the screen shown is the first screen of the [tapped] tab. */
internal fun tabTapAction(tapped: TopLevelDestination, selected: TopLevelDestination?, isFirstScreen: Boolean): TabTapAction = when {
    tapped != selected -> TabTapAction.SwitchToTab
    isFirstScreen -> TabTapAction.ScrollToTop
    else -> TabTapAction.ReturnToFirstScreen
}
