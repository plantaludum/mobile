package org.plantaludum.mobileapp.app.shell

import androidx.compose.ui.graphics.vector.ImageVector
import com.composables.icons.lucide.Compass
import com.composables.icons.lucide.Leaf
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Search
import com.composables.icons.lucide.Trophy
import com.composables.icons.lucide.User
import kotlinx.serialization.Serializable
import org.jetbrains.compose.resources.StringResource
import plantaludum.shared.generated.resources.Res
import plantaludum.shared.generated.resources.feed_tab_explore
import plantaludum.shared.generated.resources.feed_tab_profile
import plantaludum.shared.generated.resources.feed_tab_ranking
import plantaludum.shared.generated.resources.feed_tab_search
import plantaludum.shared.generated.resources.feed_tab_species

/** Type-safe routes for the shell's nested NavHost — one per bottom-bar tab. */
@Serializable data object ExploreRoute
@Serializable data object RankingRoute
@Serializable data object SearchRoute
@Serializable data object SpeciesRoute
@Serializable data object ProfileRoute

/** Favorite quizzes, pushed from Explore; not a tab, so the bottom bar keeps Explore selected. */
@Serializable data object FavoritesRoute

/** Quiz creation form, pushed from Explore; not a tab, so the bottom bar keeps Explore selected. */
@Serializable data object CreateQuizRoute

/**
 * Species-adding screen, pushed from the creation form. Not to be confused with [SpeciesRoute],
 * the "Species" tab: this screen keeps Explore selected. [excludedTaxonIds] are the draft's
 * species, which the search leaves out; [remainingSlots] caps the selection.
 */
@Serializable data class SpeciesSelectRoute(val excludedTaxonIds: List<String>, val remainingSlots: Int)

/**
 * Quiz detail, pushed on the stack of the tab it was opened from. [origin] tells the bottom bar
 * which tab to keep selected, because the shell has one NavHost for every tab and a pushed route
 * belongs to none of them.
 */
@Serializable data class QuizDetailRoute(val quizId: String, val origin: DetailOrigin)

/** Screen a quiz detail was opened from. */
@Serializable enum class DetailOrigin { Explore, Search, Favorites }

/** The tab that stays selected while a detail opened from this screen is shown. */
fun DetailOrigin.selectedTab(): TopLevelDestination = when (this) {
    // The favorites screen is pushed from Explore.
    DetailOrigin.Explore, DetailOrigin.Favorites -> TopLevelDestination.Explore
    DetailOrigin.Search -> TopLevelDestination.Search
}

/** The top-level destinations reachable from the bottom navigation bar. */
enum class TopLevelDestination(
    val route: Any,
    val icon: ImageVector,
    val labelRes: StringResource,
) {
    Explore(ExploreRoute, Lucide.Compass, Res.string.feed_tab_explore),
    Ranking(RankingRoute, Lucide.Trophy, Res.string.feed_tab_ranking),
    Search(SearchRoute, Lucide.Search, Res.string.feed_tab_search),
    Species(SpeciesRoute, Lucide.Leaf, Res.string.feed_tab_species),
    Profile(ProfileRoute, Lucide.User, Res.string.feed_tab_profile),
}
