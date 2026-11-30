package org.plantaludum.mobileapp.features.explore.presentation.feed

import org.plantaludum.mobileapp.features.explore.presentation.feed.components.attributionLabel
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/**
 * Regression for the manual validation: the API's attribution text already embeds the
 * licence, so the card showed it twice (`"Alexpttnt — CC_BY_NC · CC_BY_NC"`).
 */
class ImageAttributionTest {

    @Test
    fun attributionTextIsShownAloneEvenThoughItEmbedsTheLicence() {
        assertEquals(
            "Alexpttnt — CC_BY_NC",
            attributionLabel(attributionText = "Alexpttnt — CC_BY_NC", licenseType = "CC_BY_NC"),
        )
    }

    @Test
    fun licenceIsTheFallbackWhenThereIsNoAttributionText() {
        assertEquals(
            "CC0",
            attributionLabel(attributionText = null, licenseType = "CC0"),
        )
        assertEquals(
            "CC0",
            attributionLabel(attributionText = "  ", licenseType = "CC0"),
        )
    }

    @Test
    fun nothingIsShownWhenBothFieldsAreMissing() {
        assertNull(attributionLabel(attributionText = null, licenseType = null))
        assertNull(attributionLabel(attributionText = "", licenseType = ""))
    }
}
