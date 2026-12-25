package org.plantaludum.mobileapp.features.credits.data

import org.plantaludum.api.sdk.model.PhotoSourceDtoOut
import org.plantaludum.mobileapp.core.domain.DataError
import org.plantaludum.mobileapp.core.domain.Result
import org.plantaludum.mobileapp.core.domain.map
import org.plantaludum.mobileapp.features.credits.domain.PHOTO_SOURCES_PAGE_SIZE
import org.plantaludum.mobileapp.features.credits.domain.PhotoSource
import org.plantaludum.mobileapp.features.credits.domain.PhotoSourcePage
import org.plantaludum.mobileapp.features.credits.domain.PhotoSourcesRepository

/**
 * Network only: the repository has no access to the database, so the list is never an old one and
 * never comes from the photos saved on the device.
 */
class DefaultPhotoSourcesRepository(
    private val remote: PhotoSourcesRemoteDataSource,
) : PhotoSourcesRepository {

    override suspend fun page(page: Int): Result<PhotoSourcePage, DataError.Remote> =
        remote.photoSources(page, PHOTO_SOURCES_PAGE_SIZE).map { answer ->
            PhotoSourcePage(answer.items.map { it.toPhotoSource() }, answer.totalPages)
        }
}

private fun PhotoSourceDtoOut.toPhotoSource() = PhotoSource(
    datasetKey = datasetKey,
    title = title?.trim()?.takeIf { it.isNotEmpty() },
    publisher = publisher?.trim()?.takeIf { it.isNotEmpty() },
    licenseType = licenseType?.takeIf { it.isNotBlank() },
    url = url,
)
