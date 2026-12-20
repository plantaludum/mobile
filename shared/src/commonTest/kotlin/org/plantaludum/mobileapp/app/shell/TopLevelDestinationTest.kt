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
        listOf(QuizDetailRoute("q1", origin), FavoritesRoute(origin), ProfileRoute(origin), CreateQuizRoute(origin))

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
        listOf(QuizDetailRoute("q1"), FavoritesRoute(), ProfileRoute(), CreateQuizRoute()).forEach { route ->
            assertEquals(TopLevelDestination.Explore, selectedTab(originOf(route)) { it == route::class }, "$route")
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
