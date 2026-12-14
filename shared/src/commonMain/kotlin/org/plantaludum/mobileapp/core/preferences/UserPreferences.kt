package org.plantaludum.mobileapp.core.preferences

import kotlinx.coroutines.flow.Flow

/** Display preferences of this device. They hold no account data, so sign-out keeps them. */
interface UserPreferences {
    /** Whether species cards show a photo; `true` until the user turns it off. */
    val showSpeciesPhotos: Flow<Boolean>

    suspend fun setShowSpeciesPhotos(show: Boolean)
}
