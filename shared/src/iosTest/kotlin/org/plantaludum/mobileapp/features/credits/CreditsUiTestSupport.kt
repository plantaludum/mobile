package org.plantaludum.mobileapp.features.credits

import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.SemanticsPropertyKey
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsNodeInteraction

/** What a screen reader reads on a node: its texts, then its descriptions. */
internal fun SemanticsNodeInteraction.spoken(): List<String> = fetchSemanticsNode().config.let { config ->
    config.getOrNull(SemanticsProperties.Text).orEmpty().map { it.text } + config.getOrNull(SemanticsProperties.ContentDescription).orEmpty()
}

internal fun SemanticsNodeInteraction.has(key: SemanticsPropertyKey<*>) = key in fetchSemanticsNode().config

internal fun SemanticsNodeInteraction.top(): Float = fetchSemanticsNode().positionInRoot.y

/** Stands for the browser: keeps the addresses it was asked to open. */
internal class RecordingUriHandler : UriHandler {
    val opened = mutableListOf<String>()

    override fun openUri(uri: String) {
        opened += uri
    }
}
