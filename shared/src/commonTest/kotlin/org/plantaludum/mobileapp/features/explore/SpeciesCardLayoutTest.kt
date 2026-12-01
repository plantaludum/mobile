package org.plantaludum.mobileapp.features.explore.presentation.feed

import org.plantaludum.mobileapp.features.explore.presentation.feed.components.vernacularLineText
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Layout regression for round 3: the vernacular line must always be rendered, otherwise a
 * card with a name pushes its image lower than a card without one and the carousel misaligns.
 * A space is what makes Text occupy its style's line height (an empty string measures zero).
 */
class SpeciesCardLayoutTest {

    @Test
    fun theVernacularLineIsAlwaysNonEmptySoImagesStayAligned() {
        assertEquals(" ", vernacularLineText(null))
        assertEquals(" ", vernacularLineText("  "))
        assertEquals("Pâquerette", vernacularLineText("Pâquerette"))
    }

    @Test
    fun thePlaceholderIsARealSpaceCharacter() {
        // Not an empty string: Text would then measure zero height and the image would move up.
        val placeholder = vernacularLineText(null)
        assertTrue(placeholder.isNotEmpty())
        assertTrue(placeholder.isBlank())
    }
}
