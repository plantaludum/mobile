package org.plantaludum.mobileapp.integration.harness

import androidx.compose.runtime.Composable
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.room.RoomDatabase
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import io.ktor.client.plugins.auth.clearAuthTokens
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import okio.FileSystem
import okio.SYSTEM
import kotlin.random.Random
import org.koin.compose.KoinIsolatedContext
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import org.plantaludum.mobileapp.core.auth.service.AccountGate
import org.plantaludum.mobileapp.core.auth.service.DataStoreGuestChoiceStore
import org.plantaludum.mobileapp.core.auth.service.GuestChoiceStore
import org.plantaludum.mobileapp.core.auth.service.ProfileSource
import org.plantaludum.mobileapp.core.auth.service.SessionAuthenticator
import org.plantaludum.mobileapp.core.auth.service.SessionRepository
import org.plantaludum.mobileapp.core.auth.model.TokenSet
import org.plantaludum.mobileapp.core.data.ApiClient
import org.plantaludum.mobileapp.core.database.PlantaludumDatabase
import org.plantaludum.mobileapp.core.database.di.databaseModule
import org.plantaludum.mobileapp.core.domain.LocalTimeZone
import org.plantaludum.mobileapp.core.domain.TimeProvider
import org.plantaludum.mobileapp.core.i18n.DeviceLanguage
import org.plantaludum.mobileapp.core.preferences.UserPreferences
import org.plantaludum.mobileapp.core.preferences.createPreferencesDataStore
import org.plantaludum.mobileapp.features.explore.di.exploreModule
import org.plantaludum.mobileapp.features.explore.domain.TaxonCachePolicy
import org.plantaludum.mobileapp.features.favorites.FakeProfileSource
import org.plantaludum.mobileapp.features.favorites.di.favoritesModule
import org.plantaludum.mobileapp.features.`quiz-create`.di.quizCreateModule
import org.plantaludum.mobileapp.features.`quiz-detail`.di.quizDetailModule
import org.plantaludum.mobileapp.features.`quiz-play`.FakeUserPreferences
import org.plantaludum.mobileapp.features.`quiz-play`.di.quizPlayModule
import org.plantaludum.mobileapp.features.onboarding.di.onboardingModule
import org.plantaludum.mobileapp.features.profile.di.profileModule
import org.plantaludum.mobileapp.features.search.di.searchModule
import org.plantaludum.mobileapp.features.`species-select`.di.speciesSelectModule

/** No stored token, so the [SessionRepository] of the welcome screen settles on signed out. */
private object SignedOutAuthenticator : SessionAuthenticator {
    override suspend fun login(): TokenSet = error("The OAuth browser is out of reach of the harness")
    override suspend fun register(): TokenSet = error("The OAuth browser is out of reach of the harness")
    override suspend fun currentTokens(): TokenSet? = null
    override suspend fun logout() = Unit
    override suspend fun refresh(refreshToken: String, idToken: String): TokenSet = error("No token to refresh")
}

internal expect fun testDatabaseBuilder(): RoomDatabase.Builder<PlantaludumDatabase>

/**
 * One isolated application: the production feature modules over a scripted API, an in-memory
 * Room database, a preferences file deleted on close, fake images and an anonymous session.
 * Scenarios reach it through [integrationTest]; build it directly only for a test without UI.
 */
internal class TestApp(
    replies: List<Reply> = emptyList(),
    failingImages: Set<String> = emptySet(),
) : AutoCloseable {
    /** Starts anonymous; `signIn(subject)` switches the account. */
    val profile = FakeProfileSource()
    val api = ScriptedApi(replies)

    private val images = TestImages(failingImages)
    private val database = testDatabaseBuilder()
        .setDriver(BundledSQLiteDriver())
        .setQueryCoroutineContext(Dispatchers.IO)
        .build()
    private val language = DeviceLanguage { API_LANGUAGE }
    private val client = ApiClient(api.engine, language::tag) { null }
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    val preferencesPath = FileSystem.SYSTEM_TEMPORARY_DIRECTORY / "test-app-${Random.nextLong()}.preferences_pb"
    private val preferences = createPreferencesDataStore(preferencesPath.toString(), scope)

    // The replacements of sharedModule, platformModule and authModule, which bind the real
    // network clients, the device storage and the OAuth stack.
    private val boundaries = module {
        single { database }
        single<ProfileSource> { profile }
        single<UserPreferences> { FakeUserPreferences() }
        single { language }
        single { client }
        single { AccountGate(profile) { client.httpClient.clearAuthTokens() } }
        single { TimeProvider { 0L } }
        single { LocalTimeZone { 0L } }
        single { TaxonCachePolicy() }
        single { scope }
        single<DataStore<Preferences>> { preferences }
        single<GuestChoiceStore> { DataStoreGuestChoiceStore(get()) }
        single { SessionRepository(SignedOutAuthenticator, get(), get(), scope) }
    }
    private val application = koinApplication {
        modules(
            databaseModule,
            exploreModule,
            searchModule,
            favoritesModule,
            quizDetailModule,
            quizPlayModule,
            quizCreateModule,
            speciesSelectModule,
            onboardingModule,
            profileModule,
            boundaries,
        )
    }
    val koin get() = application.koin

    inline fun <reified T : Any> get(): T = koin.get()

    @Composable
    fun Content(content: @Composable () -> Unit) = KoinIsolatedContext(application, content)

    override fun close() {
        api.use {
            images.use {
                AutoCloseable { client.close() }.use {
                    AutoCloseable { database.close() }.use {
                        scope.cancel()
                        application.close()
                        FileSystem.SYSTEM.delete(preferencesPath, mustExist = false)
                    }
                }
            }
        }
    }

    companion object {
        /** Language sent to the API. The labels on screen follow the locale of the device. */
        const val API_LANGUAGE = "fr"
    }
}
