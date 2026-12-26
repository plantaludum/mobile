package org.plantaludum.mobileapp.app.shell

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class DrawerAvailabilityTest {

    @Test
    fun theFirstScreenOfExploreAndOfGamesOpenTheDrawer() {
        assertTrue(opensDrawer { it == ExploreRoute::class })
        assertTrue(opensDrawer { it == GamesRoute::class })
    }

    @Test
    fun theOtherTabsDoNotOpenTheDrawer() {
        assertFalse(opensDrawer { it == SearchRoute::class })
        assertFalse(opensDrawer { it == RankingRoute::class })
        assertFalse(opensDrawer { it == BiodexRoute::class })
    }

    @Test
    fun noPushedScreenOpensTheDrawer() {
        listOf(
            ProfileRoute::class, SettingsRoute::class, AccountRoute::class, FeedbackRoute::class, MyQuizzesRoute::class, GameHistoryRoute::class,
            UserProfileRoute::class, PublicQuizzesRoute::class,
            FavoritesRoute::class, CreateQuizRoute::class, EditQuizRoute::class, SpeciesSelectRoute::class, QuizDetailRoute::class, GameRoute::class,
        ).forEach { route ->
            assertFalse(opensDrawer { it == route }, route.simpleName)
        }
        assertFalse(opensDrawer { false })
    }
}
