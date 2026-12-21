package org.plantaludum.mobileapp.features.`quiz-play`.domain

import org.plantaludum.mobileapp.core.domain.DataError
import org.plantaludum.mobileapp.core.domain.EmptyResult

/** Photos remembered per plant. A photo seen before the latest ones counts as never seen. */
const val SEEN_PHOTO_LIMIT = 500

/**
 * The photos that games showed on this device, whatever the quiz and with or without an account,
 * so that a new game can ask for other ones.
 */
interface SeenPhotoRepository {
    /** Remembers that [photoId] of the plant [taxonId] was seen now. */
    suspend fun markSeen(taxonId: String, photoId: Long): EmptyResult<DataError.Local>

    /**
     * The photos seen of each plant of [taxonIds], at most [SEEN_PHOTO_LIMIT], from the oldest seen
     * to the latest. A plant without a seen photo has no entry. A failed read gives no photo,
     * because a game can start without this knowledge.
     */
    suspend fun seenPhotoIds(taxonIds: List<String>): Map<String, List<Long>>
}
