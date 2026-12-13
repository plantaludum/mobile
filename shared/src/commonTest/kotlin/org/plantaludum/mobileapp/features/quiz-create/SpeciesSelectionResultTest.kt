package org.plantaludum.mobileapp.features.`quiz-create`

import org.plantaludum.mobileapp.features.`quiz-create`.domain.DraftSpecies
import org.plantaludum.mobileapp.features.`quiz-create`.presentation.SpeciesSelectionResult
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class SpeciesSelectionResultTest {

    @Test
    fun aSelectionSurvivesTheRoundTripInOrder() {
        val selection = listOf(DraftSpecies("4", "Coquelicot", "Papaver rhoeas L."), DraftSpecies("1", null, "Alcea rosea L."))

        assertEquals(selection, SpeciesSelectionResult.decode(SpeciesSelectionResult.encode(selection)))
    }

    @Test
    fun anUnreadableValueAddsNothing() {
        assertNull(SpeciesSelectionResult.decode("not json"))
    }
}
