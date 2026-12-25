package org.plantaludum.mobileapp.integration.features.credits

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import org.plantaludum.mobileapp.app.shell.AppShell
import org.plantaludum.mobileapp.app.shell.drawer.DRAWER_SETTINGS_TAG
import org.plantaludum.mobileapp.core.ui.components.LIST_RETRY_TAG
import org.plantaludum.mobileapp.features.credits.presentation.components.CREDITS_BACK_TAG
import org.plantaludum.mobileapp.features.credits.presentation.credits.CREDITS_PHOTOS_TAG
import org.plantaludum.mobileapp.features.credits.presentation.`photo-credits`.PHOTO_CREDITS_ERROR_TAG
import org.plantaludum.mobileapp.features.credits.presentation.`photo-credits`.PHOTO_CREDITS_GBIF_TAG
import org.plantaludum.mobileapp.features.credits.presentation.`photo-credits`.photoSourceTag
import org.plantaludum.mobileapp.features.explore.presentation.feed.FEED_MENU_TAG
import org.plantaludum.mobileapp.features.settings.presentation.settings.SETTINGS_CREDITS_TAG
import org.plantaludum.mobileapp.integration.harness.FEED_PATH
import org.plantaludum.mobileapp.integration.harness.IntegrationTestScope
import org.plantaludum.mobileapp.integration.harness.Reply
import org.plantaludum.mobileapp.integration.harness.integrationTest
import org.plantaludum.mobileapp.integration.harness.pageJson
import plantaludum.shared.generated.resources.Res
import plantaludum.shared.generated.resources.photo_credits_error_title
import plantaludum.shared.generated.resources.photo_credits_explanation_attribution
import plantaludum.shared.generated.resources.photo_credits_sources
import plantaludum.shared.generated.resources.photo_credits_untitled_source
import kotlin.test.Test

private const val SOURCES_PATH = "/api/v1/observations/photo-sources?page=0&size=50"
private const val INATURALIST = "50c9509d-22c7-4a22-a47d-8c48425ef4a7"
private const val NEVER_READ = "0096dfc0-9925-47ef-9700-9b77814295f1"

private const val SOURCES_JSON = """
{
  "items": [
    {
      "datasetKey": "$INATURALIST",
      "title": "iNaturalist Research-grade Observations",
      "publisher": "iNaturalist.org",
      "doi": "10.15468/ab3s5x",
      "licenseType": "CC_BY_NC",
      "citation": "iNaturalist contributors (2026). Accessed via GBIF.org on 2026-12-25.",
      "url": "https://doi.org/10.15468/ab3s5x"
    },
    {"datasetKey": "$NEVER_READ", "url": "https://www.gbif.org/dataset/$NEVER_READ"}
  ],
  "page": 0,
  "size": 50,
  "totalElements": 2,
  "totalPages": 1
}
"""

class PhotoCreditsTest {

    private fun IntegrationTestScope.awaitTag(tag: String) {
        waitUntil { onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty() }
        onNodeWithTag(tag).assertIsDisplayed()
    }

    private fun IntegrationTestScope.tap(tag: String) {
        waitUntil { onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty() }
        onNodeWithTag(tag).performClick()
    }

    @Test
    fun aGuestOpensThePhotoCreditsFromTheSettingsSeesTheSourcesThenAnErrorWithoutTheApiAndRetries() {
        integrationTest(
            Reply(FEED_PATH, pageJson(emptyList())),
            Reply(SOURCES_PATH, SOURCES_JSON),
            Reply(SOURCES_PATH, offline = true),
            Reply(SOURCES_PATH, SOURCES_JSON),
        ) {
            setScreen { AppShell() }

            tap(FEED_MENU_TAG)
            tap(DRAWER_SETTINGS_TAG)
            waitUntil { onAllNodesWithTag(SETTINGS_CREDITS_TAG).fetchSemanticsNodes().isNotEmpty() }
            onNodeWithTag(SETTINGS_CREDITS_TAG).performScrollTo().performClick()
            tap(CREDITS_PHOTOS_TAG)

            // The guest has no token, and the sources are those of the API.
            awaitText(Res.string.photo_credits_explanation_attribution)
            awaitText(Res.string.photo_credits_sources)
            awaitText("iNaturalist Research-grade Observations")
            awaitText("iNaturalist.org · CC BY-NC")
            awaitText(label(Res.string.photo_credits_untitled_source).replace("%1\$s", NEVER_READ))
            awaitTag(photoSourceTag(INATURALIST))

            // Opened again while the API cannot be reached: nothing was kept, so the list is an error.
            tap(CREDITS_BACK_TAG)
            tap(CREDITS_PHOTOS_TAG)
            awaitText(Res.string.photo_credits_error_title)
            awaitTag(PHOTO_CREDITS_ERROR_TAG)
            awaitText(Res.string.photo_credits_explanation_attribution)
            awaitTag(PHOTO_CREDITS_GBIF_TAG)
            awaitNoText("iNaturalist Research-grade Observations")

            tap(LIST_RETRY_TAG)
            awaitText("iNaturalist Research-grade Observations")
            awaitNoText(label(Res.string.photo_credits_error_title))
        }
    }
}
