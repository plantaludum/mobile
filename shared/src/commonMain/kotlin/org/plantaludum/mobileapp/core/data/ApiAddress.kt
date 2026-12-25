package org.plantaludum.mobileapp.core.data

import org.plantaludum.mobileapp.config.BuildKonfig

/**
 * The address that loads [path], an address the API gives relative to its own root. Null for a
 * null or a blank [path]. An address that is already absolute is returned as it is.
 */
internal fun absoluteApiUrl(path: String?, baseUrl: String = BuildKonfig.API_BASE_URL): String? {
    val address = path?.trim().orEmpty()
    return when {
        address.isEmpty() -> null
        "://" in address -> address
        else -> baseUrl.trimEnd('/') + "/" + address.trimStart('/')
    }
}
