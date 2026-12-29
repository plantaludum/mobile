package org.plantaludum.mobileapp.core.domain

import org.plantaludum.mobileapp.core.preferences.PlantNameDisplay
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class PlantNamesTest {

    @Test
    fun bothShowsTheVernacularNameThenTheScientificName() {
        assertEquals(
            PlantNames(first = "Coquelicot", second = "Papaver rhoeas L.", firstIsScientific = false),
            plantNames("coquelicot", "Papaver rhoeas L.", PlantNameDisplay.BOTH),
        )
    }

    @Test
    fun commonShowsTheVernacularNameAlone() {
        assertEquals(
            PlantNames(first = "Coquelicot", second = null, firstIsScientific = false),
            plantNames("coquelicot", "Papaver rhoeas L.", PlantNameDisplay.COMMON),
        )
    }

    @Test
    fun scientificShowsTheScientificNameAlone() {
        assertEquals(
            PlantNames(first = "Papaver rhoeas L.", second = null, firstIsScientific = true),
            plantNames("coquelicot", "Papaver rhoeas L.", PlantNameDisplay.SCIENTIFIC),
        )
    }

    @Test
    fun aMissingOrBlankVernacularNameGivesTheScientificNameAloneWhateverTheChoice() {
        listOf(null, "", "   ").forEach { vernacular ->
            PlantNameDisplay.entries.forEach { display ->
                assertEquals(
                    PlantNames(first = "Papaver rhoeas L.", second = null, firstIsScientific = true),
                    plantNames(vernacular, "Papaver rhoeas L.", display),
                    "vernacular=<$vernacular> display=$display",
                )
            }
        }
    }

    @Test
    fun aMissingOrBlankScientificNameGivesTheVernacularNameAloneWhateverTheChoice() {
        listOf(null, "", "  ").forEach { scientific ->
            PlantNameDisplay.entries.forEach { display ->
                assertEquals(
                    PlantNames(first = "Coquelicot", second = null, firstIsScientific = false),
                    plantNames("coquelicot", scientific, display),
                    "scientific=<$scientific> display=$display",
                )
            }
        }
    }

    @Test
    fun theNamesAreTrimmedAndOnlyTheVernacularNameGetsACapitalFirstLetter() {
        assertEquals(
            PlantNames(first = "Petit coquelicot", second = "papaver dubium", firstIsScientific = false),
            plantNames("  petit coquelicot ", " papaver dubium  ", PlantNameDisplay.BOTH),
        )
    }

    @Test
    fun aPlantWithoutAnyNameHasNoNames() {
        PlantNameDisplay.entries.forEach { assertNull(plantNames(null, " ", it), it.name) }
    }
}
