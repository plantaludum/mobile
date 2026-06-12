package org.plantaludum.mobileapp.core.auth.browser

import platform.UIKit.UIApplication
import platform.UIKit.UIViewController
import platform.UIKit.UIWindow

/**
 * Returns the view controller AppAuth should present the authorization session
 * from: the top-most presented controller of the foreground key window.
 */
fun topViewController(): UIViewController {
    val keyWindow = UIApplication.sharedApplication.windows
        .filterIsInstance<UIWindow>()
        .firstOrNull { it.isKeyWindow() }
        ?: error("No key window available for authentication")

    var controller = keyWindow.rootViewController
        ?: error("No root view controller available for authentication")
    while (controller.presentedViewController != null) {
        controller = controller.presentedViewController!!
    }
    return controller
}