package org.plantaludum.mobileapp.core.domain

import platform.Foundation.NSBundle

/** The marketing version of the app bundle, or an empty text when the bundle has none. */
fun installedAppVersion() = AppVersion {
    NSBundle.mainBundle.objectForInfoDictionaryKey("CFBundleShortVersionString") as? String ?: ""
}
