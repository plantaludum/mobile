package org.plantaludum.mobileapp.core.ui.theme

import androidx.compose.runtime.Composable
import org.plantaludum.mobileapp.core.preferences.Appearance

/**
 * Keeps what the system draws over the app, the status bar and the navigation bar, readable on
 * the theme of the app. [darkTheme] is the theme that [appearance] gives with the setting of the
 * phone. iOS needs [appearance] itself: forcing a style there also changes the setting that the
 * app reads, so with [Appearance.System] nothing may be forced.
 */
@Composable
internal expect fun SystemBarsAppearance(appearance: Appearance, darkTheme: Boolean)
