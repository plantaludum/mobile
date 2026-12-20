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
            assertEquals(tab, selectedTab(detailOrigin = null) { it == tab.route::class })
        }
    }

    @Test
    fun theProfileAndTheFavoritesKeepExploreSelected() {
        assertEquals(TopLevelDestination.Explore, selectedTab(detailOrigin = null) { it == ProfileRoute::class })
        assertEquals(TopLevelDestination.Explore, selectedTab(detailOrigin = null) { it == FavoritesRoute::class })
    }

    @Test
    fun aQuizDetailKeepsTheTabItWasOpenedFrom() {
        assertEquals(TopLevelDestination.Search, selectedTab(DetailOrigin.Search) { it == QuizDetailRoute::class })
        assertEquals(TopLevelDestination.Explore, selectedTab(DetailOrigin.Favorites) { it == QuizDetailRoute::class })
    }

    @Test
    fun aScreenOutsideEveryTabSelectsNone() {
        assertNull(selectedTab(detailOrigin = null) { false })
    }
}
