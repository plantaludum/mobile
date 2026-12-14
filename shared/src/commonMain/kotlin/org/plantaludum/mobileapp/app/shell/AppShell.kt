package org.plantaludum.mobileapp.app.shell

import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.navigation.compose.NavHost
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import org.plantaludum.mobileapp.features.`quiz-create`.domain.DraftSpecies
import org.plantaludum.mobileapp.features.`quiz-create`.presentation.CreateQuizScreenRoot
import org.plantaludum.mobileapp.features.`quiz-create`.presentation.SpeciesSelectionResult
import org.plantaludum.mobileapp.features.`species-select`.domain.SpeciesCandidate
import org.plantaludum.mobileapp.features.`species-select`.presentation.SpeciesSelectScreenRoot
import org.plantaludum.mobileapp.features.`quiz-detail`.presentation.QuizDetailScreenRoot
import org.plantaludum.mobileapp.features.`debug-profile`.presentation.DebugProfileScreenRoot
import org.plantaludum.mobileapp.features.explore.presentation.feed.FeedScreenRoot
import org.plantaludum.mobileapp.features.favorites.data.FavoriteSessionSync
import org.plantaludum.mobileapp.features.favorites.domain.FavoriteRepository
import org.plantaludum.mobileapp.features.favorites.presentation.FavoritesScreenRoot
import org.plantaludum.mobileapp.features.search.presentation.search.SearchScreenRoot
import kotlin.reflect.KClass
import kotlinx.coroutines.launch
import org.koin.compose.koinInject
import plantaludum.shared.generated.resources.Res
import plantaludum.shared.generated.resources.feed_tab_ranking
import plantaludum.shared.generated.resources.feed_tab_species

/** Screens with their own action bar, where the navigation bar would take room and invite leaving. */
private val HIDDEN_NAV_ROUTES = listOf(CreateQuizRoute::class, SpeciesSelectRoute::class)

/** [isCurrent] tells whether the screen shown belongs to the given route. */
internal fun showsNavigationBar(isCurrent: (KClass<*>) -> Boolean): Boolean = HIDDEN_NAV_ROUTES.none(isCurrent)

/**
 * App shell: owns the bottom navigation bar and a nested NavHost for the
 * top-level tabs. Reached signed in or anonymously (Welcome "Continue without
 * account"). Explore and Search have real content; the rest are placeholders
 * until their features land.
 */
@Composable
fun AppShell() {
    val nestedNav = rememberNavController()
    val favoriteRepository = koinInject<FavoriteRepository>()
    koinInject<FavoriteSessionSync>()
    val scope = rememberCoroutineScope()
    // Coming back to the foreground is one of the triggers that sends favorites queued offline.
    LifecycleResumeEffect(favoriteRepository) {
        scope.launch { favoriteRepository.sync() }
        onPauseOrDispose { }
    }
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.surface,
        // Screens own their top inset (their top bar draws behind the status bar);
        // the shell only reserves room for the bottom bar, or for the system inset when it is hidden.
        contentWindowInsets = ScaffoldDefaults.contentWindowInsets.only(WindowInsetsSides.Bottom),
        bottomBar = {
            val entry by nestedNav.currentBackStackEntryAsState()
            if (showsNavigationBar { route -> entry?.destination?.hasRoute(route) == true }) {
                AppNavigationBar(navController = nestedNav)
            }
        },
    ) { innerPadding ->
        NavHost(
            navController = nestedNav,
            startDestination = ExploreRoute,
        ) {
            composable<ExploreRoute> {
                FeedScreenRoot(
                    contentPadding = innerPadding,
                    onProfileClick = { nestedNav.navigateToTab(ProfileRoute) },
                    onFavoritesClick = { nestedNav.navigate(FavoritesRoute) },
                    onQuizClick = { nestedNav.navigate(QuizDetailRoute(it, DetailOrigin.Explore)) },
                    onCreateQuizClick = { nestedNav.navigate(CreateQuizRoute) },
                )
            }
            composable<CreateQuizRoute> { entry ->
                CreateQuizScreenRoot(
                    contentPadding = innerPadding,
                    onBack = { nestedNav.popBackStack() },
                    onAddSpecies = { excluded, remaining -> nestedNav.navigate(SpeciesSelectRoute(excluded, remaining)) },
                    speciesResult = entry.savedStateHandle,
                    // The form leaves the stack, so going back from the new quiz returns to the feed.
                    onCreated = { quizId ->
                        nestedNav.navigate(QuizDetailRoute(quizId, DetailOrigin.Explore)) {
                            popUpTo<CreateQuizRoute> { inclusive = true }
                        }
                    },
                )
            }
            composable<SpeciesSelectRoute> { entry ->
                val route = entry.toRoute<SpeciesSelectRoute>()
                SpeciesSelectScreenRoot(
                    excludedTaxonIds = route.excludedTaxonIds,
                    remainingSlots = route.remainingSlots,
                    contentPadding = innerPadding,
                    // The form reads the selection from its own entry once this screen is popped.
                    onConfirmed = { species ->
                        nestedNav.previousBackStackEntry?.savedStateHandle?.set(
                            SpeciesSelectionResult.KEY,
                            SpeciesSelectionResult.encode(species.map { it.toDraftSpecies() }),
                        )
                        nestedNav.popBackStack()
                    },
                    onCancel = { nestedNav.popBackStack() },
                )
            }
            composable<FavoritesRoute> {
                FavoritesScreenRoot(
                    contentPadding = innerPadding,
                    onBack = { nestedNav.popBackStack() },
                    onProfileClick = { nestedNav.navigateToTab(ProfileRoute) },
                    onQuizClick = { nestedNav.navigate(QuizDetailRoute(it, DetailOrigin.Favorites)) },
                )
            }
            composable<QuizDetailRoute> { entry ->
                val route = entry.toRoute<QuizDetailRoute>()
                QuizDetailScreenRoot(
                    quizId = route.quizId,
                    contentPadding = innerPadding,
                    onBack = { nestedNav.popBackStack() },
                )
            }
            composable<RankingRoute> { PlaceholderScreen(Res.string.feed_tab_ranking, innerPadding) }
            composable<SearchRoute> {
                SearchScreenRoot(
                    contentPadding = innerPadding,
                    // FR-010 (M1): "See all quizzes" from an offline filtered search opens the
                    // Explorer tab; Search keeps its term and filters (saveState/restoreState).
                    onShowAllQuizzes = { nestedNav.navigateToTab(ExploreRoute) },
                    onQuizClick = { nestedNav.navigate(QuizDetailRoute(it, DetailOrigin.Search)) },
                )
            }
            composable<SpeciesRoute> { PlaceholderScreen(Res.string.feed_tab_species, innerPadding) }
            composable<ProfileRoute> { DebugProfileScreenRoot(contentPadding = innerPadding) }
        }
    }
}

// The shell maps between the two features, so that neither depends on the other.
private fun SpeciesCandidate.toDraftSpecies() = DraftSpecies(taxonId, vernacularName, scientificNameFull)
