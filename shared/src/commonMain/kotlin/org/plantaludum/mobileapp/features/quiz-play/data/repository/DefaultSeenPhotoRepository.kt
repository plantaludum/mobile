package org.plantaludum.mobileapp.features.`quiz-play`.data.repository

import co.touchlab.kermit.Logger
import kotlinx.coroutines.CancellationException
import org.plantaludum.mobileapp.core.database.game.SeenPhotoDao
import org.plantaludum.mobileapp.core.database.game.SeenPhotoEntity
import org.plantaludum.mobileapp.core.domain.DataError
import org.plantaludum.mobileapp.core.domain.EmptyResult
import org.plantaludum.mobileapp.core.domain.Result
import org.plantaludum.mobileapp.core.domain.TimeProvider
import org.plantaludum.mobileapp.features.`quiz-play`.domain.SEEN_PHOTO_LIMIT
import org.plantaludum.mobileapp.features.`quiz-play`.domain.SeenPhotoRepository

class DefaultSeenPhotoRepository(
    private val dao: SeenPhotoDao,
    private val timeProvider: TimeProvider,
) : SeenPhotoRepository {

    override suspend fun markSeen(taxonId: String, photoId: Long): EmptyResult<DataError.Local> =
        try {
            dao.markSeen(SeenPhotoEntity(photoId = photoId, taxonId = taxonId, seenAt = timeProvider.nowMillis()), SEEN_PHOTO_LIMIT)
            Result.Success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Logger.e(e) { "Could not remember the seen photo $photoId" }
            Result.Error(DataError.Local.UNKNOWN)
        }

    override suspend fun seenPhotoIds(taxonIds: List<String>): Map<String, List<Long>> =
        try {
            dao.getSeen(taxonIds).groupBy({ it.taxonId }, { it.photoId })
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Logger.e(e) { "Could not read the seen photos" }
            emptyMap()
        }
}
