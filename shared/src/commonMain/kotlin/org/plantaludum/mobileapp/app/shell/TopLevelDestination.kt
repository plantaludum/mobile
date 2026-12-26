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
import kotlin.reflect.KClass

/**
 * Every destination of the shell's nested NavHost. Sealed, so that `screenName` must name each
 * one: a destination added without a name does not compile.
 */
sealed interface ShellRoute

/** Type-safe routes for the shell's nested NavHost — one per bottom-bar tab. */
@Serializable data object ExploreRoute : ShellRoute
@Serializable data object RankingRoute : ShellRoute
@Serializable data object SearchRoute : ShellRoute
@Serializable data object GamesRoute : ShellRoute
@Serializable data object BiodexRoute : ShellRoute

/**
 * Profile of the guest or of the signed-in user, pushed from an avatar. It is not a tab: [origin] is the tab the
 * user started from, which the bottom bar keeps selected, because the shell has one NavHost for
 * every tab and a pushed route belongs to none of them.
 *
 * The origin of every pushed route has a default value, so that a route saved by a version
 * without it can still be read.
 */
@Serializable data class ProfileRoute(val origin: TopLevelDestination = TopLevelDestination.Explore) : ShellRoute

/**
 * Settings, pushed from the profile without the bottom bar. [origin] is the one of the profile,
 * which the bar shows again once the settings are closed.
 */
@Serializable data class SettingsRoute(val origin: TopLevelDestination = TopLevelDestination.Explore) : ShellRoute

/**
 * Feedback form and its thank-you state, pushed without the bottom bar from the drawer, with the
 * tab under it as [origin], or from the settings, whose [origin] it takes.
 */
@Serializable data class FeedbackRoute(val origin: TopLevelDestination = TopLevelDestination.Explore) : ShellRoute

/** Credits, pushed without the bottom bar from the settings, whose [origin] it takes. */
@Serializable data class CreditsRoute(val origin: TopLevelDestination = TopLevelDestination.Explore) : ShellRoute

/** The pages of the credits, pushed without the bottom bar from the Credits screen. */
@Serializable data object PhotoCreditsRoute : ShellRoute
@Serializable data object LibrariesRoute : ShellRoute
@Serializable data object AcknowledgementsRoute : ShellRoute

/** Detail of the library [id], pushed without the bottom bar from the Libraries page. */
@Serializable data class LibraryRoute(val id: String) : ShellRoute

/** Account of the signed-in user, pushed without the bottom bar from the settings or from the profile, whose [origin] it takes. */
@Serializable data class AccountRoute(val origin: TopLevelDestination = TopLevelDestination.Explore) : ShellRoute

/**
 * Quizzes of the signed-in user, pushed from the profile, whose [origin] it takes and passes on
 * to the detail and the creation form it opens.
 */
@Serializable data class MyQuizzesRoute(val origin: TopLevelDestination = TopLevelDestination.Explore) : ShellRoute

/** Finished games of the signed-in user, pushed from the profile, whose [origin] it takes and passes on to the detail it opens. */
@Serializable data class GameHistoryRoute(val origin: TopLevelDestination = TopLevelDestination.Explore) : ShellRoute

/** Favorite quizzes, pushed from Explore or Games. It passes its [origin] on to the detail and the profile it opens. */
@Serializable data class FavoritesRoute(val origin: TopLevelDestination = TopLevelDestination.Explore) : ShellRoute

/** Quiz creation form, pushed from Explore, Games, the profile or the My quizzes screen. The detail of the quiz created takes its [origin]. */
@Serializable data class CreateQuizRoute(val origin: TopLevelDestination = TopLevelDestination.Explore) : ShellRoute

/** Edit form of the quiz [quizId], pushed without the bottom bar from its detail or from the My quizzes screen, whose [origin] it takes. */
@Serializable data class EditQuizRoute(val quizId: String, val origin: TopLevelDestination = TopLevelDestination.Explore) : ShellRoute

/**
 * Species-adding screen, pushed from the creation or the edit form, so it keeps Explore selected.
 * [excludedTaxonIds] are the draft's species, which the search leaves out; [remainingSlots] caps
 * the selection.
 */
@Serializable data class SpeciesSelectRoute(val excludedTaxonIds: List<String>, val remainingSlots: Int) : ShellRoute

/** Quiz detail, pushed from a tab or from the favorites, whose [origin] it then takes. */
@Serializable data class QuizDetailRoute(val quizId: String, val origin: TopLevelDestination = TopLevelDestination.Explore) : ShellRoute

/**
 * Public profile of the account [userId], pushed from the author of a quiz card or of a quiz
 * detail. [username] is the name that was tapped, shown until the server gives the current one.
 * It passes its [origin] on to the Public quizzes screen and to the detail it opens.
 */
@Serializable
data class UserProfileRoute(val userId: String, val username: String, val origin: TopLevelDestination = TopLevelDestination.Explore) : ShellRoute

/** Public quizzes of the account [userId], pushed from its profile, whose [origin] it takes and passes on to the detail it opens. */
@Serializable
data class PublicQuizzesRoute(val userId: String, val username: String, val origin: TopLevelDestination = TopLevelDestination.Explore) : ShellRoute

/** Every route of the shell that is not the first screen of a tab. */
internal val PUSHED_ROUTES: List<KClass<out ShellRoute>> = listOf(
    ProfileRoute::class, SettingsRoute::class, FeedbackRoute::class, CreditsRoute::class, PhotoCreditsRoute::class,
    LibrariesRoute::class, AcknowledgementsRoute::class, LibraryRoute::class, AccountRoute::class, MyQuizzesRoute::class,
    GameHistoryRoute::class, FavoritesRoute::class, CreateQuizRoute::class, EditQuizRoute::class, SpeciesSelectRoute::class,
    QuizDetailRoute::class, UserProfileRoute::class, PublicQuizzesRoute::class, GameRoute::class,
)

/** The tab a pushed [route] was opened from, or null for a route that carries no origin. */
internal fun originOf(route: Any?): TopLevelDestination? = when (route) {
    is QuizDetailRoute -> route.origin
    is FavoritesRoute -> route.origin
    is ProfileRoute -> route.origin
    is MyQuizzesRoute -> route.origin
    is GameHistoryRoute -> route.origin
    is SettingsRoute -> route.origin
    is AccountRoute -> route.origin
    is FeedbackRoute -> route.origin
    is CreditsRoute -> route.origin
    is CreateQuizRoute -> route.origin
    is EditQuizRoute -> route.origin
    is UserProfileRoute -> route.origin
    is PublicQuizzesRoute -> route.origin
    else -> null
}

/**
 * A game of one quiz and its result, pushed without the bottom bar from the quiz detail or from
 * the Games screen. The settings travel flat, because a route holds only simple values: [level]
 * is the name of a `GameLevel`, or null for custom settings, which the four other values then give.
 *
 * [resumedGameId] is the game of the device to resume; null starts a new game. [announcedPlants]
 * is the number of plants that the settings said the game would play, or 0 when nothing announced
 * it. Both have a default value so that a route saved by a version without them can still be read.
 */
@Serializable data class GameRoute(
    val quizId: String,
    val level: String?,
    val plantCount: Int,
    val photosPerQuestion: Int,
    val names: NameDisplay,
    val timeLimited: Boolean,
    val resumedGameId: String? = null,
    val announcedPlants: Int = 0,
) : ShellRoute

fun GameSettings.toGameRoute(quizId: String, resumedGameId: String? = null, announcedPlants: Int = 0) = GameRoute(
    quizId = quizId,
    resumedGameId = resumedGameId,
    announcedPlants = announcedPlants,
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

/**
 * The top-level destinations reachable from the bottom navigation bar. Serializable, because the
 * routes carry one as their origin, by its name.
 */
@Serializable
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
