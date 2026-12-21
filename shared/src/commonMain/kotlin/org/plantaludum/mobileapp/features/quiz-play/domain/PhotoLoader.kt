package org.plantaludum.mobileapp.features.`quiz-play`.domain

import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/** A photo that is not loaded after this time is a failure, which the player can retry. */
val PHOTO_LOAD_TIMEOUT: Duration = 15.seconds

/** Brings the photos of a game to the device before their question is shown. */
fun interface PhotoLoader {
    /**
     * True once [photo] is on the device, so that the screen shows it without the network. False
     * when it cannot be loaded or is not loaded after [PHOTO_LOAD_TIMEOUT].
     */
    suspend fun load(photo: PlantPhoto): Boolean
}
