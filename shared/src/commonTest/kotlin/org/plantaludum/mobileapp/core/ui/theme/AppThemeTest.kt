package org.plantaludum.mobileapp.core.ui.theme

import org.plantaludum.mobileapp.core.preferences.Appearance
import kotlin.test.Test
import kotlin.test.assertEquals

class AppThemeTest {

    @Test
    fun onlyTheSystemAppearanceFollowsThePhone() {
        val dark = Appearance.entries.associateWith { it.isDark(systemIsDark = false) to it.isDark(systemIsDark = true) }

        assertEquals(
            mapOf(
                Appearance.System to (false to true),
                Appearance.Light to (false to false),
                Appearance.Dark to (true to true),
            ),
            dark,
        )
    }
}
