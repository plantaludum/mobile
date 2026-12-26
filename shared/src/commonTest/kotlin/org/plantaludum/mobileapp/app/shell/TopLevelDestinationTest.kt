package org.plantaludum.mobileapp.app.shell

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class TopLevelDestinationTest {

    @Test
    fun theBarShowsExploreRankingSearchGamesAndBiodexInThisOrder() {
        assertEquals(
            listOf(ExploreRoute, RankingRoute, SearchRoute, GamesRoute, BiodexRoute),
            TopLevelDestination.entries.map { it.route },
        )
    }

    @Test
    fun eachTabSelectsItself() {
        TopLevelDestination.entries.forEach { tab ->
            assertEquals(tab, selectedTab(origin = null) { it == tab.route::class })
        }
    }

    private val origins = listOf(TopLevelDestination.Explore, TopLevelDestination.Search, TopLevelDestination.Games)

    private fun pushedRoutes(origin: TopLevelDestination): List<Any> =
        listOf(
            QuizDetailRoute("q1", origin), FavoritesRoute(origin), ProfileRoute(origin), CreateQuizRoute(origin),
            EditQuizRoute("q1", origin),
            SettingsRoute(origin), AccountRoute(origin), FeedbackRoute(origin),
        )

    @Test
    fun aPushedScreenKeepsTheTabItWasOpenedFrom() {
        origins.forEach { origin ->
            pushedRoutes(origin).forEach { route ->
                assertEquals(origin, selectedTab(originOf(route)) { it == route::class }, "$route")
            }
        }
    }

    @Test
    fun aPushedRouteWithoutAnOriginBelongsToExplore() {
        listOf(QuizDetailRoute("q1"), FavoritesRoute(), ProfileRoute(), CreateQuizRoute(), EditQuizRoute("q1"), SettingsRoute(), AccountRoute(), FeedbackRoute()).forEach { route ->
            assertEquals(TopLevelDestination.Explore, selectedTab(originOf(route)) { it == route::class }, "$route")
        }
    }

    @Test
    fun theProfileShownAgainAfterTheSettingsOrTheAccountSelectsTheTabItWasOpenedFrom() {
        origins.forEach { origin ->
            // The settings and the account carry the origin of the profile, so each screen pushed
            // from them, and the profile under them, names the same tab.
            val chain = listOf(ProfileRoute(origin), SettingsRoute(originOf(ProfileRoute(origin))!!), AccountRoute(originOf(SettingsRoute(origin))!!))
            chain.forEach { route -> assertEquals(origin, originOf(route), "$route") }
            assertEquals(origin, selectedTab(originOf(chain.first())) { it == ProfileRoute::class })
        }
    }

    @Test
    fun theFeedbackFormOpenedFromTheSettingsNamesTheTabOfTheSettings() {
        origins.forEach { origin ->
            assertEquals(origin, originOf(FeedbackRoute(originOf(SettingsRoute(origin))!!)))
        }
    }

    @Test
    fun theSpeciesSelectionKeepsExploreAndCarriesNoOrigin() {
        val route = SpeciesSelectRoute(emptyList(), remainingSlots = 3)
        assertNull(originOf(route))
        assertEquals(TopLevelDestination.Explore, selectedTab(originOf(route)) { it == route::class })
    }

    @Test
    fun aTabCarriesNoOrigin() {
        TopLevelDestination.entries.forEach { assertNull(originOf(it.route)) }
    }

    @Test
    fun aScreenOutsideEveryTabSelectsNone() {
        assertNull(selectedTab(origin = null) { false })
    }
}
