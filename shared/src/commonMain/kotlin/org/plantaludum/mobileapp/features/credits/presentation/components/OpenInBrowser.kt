package org.plantaludum.mobileapp.features.credits.presentation.components

import androidx.compose.ui.platform.UriHandler

/**
 * Opens [url] in the browser. A device without an app for the address makes the handler throw:
 * the tap then does nothing, and the app stays on its page.
 */
internal fun UriHandler.openInBrowser(url: String) {
    try {
        openUri(url)
    } catch (_: IllegalArgumentException) {
    }
}
