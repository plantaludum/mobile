package org.plantaludum.mobileapp.integration.harness

import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelected
import androidx.compose.ui.test.performClick
import org.plantaludum.mobileapp.app.shell.TopLevelDestination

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
