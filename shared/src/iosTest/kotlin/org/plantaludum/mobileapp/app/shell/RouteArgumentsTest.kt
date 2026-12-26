package org.plantaludum.mobileapp.app.shell

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.runComposeUiTest
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import org.plantaludum.mobileapp.features.`quiz-play`.domain.GameLevel
import org.plantaludum.mobileapp.features.`quiz-play`.domain.GameSettings
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * On iOS the navigation library does not read an enum argument by itself: a graph with such a
 * route fails when it is built, which only a build of the graph on this target shows.
 */
@OptIn(ExperimentalTestApi::class)
class RouteArgumentsTest {

    @Test
    fun theRoutesThatCarryAnEnumBuildTheGraphAndKeepTheirArguments() = runComposeUiTest {
        lateinit var navigation: NavHostController
        val shown = mutableListOf<Any>()
        setContent {
            navigation = rememberNavController()
            NavHost(navigation, startDestination = ExploreRoute) {
                composable<ExploreRoute> { }
                composable<ProfileRoute>(typeMap = RouteArgumentTypes) { shown += it.toRoute<ProfileRoute>() }
                composable<SettingsRoute>(typeMap = RouteArgumentTypes) { shown += it.toRoute<SettingsRoute>() }
                composable<AccountRoute>(typeMap = RouteArgumentTypes) { shown += it.toRoute<AccountRoute>() }
                composable<FeedbackRoute>(typeMap = RouteArgumentTypes) { shown += it.toRoute<FeedbackRoute>() }
                composable<CreditsRoute>(typeMap = RouteArgumentTypes) { shown += it.toRoute<CreditsRoute>() }
                composable<LibraryRoute>(typeMap = RouteArgumentTypes) { shown += it.toRoute<LibraryRoute>() }
                composable<FavoritesRoute>(typeMap = RouteArgumentTypes) { shown += it.toRoute<FavoritesRoute>() }
                composable<MyQuizzesRoute>(typeMap = RouteArgumentTypes) { shown += it.toRoute<MyQuizzesRoute>() }
                composable<GameHistoryRoute>(typeMap = RouteArgumentTypes) { shown += it.toRoute<GameHistoryRoute>() }
                composable<UserProfileRoute>(typeMap = RouteArgumentTypes) { shown += it.toRoute<UserProfileRoute>() }
                composable<PublicQuizzesRoute>(typeMap = RouteArgumentTypes) { shown += it.toRoute<PublicQuizzesRoute>() }
                composable<CreateQuizRoute>(typeMap = RouteArgumentTypes) { shown += it.toRoute<CreateQuizRoute>() }
                composable<EditQuizRoute>(typeMap = RouteArgumentTypes) { shown += it.toRoute<EditQuizRoute>() }
                composable<QuizDetailRoute>(typeMap = RouteArgumentTypes) { shown += it.toRoute<QuizDetailRoute>() }
                composable<GameRoute>(typeMap = RouteArgumentTypes) { shown += it.toRoute<GameRoute>() }
            }
        }
        val origin = TopLevelDestination.Games
        val routes = listOf(
            ProfileRoute(origin), SettingsRoute(origin), AccountRoute(origin), FeedbackRoute(origin), CreditsRoute(origin),
            // The identifier of a library holds the separators of a Maven coordinate.
            LibraryRoute("io.ktor:ktor-client-core"), LibraryRoute("swiftpm:AppAuth-iOS"), FavoritesRoute(origin),
            MyQuizzesRoute(origin), GameHistoryRoute(origin),
            // A name is free text: it travels in the route with what a path would read as a separator.
            UserProfileRoute("user-1", "flora montana/é?&", origin), PublicQuizzesRoute("user-1", "flora montana/é?&", origin),
            CreateQuizRoute(origin), EditQuizRoute("q1", origin), QuizDetailRoute("q1", origin), GameSettings.Level(GameLevel.entries.first()).toGameRoute("q1"),
        )

        routes.forEach { route ->
            runOnUiThread { navigation.navigate(route) }
            waitForIdle()
        }

        assertEquals(routes, shown.distinct())
    }
}
