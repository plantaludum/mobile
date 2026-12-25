package org.plantaludum.mobileapp.features.credits.domain

import org.plantaludum.mobileapp.core.domain.Error

enum class LibraryError : Error {
    /** The list bundled with the app could not be read. */
    Unreadable,

    /** The list holds no library with the identifier asked for. */
    NotFound,
}
