package org.plantaludum.mobileapp.features.credits.domain

import org.plantaludum.mobileapp.core.domain.Result

/** The libraries of the installed app, read from the list that the build bundles with it. */
interface LibraryRepository {
    /** The libraries of the current platform, ordered by name without regard to case. */
    suspend fun libraries(): Result<List<Library>, LibraryError>

    suspend fun library(id: String): Result<Library, LibraryError>
}
