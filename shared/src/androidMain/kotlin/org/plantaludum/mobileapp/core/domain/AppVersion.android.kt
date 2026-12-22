package org.plantaludum.mobileapp.core.domain

import android.content.Context

/** The `versionName` of the installed package, or an empty text when the system does not give it. */
fun installedAppVersion(context: Context) = AppVersion {
    runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull().orEmpty()
}
