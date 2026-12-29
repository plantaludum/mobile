package org.plantaludum.mobileapp.core.preferences

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

/**
 * An appearance and a choice of the species names in memory. [failing] makes a write leave the
 * stored value, as a full storage does.
 */
internal class FakeAppearancePreferences(initial: Appearance = Appearance.System) : UserPreferences {
    val stored = MutableStateFlow(initial)
    var failing = false

    override val appearance: Flow<Appearance> = stored
    override suspend fun setAppearance(appearance: Appearance) {
        if (!failing) stored.value = appearance
    }

    val storedPlantNameDisplay = MutableStateFlow(PlantNameDisplay.BOTH)
    override val plantNameDisplay: Flow<PlantNameDisplay> = storedPlantNameDisplay
    override suspend fun setPlantNameDisplay(display: PlantNameDisplay) {
        if (!failing) storedPlantNameDisplay.value = display
    }

    override val showSpeciesPhotos: Flow<Boolean> = MutableStateFlow(true)
    override suspend fun setShowSpeciesPhotos(show: Boolean) = Unit
    override val lastGameSettings: Flow<String?> = MutableStateFlow(null)
    override suspend fun setLastGameSettings(settings: String) = Unit
}
