package org.plantaludum.mobileapp.integration.harness

import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelected
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.performClick
import org.plantaludum.mobileapp.app.shell.TopLevelDestination
import org.plantaludum.mobileapp.features.settings.presentation.settings.SETTINGS_ACCOUNT_CARD_TAG
import plantaludum.shared.generated.resources.Res
import plantaludum.shared.generated.resources.profile_cd_settings

// The role tells the item of the bar from the title of the screen, which has the same text.
private fun IntegrationTestScope.isItemOf(tab: TopLevelDestination): SemanticsMatcher =
    SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab) and hasText(label(tab.labelRes))

/** Taps [tab] in the bottom bar of the app shell. */
internal fun IntegrationTestScope.tapTab(tab: TopLevelDestination) {
    onNode(isItemOf(tab)).performClick()
}

/** Waits until [tab] is the selected one in the bottom bar of the app shell. */
internal fun IntegrationTestScope.awaitSelectedTab(tab: TopLevelDestination) {
    val selectedItem = isItemOf(tab) and isSelected()
    waitUntil { onAllNodes(selectedItem).fetchSemanticsNodes().isNotEmpty() }
}

/** Opens the Settings screen from the profile, its only way in. */
internal fun IntegrationTestScope.openSettings() {
    tapTab(TopLevelDestination.Profile)
    val settings = hasContentDescription(label(Res.string.profile_cd_settings))
    waitUntil { onAllNodes(settings).fetchSemanticsNodes().isNotEmpty() }
    onNode(settings).performClick()
    waitUntil { onAllNodesWithTag(SETTINGS_ACCOUNT_CARD_TAG).fetchSemanticsNodes().isNotEmpty() }
}

/** Waits until the bottom bar is gone. */
internal fun IntegrationTestScope.awaitNoNavigationBar() {
    val items = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab)
    waitUntil { onAllNodes(items).fetchSemanticsNodes().isEmpty() }
}
