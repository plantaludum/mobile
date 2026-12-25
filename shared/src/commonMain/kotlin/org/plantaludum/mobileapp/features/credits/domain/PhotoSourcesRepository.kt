package org.plantaludum.mobileapp.features.credits.domain

import org.plantaludum.mobileapp.core.domain.DataError
import org.plantaludum.mobileapp.core.domain.Result

interface PhotoSourcesRepository {
    /** The page [page], from 0, of [PHOTO_SOURCES_PAGE_SIZE] sources, in the order of the server. */
    suspend fun page(page: Int): Result<PhotoSourcePage, DataError.Remote>
}
