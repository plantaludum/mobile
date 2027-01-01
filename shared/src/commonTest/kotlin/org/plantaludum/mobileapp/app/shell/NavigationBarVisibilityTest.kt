package org.plantaludum.mobileapp.app.shell

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class NavigationBarVisibilityTest {

    @Test
    fun theFormAndTheSpeciesSelectionHideTheBar() {
        assertFalse(showsNavigationBar { it == CreateQuizRoute::class })
        assertFalse(showsNavigationBar { it == EditQuizRoute::class })
        assertFalse(showsNavigationBar { it == SpeciesSelectRoute::class })
    }

    @Test
    fun aGameAndItsResultHideTheBar() {
        assertFalse(showsNavigationBar { it == GameRoute::class })
    }

    @Test
    fun theSettingsAndTheAccountHideTheBar() {
        assertFalse(showsNavigationBar { it == SettingsRoute::class })
        assertFalse(showsNavigationBar { it == AccountRoute::class })
    }

    @Test
    fun theFeedbackFormAndItsThankYouStateHideTheBar() {
        assertFalse(showsNavigationBar { it == FeedbackRoute::class })
    }

    @Test
    fun theCreditsScreenItsPagesAndTheDetailOfALibraryHideTheBar() {
        listOf(CreditsRoute::class, PhotoCreditsRoute::class, LibrariesRoute::class, LibraryRoute::class, AcknowledgementsRoute::class)
            .forEach { route -> assertFalse(showsNavigationBar { it == route }, route.simpleName) }
    }

    @Test
    fun aSpeciesDetailAndItsGalleryHideTheBar() {
        assertFalse(showsNavigationBar { it == SpeciesDetailRoute::class })
        assertFalse(showsNavigationBar { it == SpeciesGalleryRoute::class })
    }

    @Test
    fun otherScreensShowTheBar() {
        assertTrue(showsNavigationBar { it == ExploreRoute::class })
        assertTrue(showsNavigationBar { it == GamesRoute::class })
        assertTrue(showsNavigationBar { it == ProfileRoute::class })
        assertTrue(showsNavigationBar { it == SearchRoute::class })
        assertTrue(showsNavigationBar { it == FavoritesRoute::class })
        assertTrue(showsNavigationBar { it == MyQuizzesRoute::class })
        assertTrue(showsNavigationBar { it == GameHistoryRoute::class })
        assertTrue(showsNavigationBar { it == UserProfileRoute::class })
        assertTrue(showsNavigationBar { it == PublicQuizzesRoute::class })
        assertTrue(showsNavigationBar { it == QuizDetailRoute::class })
        assertTrue(showsNavigationBar { false })
    }
}
