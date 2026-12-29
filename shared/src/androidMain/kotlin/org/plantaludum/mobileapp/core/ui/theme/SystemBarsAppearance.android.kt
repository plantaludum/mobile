package org.plantaludum.mobileapp.core.ui.theme

import android.graphics.Color
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.LocalActivity
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import org.plantaludum.mobileapp.core.preferences.Appearance

// The default scrims of enableEdgeToEdge, which the library keeps private. Android draws them
// behind the buttons of the navigation bar up to version 9 only.
private val LightScrim = Color.argb(0xe6, 0xFF, 0xFF, 0xFF)
private val DarkScrim = Color.argb(0x80, 0x1b, 0x1b, 0x1b)

@Composable
internal actual fun SystemBarsAppearance(appearance: Appearance, darkTheme: Boolean) {
    // Null in a preview.
    val activity = LocalActivity.current as? ComponentActivity ?: return
    SideEffect {
        // Called again rather than changing the colour of the icons alone: up to Android 9 the
        // scrim of the navigation bar also comes from the setting of the phone, and light icons
        // would be lost on a light scrim.
        activity.enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { darkTheme },
            navigationBarStyle = SystemBarStyle.auto(LightScrim, DarkScrim) { darkTheme },
        )
    }
}
