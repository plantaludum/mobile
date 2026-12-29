package org.plantaludum.mobileapp.core.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.uikit.LocalUIViewController
import org.plantaludum.mobileapp.core.preferences.Appearance
import platform.UIKit.UIUserInterfaceStyle

@Composable
internal actual fun SystemBarsAppearance(appearance: Appearance, darkTheme: Boolean) {
    val controller = LocalUIViewController.current
    LaunchedEffect(controller, appearance) {
        // The first composition can run before the view is in a window.
        while (controller.view.window == null) withFrameNanos { }
        // On the root controller of the window: the status bar follows it, and not the controller
        // of Compose, which SwiftUI hosts. Not on the window, which would also force the style of
        // the browser page of the sign-in.
        controller.view.window?.rootViewController?.overrideUserInterfaceStyle = when (appearance) {
            Appearance.System -> UIUserInterfaceStyle.UIUserInterfaceStyleUnspecified
            Appearance.Light -> UIUserInterfaceStyle.UIUserInterfaceStyleLight
            Appearance.Dark -> UIUserInterfaceStyle.UIUserInterfaceStyleDark
        }
    }
}
