package org.plantaludum.mobileapp.core.preferences

import kotlinx.coroutines.flow.Flow

/** Preferences of this device. They hold no account data, so sign-out keeps them. */
interface UserPreferences {
    /** Whether species cards show a photo; `true` until the user turns it off. */
    val showSpeciesPhotos: Flow<Boolean>

    suspend fun setShowSpeciesPhotos(show: Boolean)

    /**
     * Settings of the last game started, as text written by the game feature; null before the
     * first game. The format belongs to that feature, so that this store knows no game rule.
     */
    val lastGameSettings: Flow<String?>

    suspend fun setLastGameSettings(settings: String)

    /** The theme chosen for the app; [Appearance.System] until the user chooses another one. */
    val appearance: Flow<Appearance>

    suspend fun setAppearance(appearance: Appearance)

    /** The names shown for a plant outside a game; [PlantNameDisplay.BOTH] until the user chooses another one. */
    val plantNameDisplay: Flow<PlantNameDisplay>

    suspend fun setPlantNameDisplay(display: PlantNameDisplay)
}
