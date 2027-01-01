package org.plantaludum.mobileapp.integration.features.`species-detail`

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performSemanticsAction
import org.plantaludum.mobileapp.app.shell.AppShell
import org.plantaludum.mobileapp.features.explore.presentation.feed.FEED_LIST_TAG
import org.plantaludum.mobileapp.features.`species-detail`.presentation.`species-detail`.SPECIES_BACK_TAG
import org.plantaludum.mobileapp.features.`species-detail`.presentation.`species-detail`.SPECIES_HERO_PHOTO_TAG
import org.plantaludum.mobileapp.features.`species-detail`.presentation.`species-detail`.SPECIES_KEY_FACT_TAG
import org.plantaludum.mobileapp.features.`species-detail`.presentation.`species-detail`.SPECIES_PHOTO_COUNT_TAG
import org.plantaludum.mobileapp.features.`species-detail`.presentation.`species-detail`.SPECIES_SCROLL_TAG
import org.plantaludum.mobileapp.features.`species-detail`.presentation.`species-detail`.SPECIES_SUBTITLE_TAG
import org.plantaludum.mobileapp.features.`species-detail`.presentation.`species-detail`.components.SPECIES_FOOTER_TAG
import org.plantaludum.mobileapp.features.`species-detail`.presentation.`species-detail`.components.SPECIES_LINE_TAG
import org.plantaludum.mobileapp.features.`species-detail`.presentation.`species-detail`.components.SPECIES_RANK_TAG
import org.plantaludum.mobileapp.features.`species-detail`.presentation.`species-detail`.components.SPECIES_SECTION_TAG
import org.plantaludum.mobileapp.features.`species-detail`.presentation.`species-detail`.components.SPECIES_SOURCES_SHEET_TAG
import org.plantaludum.mobileapp.features.`species-detail`.presentation.`species-detail`.components.SPECIES_SOURCES_STATE_TAG
import org.plantaludum.mobileapp.features.`species-detail`.presentation.`species-detail`.components.SPECIES_SOURCE_TAG
import org.plantaludum.mobileapp.features.`species-detail`.presentation.`species-detail`.components.SPECIES_VERIFIED_LEGEND_TAG
import org.plantaludum.mobileapp.features.`species-detail`.presentation.`species-detail`.components.SpeciesSection
import org.plantaludum.mobileapp.features.`species-detail`.presentation.`species-gallery`.GALLERY_COUNT_TAG
import org.plantaludum.mobileapp.features.`species-detail`.presentation.`species-gallery`.GALLERY_CREDIT_TAG
import org.plantaludum.mobileapp.features.`species-detail`.presentation.`species-gallery`.GALLERY_DATE_TAG
import org.plantaludum.mobileapp.features.`species-detail`.presentation.`species-gallery`.GALLERY_FULL_SCREEN_CLOSE_TAG
import org.plantaludum.mobileapp.features.`species-detail`.presentation.`species-gallery`.GALLERY_FULL_SCREEN_TAG
import org.plantaludum.mobileapp.features.`species-detail`.presentation.`species-gallery`.GALLERY_GRID_TAG
import org.plantaludum.mobileapp.features.`species-detail`.presentation.`species-gallery`.GALLERY_LAYOUT_TOGGLE_TAG
import org.plantaludum.mobileapp.features.`species-detail`.presentation.`species-gallery`.GALLERY_LIST_TAG
import org.plantaludum.mobileapp.features.`species-detail`.presentation.`species-gallery`.GALLERY_PLACE_TAG
import org.plantaludum.mobileapp.features.`species-detail`.presentation.`species-gallery`.GALLERY_POSITION_TAG
import org.plantaludum.mobileapp.features.`species-detail`.presentation.`species-gallery`.GALLERY_TITLE_TAG
import org.plantaludum.mobileapp.features.`species-detail`.presentation.`species-gallery`.galleryPhotoTag
import org.plantaludum.mobileapp.integration.features.shell.awaitNoTag
import org.plantaludum.mobileapp.integration.features.shell.awaitTag
import org.plantaludum.mobileapp.integration.harness.FEED_PATH
import org.plantaludum.mobileapp.integration.harness.Reply
import org.plantaludum.mobileapp.integration.harness.integrationTest
import org.plantaludum.mobileapp.integration.harness.pageJson
import org.plantaludum.mobileapp.integration.harness.speciesDetailReplies
import org.plantaludum.mobileapp.integration.harness.taxonPath
import org.plantaludum.mobileapp.integration.harness.taxonPhotoJson
import org.plantaludum.mobileapp.integration.harness.taxonPhotosJson
import org.plantaludum.mobileapp.integration.harness.taxonPhotosPath
import org.plantaludum.mobileapp.integration.harness.vernacularNamesJson
import plantaludum.shared.generated.resources.Res
import plantaludum.shared.generated.resources.favorites_cd_back
import plantaludum.shared.generated.resources.species_gallery_position
import plantaludum.shared.generated.resources.species_photo_count
import plantaludum.shared.generated.resources.species_state_unverified
import plantaludum.shared.generated.resources.species_verified_count
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

private const val QUIZ_NAME = "Fleurs des champs"
private const val LOCALITY = "Camargue"

private val FEED = pageJson(
    listOf(
        """{"type":"QUIZ","quiz":{"id":"q1","name":"$QUIZ_NAME","type":"USER_REGISTERED","visibility":"GLOBAL",""" +
            """"createdAt":"1969-12-01T10:00:00","updatedAt":"1969-12-31T10:00:00",""" +
            """"species":[{"taxonId":"$COQUELICOT","observationIds":[],"taxon":$COQUELICOT_TAXON}]}}""",
    ),
)

// The most recent first, as the API orders them. The last one has no place.
private val PHOTOS = taxonPhotosJson(
    listOf(
        taxonPhotoJson(3, "Ana", "1969-06-03", locality = LOCALITY),
        taxonPhotoJson(2, "Bea", "1969-06-02", locality = "Luberon"),
        taxonPhotoJson(1, "Cléo", "1969-06-01"),
    ),
)

private val NAMES = vernacularNamesJson(COQUELICOT, "fr" to listOf("Coquelicot", "Ponceau"), "en" to listOf("Common poppy"))

@OptIn(ExperimentalTestApi::class)
class SpeciesDetailFromQuizCardTest {

    @Test
    fun aGuestOpensASpeciesFromAQuizCardReadsItsSheetAndItsSourcesBrowsesItsGalleryAndComesBackToTheFeed() = integrationTest(
        *(
            listOf(Reply(FEED_PATH, FEED)) +
                speciesDetailReplies(COQUELICOT, COQUELICOT_TAXON, NAMES, COQUELICOT_DESCRIPTION, PHOTOS) +
                // The gallery names itself with the taxon and reads the first page of the photos itself.
                Reply(taxonPath(COQUELICOT), COQUELICOT_TAXON) +
                Reply(taxonPhotosPath(COQUELICOT), PHOTOS)
            ).toTypedArray(),
    ) {
        app.storeConsent(true)
        setScreen { AppShell() }

        awaitText(QUIZ_NAME)
        onNodeWithText(COQUELICOT_NAME).performClick()

        awaitTag(SPECIES_SCROLL_TAG)
        awaitNoTag(FEED_LIST_TAG)
        awaitText(COQUELICOT_NAME)
        onNodeWithTag(SPECIES_SUBTITLE_TAG).assertTextContains(COQUELICOT_SCIENTIFIC_NAME, substring = true)
        onNodeWithTag(SPECIES_SUBTITLE_TAG).assertTextContains(COQUELICOT_FAMILY, substring = true)
        awaitTag(SPECIES_HERO_PHOTO_TAG)
        // The count is a part of the photo, which is one button.
        onNodeWithTag(SPECIES_PHOTO_COUNT_TAG, useUnmergedTree = true).assertTextEquals(label(Res.plurals.species_photo_count, 3))
        awaitCalls(5)

        // Every section of a full sheet, with the three key facts and the footer of a description.
        SpeciesSection.entries.forEach { awaitTag(SPECIES_SECTION_TAG + it.name) }
        assertEquals(3, onAllNodesWithTag(SPECIES_KEY_FACT_TAG).fetchSemanticsNodes().size)
        assertEquals(4, onAllNodesWithTag(SPECIES_RANK_TAG).fetchSemanticsNodes().size)
        onNode(hasTestTag(SPECIES_RANK_TAG) and hasText(COQUELICOT_CANONICAL_NAME)).assertExists()
        onNodeWithTag(SPECIES_VERIFIED_LEGEND_TAG).assertExists()
        val verifiedCount = label(Res.string.species_verified_count)
            .replace("%1\$d", "$DESCRIPTION_VERIFIED_VALUES").replace("%2\$d", "$DESCRIPTION_VALUES")
        onNode(hasAnyAncestor(hasTestTag(SPECIES_FOOTER_TAG)) and hasText(verifiedCount, substring = true)).assertExists()

        onNode(hasTestTag(SPECIES_LINE_TAG) and hasText(LIGHT_LABEL)).performScrollTo().performClick()
        awaitTag(SPECIES_SOURCES_SHEET_TAG)
        onNodeWithTag(SPECIES_SOURCES_STATE_TAG).assertTextEquals(label(Res.string.species_state_unverified))
        onNode(hasTestTag(SPECIES_SOURCE_TAG) and hasText(LIGHT_SOURCE)).assertExists()
        onNode(SemanticsMatcher.keyIsDefined(SemanticsActions.Dismiss)).performSemanticsAction(SemanticsActions.Dismiss)
        awaitNoTag(SPECIES_SOURCES_SHEET_TAG)

        onNodeWithTag(SPECIES_HERO_PHOTO_TAG).performScrollTo().performClick()
        awaitTag(GALLERY_GRID_TAG)
        awaitNoTag(SPECIES_SCROLL_TAG)
        onNodeWithTag(GALLERY_TITLE_TAG).assertTextEquals(COQUELICOT_NAME)
        onNodeWithTag(GALLERY_COUNT_TAG).assertTextEquals(label(Res.plurals.species_photo_count, 3))
        listOf("Ana", "Bea", "Cléo").forEach { onNode(hasTestTag(GALLERY_CREDIT_TAG) and hasText(it, substring = true)).assertExists() }
        awaitCalls(7)

        onNodeWithTag(GALLERY_LAYOUT_TOGGLE_TAG).performClick()
        awaitTag(GALLERY_LIST_TAG)
        awaitNoTag(GALLERY_GRID_TAG)
        awaitTag(GALLERY_DATE_TAG)
        onNode(hasTestTag(GALLERY_PLACE_TAG) and hasText(LOCALITY, substring = true)).assertExists()

        onNodeWithTag(GALLERY_LIST_TAG).performScrollToNode(hasTestTag(galleryPhotoTag(1)))
        onNodeWithTag(galleryPhotoTag(1)).performClick()
        awaitTag(GALLERY_FULL_SCREEN_TAG)
        val position = label(Res.string.species_gallery_position).replace("%1\$d", "2").replace("%2\$d", "3")
        onNodeWithTag(GALLERY_POSITION_TAG).assertTextEquals(position)
        onNode(hasAnyAncestor(hasTestTag(GALLERY_FULL_SCREEN_TAG)) and hasText("Bea", substring = true)).assertExists()

        // Each step back shows the screen under it as it was, without a new request.
        onNodeWithTag(GALLERY_FULL_SCREEN_CLOSE_TAG).performClick()
        awaitNoTag(GALLERY_FULL_SCREEN_TAG)
        awaitTag(GALLERY_LIST_TAG)
        onNodeWithContentDescription(label(Res.string.favorites_cd_back)).performClick()
        awaitTag(SPECIES_SCROLL_TAG)
        awaitNoTag(GALLERY_LIST_TAG)
        onNodeWithTag(SPECIES_BACK_TAG).performClick()
        awaitTag(FEED_LIST_TAG)
        awaitNoTag(SPECIES_SCROLL_TAG)
        awaitText(QUIZ_NAME)
        awaitCalls(7)

        val screens = listOf("explore", "species_detail", "species_gallery", "species_detail", "explore")
        waitUntil { app.analytics.screens.size >= screens.size }
        assertEquals(screens, app.analytics.screens)
        // Neither the id nor a name of the species leaves the device.
        val sent = app.analytics.calls.toString()
        listOf(COQUELICOT, COQUELICOT_NAME, COQUELICOT_CANONICAL_NAME).forEach { assertFalse(it in sent, "$it in $sent") }
    }
}
