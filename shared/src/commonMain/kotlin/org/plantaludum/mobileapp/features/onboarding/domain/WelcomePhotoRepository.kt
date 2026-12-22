package org.plantaludum.mobileapp.features.onboarding.domain

import org.plantaludum.mobileapp.core.domain.DataError
import org.plantaludum.mobileapp.core.domain.Result

/** Number of photos the welcome grid shows. */
const val WELCOME_PHOTO_COUNT = 8

interface WelcomePhotoRepository {
    /**
     * The last draw kept on the device while it is less than 24 hours old, without a call.
     * Otherwise a new draw from the API, kept in place of the old one, or the old draw when the
     * call fails. The error only when the call fails and nothing is kept.
     */
    suspend fun getPhotos(): Result<List<WelcomePhoto>, DataError.Remote>
}
