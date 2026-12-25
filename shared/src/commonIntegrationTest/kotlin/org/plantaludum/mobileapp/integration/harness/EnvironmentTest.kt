package org.plantaludum.mobileapp.integration.harness

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.first
import okio.FileSystem
import okio.SYSTEM
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.job
import org.plantaludum.mobileapp.core.analytics.Analytics
import org.plantaludum.mobileapp.core.analytics.AnalyticsCall
import org.plantaludum.mobileapp.core.analytics.AnalyticsEvent
import org.plantaludum.mobileapp.core.data.ApiClient
import kotlinx.coroutines.test.runTest
import org.plantaludum.mobileapp.core.auth.service.ProfileSource
import org.plantaludum.mobileapp.core.database.favorite.FavoriteDao
import org.plantaludum.mobileapp.core.database.favorite.FavoriteQuizEntity
import org.plantaludum.mobileapp.core.domain.TimeProvider
import org.plantaludum.mobileapp.core.i18n.DeviceLanguage
import org.plantaludum.mobileapp.core.i18n.tag
import org.plantaludum.mobileapp.core.preferences.UserPreferences
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFails
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class EnvironmentTest {
    @Test
    fun favoritesBelongToOneEnvironment() = runTest {
        TestApp().use { app ->
            val dao = app.get<FavoriteDao>()
            dao.upsertFavorite(FavoriteQuizEntity(quizId = "q1", likedAt = "2026-01-01T00:00:00Z", ownerSubject = null, name = "Flore"))
            assertEquals(listOf("q1"), dao.observeFavoriteIds().first().toList())
        }
        TestApp().use { app ->
            assertTrue(app.get<FavoriteDao>().observeFavoriteIds().first().isEmpty())
        }
    }

    @Test
    fun preferencesBelongToOneEnvironment() = runTest {
        val key = stringPreferencesKey("welcome_photos")
        val first = TestApp()
        first.use { app ->
            app.get<DataStore<Preferences>>().edit { it[key] = "[]" }
        }
        assertFalse(FileSystem.SYSTEM.exists(first.preferencesPath))
        TestApp().use { app ->
            assertNull(app.get<DataStore<Preferences>>().data.first()[key])
        }
    }

    @Test
    fun analyticsAreRecordedAndBelongToOneEnvironment() = runTest {
        TestApp().use { app ->
            val analytics = app.get<Analytics>()
            analytics.screen("search")
            analytics.setEnabled(true)
            analytics.capture(AnalyticsEvent.SearchPerformed)

            assertEquals(
                listOf(
                    AnalyticsCall.Screen("search"),
                    AnalyticsCall.SetEnabled(true),
                    AnalyticsCall.Capture(AnalyticsEvent.SearchPerformed),
                ),
                app.analytics.calls,
            )
            // What was asked before the analytics were enabled would not have left the device.
            assertEquals(listOf(AnalyticsEvent.SearchPerformed), app.analytics.events)
            assertTrue(app.analytics.screens.isEmpty())
        }
        TestApp().use { app ->
            assertTrue(app.analytics.calls.isEmpty())
            assertFalse(app.analytics.enabled)
        }
    }

    @Test
    fun failureDoesNotLeakState() = runTest {
        val first = TestApp()
        val scope = first.get<CoroutineScope>()
        val client = first.get<ApiClient>()
        val dao = first.get<FavoriteDao>()
        val container = first.koin
        val failure = assertFailsWith<IllegalStateException> {
            first.use { app ->
                assertTrue(dao.observeFavoriteIds().first().isEmpty())
                app.signIn("first")
                app.get<UserPreferences>().setShowSpeciesPhotos(false)
                error("test failure")
            }
        }
        assertEquals("test failure", failure.message)
        assertTrue(scope.coroutineContext.job.isCancelled)
        assertFalse(client.httpClient.coroutineContext.job.isActive)
        assertNull(container.getOrNull<UserPreferences>())
        assertFails { dao.upsertFavorite(FavoriteQuizEntity("q1", "2026-01-01T00:00:00Z", null, "Flore")) }
        TestApp().use { app ->
            assertNull(app.get<ProfileSource>().profile.value)
            assertTrue(app.get<UserPreferences>().showSpeciesPhotos.first())
            assertEquals(TestApp.API_LANGUAGE, app.get<DeviceLanguage>().tag())
            assertEquals(0L, app.get<TimeProvider>().nowMillis())
        }
    }
}
