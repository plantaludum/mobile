package org.plantaludum.mobileapp.core.domain

/** The version name of the installed build, as the store shows it. Each platform reads its own. */
fun interface AppVersion {
    fun name(): String
}
