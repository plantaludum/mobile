package org.plantaludum.mobileapp.app.shell

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class NavigationBarVisibilityTest {

    @Test
    fun theFormAndTheSpeciesSelectionHideTheBar() {
        assertFalse(showsNavigationBar { it == CreateQuizRoute::class })
        assertFalse(showsNavigationBar { it == SpeciesSelectRoute::class })
    }

    @Test
    fun otherScreensShowTheBar() {
        assertTrue(showsNavigationBar { it == ExploreRoute::class })
        assertTrue(showsNavigationBar { it == SpeciesRoute::class })
        assertTrue(showsNavigationBar { false })
    }
}
