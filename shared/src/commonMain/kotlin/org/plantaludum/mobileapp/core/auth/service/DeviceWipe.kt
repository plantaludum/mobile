package org.plantaludum.mobileapp.core.auth.service

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import co.touchlab.kermit.Logger
import kotlinx.coroutines.CancellationException
import org.plantaludum.mobileapp.core.database.maintenance.DeviceMaintenanceDao
import org.plantaludum.mobileapp.core.ui.ImageCache

/**
 * Erases what the app stored on the device, so that it is as after a new installation. Called
 * by [SessionRepository] only, when the account of the device no longer exists.
 */
fun interface DeviceWipe {
    suspend fun wipe()
}

/**
 * The preferences file is emptied as a whole: the guest choice, the game settings, the photo
 * preference, the welcome photos, the consent to usage statistics and the "deletion started"
 * flag all live in it.
 */
class DefaultDeviceWipe(
    private val clearTokens: suspend () -> Unit,
    private val database: DeviceMaintenanceDao,
    private val preferences: DataStore<Preferences>,
    private val images: ImageCache,
) : DeviceWipe {

    // The tokens go first: whatever fails afterwards, the session is closed. Each store is
    // erased even when another one fails, so that one broken store does not keep the rest.
    override suspend fun wipe() {
        step("tokens") { clearTokens() }
        step("database") { database.clearEverything() }
        step("preferences") { preferences.edit { it.clear() } }
        step("images") { images.clear() }
    }

    private suspend fun step(name: String, erase: suspend () -> Unit) {
        try {
            erase()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            Logger.e(e) { "The device wipe could not erase the $name" }
        }
    }
}
