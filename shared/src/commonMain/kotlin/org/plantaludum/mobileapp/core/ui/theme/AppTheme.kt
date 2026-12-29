package org.plantaludum.mobileapp.core.ui.theme

import org.plantaludum.mobileapp.core.preferences.Appearance

/** Whether the app is dark. The only place that turns the choice of the user into a theme. */
fun Appearance.isDark(systemIsDark: Boolean): Boolean = when (this) {
    Appearance.System -> systemIsDark
    Appearance.Light -> false
    Appearance.Dark -> true
}
