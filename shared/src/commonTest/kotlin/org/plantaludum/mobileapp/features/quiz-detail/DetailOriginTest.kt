package org.plantaludum.mobileapp.features.`quiz-detail`

import org.plantaludum.mobileapp.app.shell.DetailOrigin
import org.plantaludum.mobileapp.app.shell.TopLevelDestination
import org.plantaludum.mobileapp.app.shell.selectedTab
import kotlin.test.Test
import kotlin.test.assertEquals

class DetailOriginTest {

    @Test
    fun aDetailKeepsTheTabItWasOpenedFromSelected() {
        assertEquals(TopLevelDestination.Explore, DetailOrigin.Explore.selectedTab())
        assertEquals(TopLevelDestination.Search, DetailOrigin.Search.selectedTab())
    }

    @Test
    fun aDetailOpenedFromTheFavoritesScreenKeepsExploreSelected() {
        assertEquals(TopLevelDestination.Explore, DetailOrigin.Favorites.selectedTab())
    }
}
