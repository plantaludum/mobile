package org.plantaludum.mobileapp.features.explore.presentation.feed

import org.plantaludum.mobileapp.features.explore.presentation.feed.components.attributionLabel
import org.plantaludum.mobileapp.features.explore.presentation.feed.components.humanizeLicence
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * Regression for the manual validation: the API's attribution text already embeds the licence,
 * so the card showed it twice (`"Alexpttnt — CC_BY_NC · CC_BY_NC"`), and it kept the raw enum
 * name (`CC_BY_NC`) instead of a readable one.
 */
class ImageAttributionTest {

    @Test
    fun attributionTextIsShownAloneEvenThoughItEmbedsTheLicence() {
        // The exact payload of a seeded editorial card (capture 4).
        assertEquals(
            "Alexpttnt — CC BY-NC",
            attributionLabel(attributionText = "Alexpttnt — CC_BY_NC", licenseType = "CC_BY_NC"),
        )
    }

    @Test
    fun everyLicenceValueHasAReadableLabel() {
        // Copy of the server enum (api LicenseType): a deliberate, documented contract copy.
        val serverValues = mapOf(
            "CC0" to "CC0",
            "CC_BY" to "CC BY",
            "CC_BY_NC" to "CC BY-NC",
            "CC_BY_SA" to "CC BY-SA",
            "CC_BY_NC_SA" to "CC BY-NC-SA",
            "ALL_RIGHTS_RESERVED" to "©",
            "UNKNOWN" to null,
        )

        serverValues.forEach { (wire, expected) ->
            val label = humanizeLicence(wire)
            assertEquals(expected, label, "wire value $wire")
            assertTrue(label?.contains('_') != true, "no underscore for $wire: $label")
        }
    }

    @Test
    fun longerLicenceNamesWin() {
        assertEquals("CC BY-NC-SA", humanizeLicence("CC_BY_NC_SA"))
        assertEquals("CC BY-NC", humanizeLicence("CC_BY_NC"))
        assertEquals("CC BY-SA", humanizeLicence("CC_BY_SA"))
    }

    @Test
    fun licenceIsTheFallbackWhenThereIsNoAttributionText() {
        assertEquals("CC0", attributionLabel(attributionText = null, licenseType = "CC0"))
        assertEquals("CC0", attributionLabel(attributionText = "  ", licenseType = "CC0"))
    }

    @Test
    fun anUnknownLicenceSuffixIsDropped() {
        // Stale API (before api d29d425): the reader keeps the credit, not the noise.
        assertEquals("Ed Dolphin", humanizeLicence("Ed Dolphin — UNKNOWN"))
        assertEquals("Ed Dolphin", humanizeLicence("Ed Dolphin – UNKNOWN"))
        assertEquals("Ed Dolphin", humanizeLicence("Ed Dolphin - UNKNOWN"))
    }

    @Test
    fun anUnknownLicenceValueStillReadsWithoutUnderscores() {
        // The OpenAPI example: a licence code we do not know yet must not crash nor leak `_`.
        assertEquals("CC BY 4 0", humanizeLicence("CC_BY_4_0"))
    }

    @Test
    fun aPlainAttributionIsLeftAlone() {
        assertEquals("GBIF", humanizeLicence("GBIF"))
        assertEquals("Alexpttnt — CC BY-NC", humanizeLicence("Alexpttnt — CC BY-NC"))
    }

    @Test
    fun nothingIsShownWhenBothFieldsAreMissing() {
        assertNull(attributionLabel(attributionText = null, licenseType = null))
        assertNull(attributionLabel(attributionText = "", licenseType = ""))
        assertNull(humanizeLicence("UNKNOWN"))
    }
}
