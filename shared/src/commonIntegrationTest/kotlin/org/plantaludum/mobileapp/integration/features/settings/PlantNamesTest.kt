package org.plantaludum.mobileapp.integration.features.settings

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.jetbrains.compose.resources.StringResource
import org.plantaludum.mobileapp.app.shell.AppShell
import org.plantaludum.mobileapp.app.shell.TopLevelDestination
import org.plantaludum.mobileapp.core.preferences.PlantNameDisplay
import org.plantaludum.mobileapp.features.settings.presentation.settings.SETTINGS_PLANT_NAMES_TAG
import org.plantaludum.mobileapp.features.settings.presentation.settings.settingsPlantNamesTag
import org.plantaludum.mobileapp.integration.harness.FEED_PATH
import org.plantaludum.mobileapp.integration.harness.IntegrationTestScope
import org.plantaludum.mobileapp.integration.harness.Reply
import org.plantaludum.mobileapp.integration.harness.integrationTest
import org.plantaludum.mobileapp.integration.harness.openSettings
import org.plantaludum.mobileapp.integration.harness.pageJson
import org.plantaludum.mobileapp.integration.harness.tapTab
import plantaludum.shared.generated.resources.Res
import plantaludum.shared.generated.resources.settings_cd_close
import plantaludum.shared.generated.resources.settings_plant_names_both
import plantaludum.shared.generated.resources.settings_plant_names_common
import plantaludum.shared.generated.resources.settings_plant_names_scientific
import kotlin.test.Test
import kotlin.test.assertEquals

private const val VERNACULAR = "Gentiane jaune"
private const val SCIENTIFIC = "Gentiana lutea"

// The API serves the vernacular name without a capital first letter, which the app adds.
private val FEED = pageJson(
    listOf(
        """{"type":"QUIZ","quiz":{"id":"q1","name":"Flore des Alpes","type":"USER_REGISTERED","visibility":"GLOBAL",""" +
            """"createdAt":"1969-12-01T10:00:00","updatedAt":"1969-12-31T10:00:00","species":[{"taxonId":"2","observationIds":[],""" +
            """"taxon":{"id":"2","scientificName":"$SCIENTIFIC","vernacularName":"gentiane jaune","classification":{}}}]}}""",
    ),
)

@OptIn(ExperimentalTestApi::class)
class PlantNamesTest {

    /** Opens the settings from the profile, chooses [display] while [current] is selected, and goes back to Explore. */
    private fun IntegrationTestScope.choose(display: PlantNameDisplay, label: StringResource, current: PlantNameDisplay, currentLabel: StringResource) {
        openSettings()
        awaitText(currentLabel)
        onNodeWithTag(SETTINGS_PLANT_NAMES_TAG).performScrollTo().performClick()
        waitUntil { onAllNodesWithTag(settingsPlantNamesTag(display)).fetchSemanticsNodes().isNotEmpty() }
        onNodeWithTag(settingsPlantNamesTag(current)).assertIsSelected()
        onNodeWithTag(settingsPlantNamesTag(display)).assertIsNotSelected().performClick()

        waitUntil { onAllNodesWithTag(settingsPlantNamesTag(display)).fetchSemanticsNodes().isEmpty() }
        awaitText(label)
        assertEquals(
            display.name,
            runBlocking { app.get<DataStore<Preferences>>().data.first() }[stringPreferencesKey("plant_name_display")],
        )
        onNodeWithContentDescription(label(Res.string.settings_cd_close)).performClick()
        tapTab(TopLevelDestination.Explore)
    }

    @Test
    fun aGuestChoosesScientificNamesThenCommonNamesAndTheQuizCardsOfExploreFollowWithoutANewLoad() =
        integrationTest(Reply(FEED_PATH, FEED)) {
            setScreen { AppShell() }
            awaitText(VERNACULAR)
            awaitText(SCIENTIFIC)

            choose(PlantNameDisplay.SCIENTIFIC, Res.string.settings_plant_names_scientific, PlantNameDisplay.BOTH, Res.string.settings_plant_names_both)

            awaitText(SCIENTIFIC)
            awaitNoText(VERNACULAR)
            // The feed is the one loaded when the app opened.
            awaitCalls(1)

            choose(PlantNameDisplay.COMMON, Res.string.settings_plant_names_common, PlantNameDisplay.SCIENTIFIC, Res.string.settings_plant_names_scientific)

            awaitText(VERNACULAR)
            awaitNoText(SCIENTIFIC)
            awaitCalls(1)
        }
}
