package org.plantaludum.mobileapp.core.domain

/** Why a list could not be loaded, for a screen that words a missing connection apart from the rest. */
enum class LoadFailure { NO_CONNECTION, OTHER }

fun DataError.toLoadFailure(): LoadFailure =
    if (this == DataError.Remote.NO_INTERNET) LoadFailure.NO_CONNECTION else LoadFailure.OTHER
