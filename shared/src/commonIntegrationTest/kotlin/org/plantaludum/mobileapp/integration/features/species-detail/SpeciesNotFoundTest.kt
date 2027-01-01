package org.plantaludum.mobileapp.integration.features.`species-detail`

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import org.plantaludum.mobileapp.features.`species-detail`.presentation.`species-detail`.SPECIES_NOT_FOUND_BACK_TAG
import org.plantaludum.mobileapp.features.`species-detail`.presentation.`species-detail`.SPECIES_SCROLL_TAG
import org.plantaludum.mobileapp.features.`species-detail`.presentation.`species-detail`.SpeciesDetailScreenRoot
import org.plantaludum.mobileapp.integration.harness.integrationTest
import org.plantaludum.mobileapp.integration.harness.taxonNotFoundReply
import plantaludum.shared.generated.resources.Res
import plantaludum.shared.generated.resources.feed_retry
import plantaludum.shared.generated.resources.species_detail_not_found
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private const val UNKNOWN_TAXON = "ZZZZZ"

@OptIn(ExperimentalTestApi::class)
class SpeciesNotFoundTest {

    @Test
    fun aSpeciesThatTheApiDoesNotKnowShowsTheNotFoundStateWithABackButtonAndNoRetry() = integrationTest(taxonNotFoundReply(UNKNOWN_TAXON)) {
        var backs = 0
        setScreen { SpeciesDetailScreenRoot(taxonId = UNKNOWN_TAXON, onBack = { backs++ }) }

        awaitText(Res.string.species_detail_not_found)
        assertTrue(onAllNodesWithText(label(Res.string.feed_retry)).fetchSemanticsNodes().isEmpty())
        assertTrue(onAllNodesWithTag(SPECIES_SCROLL_TAG).fetchSemanticsNodes().isEmpty())

        onNodeWithTag(SPECIES_NOT_FOUND_BACK_TAG).performClick()

        waitUntil { backs == 1 }
        // The names, the description and the photos of a species that does not exist are not asked for.
        awaitCalls(1)
        assertEquals(1, backs)
    }
}
