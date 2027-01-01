package org.plantaludum.mobileapp.integration.features.`species-detail`

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import org.plantaludum.mobileapp.features.`species-detail`.presentation.`species-detail`.SPECIES_HERO_EMPTY_TAG
import org.plantaludum.mobileapp.features.`species-detail`.presentation.`species-detail`.SPECIES_HERO_PHOTO_TAG
import org.plantaludum.mobileapp.features.`species-detail`.presentation.`species-detail`.SPECIES_KEY_FACT_TAG
import org.plantaludum.mobileapp.features.`species-detail`.presentation.`species-detail`.SPECIES_PARTS_RETRY_TAG
import org.plantaludum.mobileapp.features.`species-detail`.presentation.`species-detail`.SPECIES_SHORTCUT_TAG
import org.plantaludum.mobileapp.features.`species-detail`.presentation.`species-detail`.SPECIES_SUBTITLE_TAG
import org.plantaludum.mobileapp.features.`species-detail`.presentation.`species-detail`.SpeciesDetailScreenRoot
import org.plantaludum.mobileapp.features.`species-detail`.presentation.`species-detail`.components.SPECIES_FOOTER_TAG
import org.plantaludum.mobileapp.features.`species-detail`.presentation.`species-detail`.components.SPECIES_NAMES_GROUP_TAG
import org.plantaludum.mobileapp.features.`species-detail`.presentation.`species-detail`.components.SPECIES_RANK_TAG
import org.plantaludum.mobileapp.features.`species-detail`.presentation.`species-detail`.components.SPECIES_SECTION_TAG
import org.plantaludum.mobileapp.features.`species-detail`.presentation.`species-detail`.components.SPECIES_VERIFIED_LEGEND_TAG
import org.plantaludum.mobileapp.features.`species-detail`.presentation.`species-detail`.components.SpeciesSection
import org.plantaludum.mobileapp.integration.features.shell.awaitTag
import org.plantaludum.mobileapp.integration.harness.integrationTest
import org.plantaludum.mobileapp.integration.harness.speciesDetailReplies
import org.plantaludum.mobileapp.integration.harness.vernacularNamesJson
import plantaludum.shared.generated.resources.Res
import plantaludum.shared.generated.resources.species_source_classification
import plantaludum.shared.generated.resources.species_source_description
import plantaludum.shared.generated.resources.species_source_photos
import kotlin.test.Test
import kotlin.test.assertEquals

private val NAMES = vernacularNamesJson(COQUELICOT, "fr" to listOf("Coquelicot", "Ponceau"), "en" to listOf("Common poppy"))

@OptIn(ExperimentalTestApi::class)
class SpeciesWithoutDescriptionTest {

    @Test
    fun aSpeciesWithoutADescriptionShowsItsHeaderItsClassificationAndItsNamesOnly() = integrationTest(
        // The description is the 200 without sections of a taxon that has none, and the species has no photo.
        *speciesDetailReplies(COQUELICOT, COQUELICOT_TAXON, names = NAMES).toTypedArray(),
    ) {
        setScreen { SpeciesDetailScreenRoot(taxonId = COQUELICOT) }

        awaitText(COQUELICOT_NAME)
        onNodeWithTag(SPECIES_SUBTITLE_TAG).assertTextContains(COQUELICOT_SCIENTIFIC_NAME, substring = true)
        onNodeWithTag(SPECIES_SUBTITLE_TAG).assertTextContains(COQUELICOT_FAMILY, substring = true)
        awaitTag(SPECIES_HERO_EMPTY_TAG)
        awaitTag(SPECIES_SECTION_TAG + SpeciesSection.OTHER_NAMES.name)
        awaitCalls(4)

        val shown = setOf(SpeciesSection.CLASSIFICATION, SpeciesSection.OTHER_NAMES)
        SpeciesSection.entries.forEach { section ->
            val nodes = onAllNodesWithTag(SPECIES_SECTION_TAG + section.name).fetchSemanticsNodes()
            assertEquals(if (section in shown) 1 else 0, nodes.size, section.name)
        }
        SpeciesSection.shortcuts.forEach { section ->
            val nodes = onAllNodesWithTag(SPECIES_SHORTCUT_TAG + section.name).fetchSemanticsNodes()
            assertEquals(if (section == SpeciesSection.CLASSIFICATION) 1 else 0, nodes.size, section.name)
        }
        assertEquals(4, onAllNodesWithTag(SPECIES_RANK_TAG).fetchSemanticsNodes().size)
        onNode(hasTestTag(SPECIES_RANK_TAG) and hasText(COQUELICOT_CANONICAL_NAME)).assertExists()
        assertEquals(2, onAllNodesWithTag(SPECIES_NAMES_GROUP_TAG).fetchSemanticsNodes().size)
        onNode(hasTestTag(SPECIES_NAMES_GROUP_TAG) and hasText("Coquelicot, Ponceau")).assertExists()

        // Nothing stands for what the species does not have: no photo to open, no fact, no mark, no retry.
        listOf(SPECIES_HERO_PHOTO_TAG, SPECIES_KEY_FACT_TAG, SPECIES_VERIFIED_LEGEND_TAG, SPECIES_PARTS_RETRY_TAG).forEach { tag ->
            assertEquals(0, onAllNodesWithTag(tag).fetchSemanticsNodes().size, tag)
        }
        val inFooter = hasAnyAncestor(hasTestTag(SPECIES_FOOTER_TAG))
        onNode(inFooter and hasText(label(Res.string.species_source_photos))).assertExists()
        onNode(inFooter and hasText(label(Res.string.species_source_classification))).assertExists()
        onNode(inFooter and hasText(label(Res.string.species_source_description), substring = true)).assertDoesNotExist()
    }
}
