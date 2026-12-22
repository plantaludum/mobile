package org.plantaludum.mobileapp.features.onboarding.data.cache

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import co.touchlab.kermit.Logger
import kotlinx.coroutines.flow.first
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import okio.IOException
import org.plantaludum.mobileapp.features.onboarding.domain.WelcomePhoto

/** The last successful draw and the time it was received, in epoch milliseconds. */
data class CachedWelcomePhotos(
    val photos: List<WelcomePhoto>,
    val fetchedAtMillis: Long,
)

interface WelcomePhotoCache {
    /** The kept draw, or null when there is none or it cannot be read. */
    suspend fun read(): CachedWelcomePhotos?

    suspend fun write(photos: List<WelcomePhoto>, fetchedAtMillis: Long)
}

/**
 * Keeps the draw in the preferences store as JSON, instead of a Room entity: eight rows read
 * together do not need a table, a migration and an exported schema.
 */
class DataStoreWelcomePhotoCache(
    private val dataStore: DataStore<Preferences>,
) : WelcomePhotoCache {

    override suspend fun read(): CachedWelcomePhotos? {
        val preferences = try {
            dataStore.data.first()
        } catch (e: IOException) {
            Logger.w(e) { "The welcome photos kept on the device could not be read" }
            return null
        }
        val text = preferences[PHOTOS] ?: return null
        val fetchedAt = preferences[FETCHED_AT] ?: return null
        // A value written by another version, or damaged, counts as no draw kept.
        val photos = try {
            json.decodeFromString(SERIALIZER, text)
        } catch (e: IllegalArgumentException) {
            Logger.w(e) { "The welcome photos kept on the device are unreadable" }
            return null
        }
        return CachedWelcomePhotos(photos.map { it.toDomain() }, fetchedAt)
    }

    override suspend fun write(photos: List<WelcomePhoto>, fetchedAtMillis: Long) {
        try {
            dataStore.edit {
                it[PHOTOS] = json.encodeToString(SERIALIZER, photos.map(StoredPhoto::of))
                it[FETCHED_AT] = fetchedAtMillis
            }
        } catch (e: IOException) {
            Logger.w(e) { "The welcome photos were not kept on the device" }
        }
    }

    @Serializable
    private data class StoredPhoto(val url: String, val attributionText: String, val licenseType: String) {
        fun toDomain() = WelcomePhoto(url, attributionText, licenseType)

        companion object {
            fun of(photo: WelcomePhoto) = StoredPhoto(photo.url, photo.attributionText, photo.licenseType)
        }
    }

    private companion object {
        val PHOTOS = stringPreferencesKey("welcome_photos")
        val FETCHED_AT = longPreferencesKey("welcome_photos_fetched_at")
        val SERIALIZER = ListSerializer(StoredPhoto.serializer())
        val json = Json { ignoreUnknownKeys = true }
    }
}
