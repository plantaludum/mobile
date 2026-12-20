package org.plantaludum.mobileapp.app.shell

import androidx.compose.ui.graphics.vector.ImageVector
import com.composables.icons.lucide.Binoculars
import com.composables.icons.lucide.Crown
import com.composables.icons.lucide.Flower
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Search
import com.composables.icons.lucide.Trees
import kotlinx.serialization.Serializable
import org.jetbrains.compose.resources.StringResource
import org.plantaludum.mobileapp.features.`quiz-play`.domain.GameLevel
import org.plantaludum.mobileapp.features.`quiz-play`.domain.GameRules
import org.plantaludum.mobileapp.features.`quiz-play`.domain.GameSettings
import org.plantaludum.mobileapp.features.`quiz-play`.domain.NameDisplay
import plantaludum.shared.generated.resources.Res
import plantaludum.shared.generated.resources.feed_tab_biodex
import plantaludum.shared.generated.resources.feed_tab_explore
import plantaludum.shared.generated.resources.feed_tab_games
import plantaludum.shared.generated.resources.feed_tab_ranking
import plantaludum.shared.generated.resources.feed_tab_search

/** Type-safe routes for the shell's nested NavHost — one per bottom-bar tab. */
@Serializable data object ExploreRoute
@Serializable data object RankingRoute
@Serializable data object SearchRoute
@Serializable data object GamesRoute
@Serializable data object BiodexRoute

/**
 * Profile of the signed-in user, pushed from the avatar of Explore or of the favorites; not a tab,
 * so the bottom bar keeps Explore selected.
 */
@Serializable data object ProfileRoute

/** Favorite quizzes, pushed from Explore; not a tab, so the bottom bar keeps Explore selected. */
@Serializable data object FavoritesRoute

/** Quiz creation form, pushed from Explore; not a tab, so the bottom bar keeps Explore selected. */
@Serializable data object CreateQuizRoute

/**
 * Species-adding screen, pushed from the creation form, so it keeps Explore selected.
 * [excludedTaxonIds] are the draft's species, which the search leaves out; [remainingSlots] caps
 * the selection.
 */
@Serializable data class SpeciesSelectRoute(val excludedTaxonIds: List<String>, val remainingSlots: Int)

/**
 * Quiz detail, pushed on the stack of the tab it was opened from. [origin] tells the bottom bar
 * which tab to keep selected, because the shell has one NavHost for every tab and a pushed route
 * belongs to none of them.
 */
@Serializable data class QuizDetailRoute(val quizId: String, val origin: DetailOrigin)

/**
 * A game of one quiz and its result, pushed from the quiz detail without the bottom bar. The
 * settings travel flat, because a route holds only simple values: [level] is the name of a
 * `GameLevel`, or null for custom settings, which the four other values then give.
 */
@Serializable data class GameRoute(
    val quizId: String,
    val level: String?,
    val plantCount: Int,
    val photosPerQuestion: Int,
    val names: NameDisplay,
    val timeLimited: Boolean,
)

fun GameSettings.toGameRoute(quizId: String) = GameRoute(
    quizId = quizId,
    level = (this as? GameSettings.Level)?.level?.name,
    plantCount = rules.plantCount,
    photosPerQuestion = rules.photosPerQuestion,
    names = rules.names,
    timeLimited = rules.timeLimited,
)

/** The settings of the route. An unknown level name, from a route saved by another version, gives the custom values. */
fun GameRoute.settings(): GameSettings =
    GameLevel.entries.firstOrNull { it.name == level }?.let { GameSettings.Level(it) }
        ?: GameSettings.Custom(GameRules(plantCount, photosPerQuestion, names, timeLimited))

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
    Explore(ExploreRoute, Lucide.Flower, Res.string.feed_tab_explore),
    Ranking(RankingRoute, Lucide.Crown, Res.string.feed_tab_ranking),
    Search(SearchRoute, Lucide.Search, Res.string.feed_tab_search),
    Games(GamesRoute, Lucide.Trees, Res.string.feed_tab_games),
    Biodex(BiodexRoute, Lucide.Binoculars, Res.string.feed_tab_biodex),
}
