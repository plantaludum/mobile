package org.plantaludum.mobileapp.integration.harness

import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsNodeInteractionsProvider
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.v2.runComposeUiTest
import org.jetbrains.compose.resources.PluralStringResource
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

internal const val WAIT_TIMEOUT_MILLIS = 5_000L

/**
 * Runs one scenario on a fresh [TestApp] and closes it afterwards, which also fails the scenario
 * for an unexpected request or an unused reply. An [ambient] reply answers its route as often as
 * it is asked and is left out of the calls.
 */
@OptIn(ExperimentalTestApi::class)
internal fun integrationTest(
    vararg replies: Reply,
    failingImages: Set<String> = emptySet(),
    ambient: List<Reply> = emptyList(),
    scenario: IntegrationTestScope.() -> Unit,
) {
    TestApp(replies.toList(), failingImages, ambient).use { app ->
        runComposeUiTest { IntegrationTestScope(app, this).scenario() }
    }
}

/** The receiver of a scenario: the Compose finders, the [app] and the waits shared by scenarios. */
@OptIn(ExperimentalTestApi::class)
internal class IntegrationTestScope(
    val app: TestApp,
    val ui: ComposeUiTest,
) : SemanticsNodeInteractionsProvider by ui {
    val api get() = app.api

    private val requestedLabels = mutableStateListOf<StringResource>()
    private val labels = mutableStateMapOf<StringResource, String>()
    private val requestedPlurals = mutableStateListOf<Pair<PluralStringResource, Int>>()
    private val plurals = mutableStateMapOf<Pair<PluralStringResource, Int>, String>()

    /** Shows a production screen root inside the Koin context of [app]. Call it once. */
    fun setScreen(screen: @Composable () -> Unit) = ui.setContent {
        app.Content {
            // Labels are resolved inside the composition, so that they follow the same locale
            // as the screen under test whatever the language of the device.
            requestedLabels.forEach { resource -> key(resource) { labels[resource] = stringResource(resource) } }
            requestedPlurals.forEach { request ->
                key(request) { plurals[request] = pluralStringResource(request.first, request.second, request.second) }
            }
            screen()
        }
    }

    /** The translation of [resource] as the screen shows it. Needs [setScreen] first. */
    fun label(resource: StringResource): String {
        ui.runOnUiThread { if (resource !in requestedLabels) requestedLabels += resource }
        waitUntil { resource in labels }
        return labels.getValue(resource)
    }

    /** The translation of the plural [resource] for [quantity], as the screen shows it. Needs [setScreen] first. */
    fun label(resource: PluralStringResource, quantity: Int): String {
        val request = resource to quantity
        ui.runOnUiThread { if (request !in requestedPlurals) requestedPlurals += request }
        waitUntil { request in plurals }
        return plurals.getValue(request)
    }

    fun waitUntil(condition: () -> Boolean) = ui.waitUntil(timeoutMillis = WAIT_TIMEOUT_MILLIS, condition = condition)

    fun awaitText(text: String) {
        waitUntil { onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty() }
        onNodeWithText(text).assertIsDisplayed()
    }

    fun awaitText(resource: StringResource) = awaitText(label(resource))

    fun awaitNoText(text: String) = waitUntil { onAllNodesWithText(text).fetchSemanticsNodes().isEmpty() }

    /** Waits until the API has received [count] requests, then checks it received no more. */
    fun awaitCalls(count: Int) {
        waitUntil { api.calls.size >= count }
        check(api.calls.size == count) { "Expected $count requests, got ${api.calls}" }
    }
}
