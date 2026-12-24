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
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import okio.FileSystem
import okio.SYSTEM
import kotlin.random.Random
import org.koin.compose.KoinIsolatedContext
import org.koin.core.Koin
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import org.plantaludum.mobileapp.core.analytics.Analytics
import org.plantaludum.mobileapp.core.analytics.AuthOrigin
import org.plantaludum.mobileapp.core.analytics.ConsentController
import org.plantaludum.mobileapp.core.analytics.ConsentGateState
import org.plantaludum.mobileapp.core.analytics.ConsentStore
import org.plantaludum.mobileapp.core.analytics.RecordingAnalytics
import org.plantaludum.mobileapp.core.analytics.di.consentModule
import org.plantaludum.mobileapp.core.auth.model.SessionState
import org.plantaludum.mobileapp.core.auth.service.AccountDeletionStore
import org.plantaludum.mobileapp.core.auth.service.AccountGate
import org.plantaludum.mobileapp.core.auth.service.DataStoreAccountDeletionStore
import org.plantaludum.mobileapp.core.auth.service.DefaultDeviceWipe
import org.plantaludum.mobileapp.core.auth.service.DeviceWipe
import org.plantaludum.mobileapp.core.auth.service.DataStoreGuestChoiceStore
import org.plantaludum.mobileapp.core.auth.service.GuestChoiceStore
import org.plantaludum.mobileapp.core.auth.service.ProfileSource
import org.plantaludum.mobileapp.core.auth.service.SessionRepository
import org.plantaludum.mobileapp.core.data.ApiClient
import org.plantaludum.mobileapp.core.database.PlantaludumDatabase
import org.plantaludum.mobileapp.core.database.di.databaseModule
import org.plantaludum.mobileapp.core.domain.Calendar
import org.plantaludum.mobileapp.core.domain.FixedCalendar
import org.plantaludum.mobileapp.core.domain.AppVersion
import org.plantaludum.mobileapp.core.domain.TimeProvider
import org.plantaludum.mobileapp.core.i18n.DeviceLanguage
import org.plantaludum.mobileapp.core.network.ConnectivityObserver
import org.plantaludum.mobileapp.core.network.FakeConnectivityObserver
import org.plantaludum.mobileapp.core.preferences.UserPreferences
import org.plantaludum.mobileapp.core.preferences.createPreferencesDataStore
import org.plantaludum.mobileapp.core.ui.ImageCache
import org.plantaludum.mobileapp.features.explore.di.exploreModule
import org.plantaludum.mobileapp.features.explore.domain.TaxonCachePolicy
import org.plantaludum.mobileapp.features.favorites.di.favoritesModule
import org.plantaludum.mobileapp.features.`quiz-create`.di.quizCreateModule
import org.plantaludum.mobileapp.features.`quiz-detail`.di.quizDetailModule
import org.plantaludum.mobileapp.features.`quiz-play`.FakeUserPreferences
import org.plantaludum.mobileapp.features.`quiz-play`.di.quizPlayModule
import org.plantaludum.mobileapp.features.onboarding.di.onboardingModule
import org.plantaludum.mobileapp.features.`my-quizzes`.di.myQuizzesModule
import org.plantaludum.mobileapp.features.profile.di.profileModule
import org.plantaludum.mobileapp.features.settings.di.settingsModule
import org.plantaludum.mobileapp.app.shell.di.shellModule
import org.plantaludum.mobileapp.features.search.di.searchModule
import org.plantaludum.mobileapp.features.`species-select`.di.speciesSelectModule

internal expect fun testDatabaseBuilder(): RoomDatabase.Builder<PlantaludumDatabase>

/**
 * One isolated application: the production feature modules over a scripted API, an in-memory
 * Room database, a preferences file deleted on close, fake images, recorded analytics and the
 * production session over a [TestSession], which starts signed out. The production consent to
 * usage statistics runs over them; the account of every session has no answer unless a scenario
 * scripts the read of its consent.
 * Scenarios reach it through [integrationTest]; build it directly only for a test without UI.
 */
internal class TestApp(
    replies: List<Reply> = emptyList(),
    failingImages: Set<String> = emptySet(),
    ambient: List<Reply> = emptyList(),
) : AutoCloseable {
    /** The authentication server and the browser. Starts signed out; [signIn] opens a session. */
    val session = TestSession()
    // The app reads the consent of the account at every sign-in, whatever the screen under test.
    val api = ScriptedApi(replies, ambient = ambient + Reply(CONSENT_PATH, """{"status":"NOT_ANSWERED"}"""))

    /** What the app asked the analytics service, which no scenario reaches. */
    val analytics = RecordingAnalytics()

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
        single<ProfileSource> { get<SessionRepository>() }
        single<UserPreferences> { FakeUserPreferences() }
        single { language }
        single { client }
        single { AccountGate(get<ProfileSource>()) { client.httpClient.clearAuthTokens() } }
        single { TimeProvider { 0L } }
        single { AppVersion { VERSION } }
        single<Calendar> { FixedCalendar() }
        single { TaxonCachePolicy() }
        single { scope }
        single<DataStore<Preferences>> { preferences }
        single<GuestChoiceStore> { DataStoreGuestChoiceStore(get()) }
        single<AccountDeletionStore> { DataStoreAccountDeletionStore(get()) }
        single<ImageCache> { ImageCache { } }
        single<ConnectivityObserver> { FakeConnectivityObserver() }
        single<Analytics> { analytics }
        // The production wipe over the real database and the real preferences file, so that a
        // scenario can check what an account deletion leaves on the device.
        single<DeviceWipe> { DefaultDeviceWipe({ session.tokens = null }, get(), get(), get()) }
        single {
            val koin = getKoin()
            SessionRepository(
                session, get(), get(), get(), get(), scope,
                sessionEvents = get(),
                beforeSignOut = { koin.get<ConsentController>().beforeSignOut() },
            )
        }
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
            myQuizzesModule,
            settingsModule,
            shellModule,
            boundaries,
            consentModule,
        )
    }
    val koin: Koin get() = application.koin

    inline fun <reified T : Any> get(): T = koin.get()

    /** The profile that the screens read. */
    val profile: ProfileSource get() = get<SessionRepository>()

    /**
     * Signs in through the production session, as the login page would, and returns once the
     * session is open. The access token of the account never expires.
     */
    fun signIn(
        subject: String,
        username: String = subject,
        email: String? = null,
        emailVerified: Boolean? = null,
        origin: AuthOrigin = AuthOrigin.Welcome,
    ) = runBlocking {
        val repository = get<SessionRepository>()
        // The session restores the stored tokens when it is created. A sign-in that ends
        // before that would be overwritten by the restored state.
        repository.state.first { it !is SessionState.Loading }
        session.signsInAs = session.account(subject, username, email, emailVerified)
        repository.login(origin).getOrThrow()
        session.signsInAs = null
    }

    /** Returns once the consent that applies at launch is known, as it is before any screen of the main area. */
    fun awaitConsentDecided() = runBlocking<Unit> {
        get<ConsentController>().gate.first { it != ConsentGateState.Waiting }
    }

    /**
     * Stores an answer as an earlier launch did. After the launch is settled: a device without
     * session and without guest choice forgets its answer at launch.
     */
    fun storeConsent(accepted: Boolean) {
        awaitConsentDecided()
        runBlocking { get<ConsentStore>().write(accepted) }
    }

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

        const val CONSENT_PATH = "/api/v1/usage-statistics-consent"

        /** The version name that the Settings screen shows. */
        const val VERSION = "9.8.7"
    }
}
