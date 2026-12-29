package org.plantaludum.mobileapp.core.preferences

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Duration.Companion.milliseconds

private val INITIAL_READ_TIMEOUT = 500.milliseconds

/**
 * The appearance of the app, known without waiting. [appearance] starts with [initial], then
 * always holds the stored value, so that a change that could not be stored never shows as made.
 */
class AppAppearance(
    private val preferences: UserPreferences,
    initial: Appearance,
    scope: CoroutineScope,
) {
    val appearance: StateFlow<Appearance> = preferences.appearance.stateIn(scope, SharingStarted.Eagerly, initial)

    suspend fun set(appearance: Appearance) = preferences.setAppearance(appearance)
}

/**
 * Reads the stored appearance and blocks the caller meanwhile, because the first frame of the app
 * must already be in the chosen theme. The timeout keeps a storage that does not answer from
 * freezing the launch: the app then starts with [Appearance.System].
 */
internal fun UserPreferences.readAppearanceBlocking(): Appearance = runBlocking {
    withTimeoutOrNull(INITIAL_READ_TIMEOUT) { appearance.first() } ?: Appearance.System
}
