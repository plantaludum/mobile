package org.plantaludum.mobileapp.app

import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.InternalComposeUiApi
import androidx.compose.ui.LocalSystemTheme
import androidx.compose.ui.SystemTheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.uikit.LocalUIViewController
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import org.koin.compose.KoinIsolatedContext
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import org.plantaludum.mobileapp.core.auth.service.AppEntry
import org.plantaludum.mobileapp.core.auth.service.GuestChoiceStore
import org.plantaludum.mobileapp.core.auth.service.RenewalOutcome
import org.plantaludum.mobileapp.core.auth.service.SessionRenewal
import org.plantaludum.mobileapp.core.auth.service.TestAuthenticator
import org.plantaludum.mobileapp.core.auth.service.testSessionRepository
import org.plantaludum.mobileapp.core.domain.AppVersion
import org.plantaludum.mobileapp.core.network.ApiOutcomes
import org.plantaludum.mobileapp.core.network.ConnectionMonitor
import org.plantaludum.mobileapp.core.network.FakeConnectivityObserver
import org.plantaludum.mobileapp.core.network.StatusProbe
import org.plantaludum.mobileapp.core.preferences.AppAppearance
import org.plantaludum.mobileapp.core.preferences.Appearance
import org.plantaludum.mobileapp.core.preferences.FakeAppearancePreferences
import org.plantaludum.mobileapp.core.preferences.UserPreferences
import org.plantaludum.mobileapp.core.preferences.readAppearanceBlocking
import org.plantaludum.mobileapp.core.ui.theme.PlantaludumTheme
import org.plantaludum.mobileapp.core.ui.theme.backgroundDark
import org.plantaludum.mobileapp.core.ui.theme.backgroundLight
import org.plantaludum.mobileapp.core.ui.theme.onBackgroundDark
import org.plantaludum.mobileapp.core.ui.theme.onBackgroundLight
import org.plantaludum.mobileapp.features.onboarding.presentation.welcome.WelcomeScreen
import org.plantaludum.mobileapp.features.onboarding.presentation.welcome.WelcomeState
import platform.UIKit.UIUserInterfaceStyle
import platform.UIKit.UIViewController
import platform.UIKit.UIWindow
import kotlin.test.Test
import kotlin.test.assertEquals

/** The theme that [App] gives to its first screen, for an app that does not know yet where it opens. */
@OptIn(ExperimentalTestApi::class, InternalComposeUiApi::class)
class AppThemeUiTest {

    private val preferences = FakeAppearancePreferences()
    private val window = UIWindow()

    private fun appTest(stored: Appearance, system: SystemTheme, check: ComposeUiTest.() -> Unit) {
        preferences.stored.value = stored
        val scope = CoroutineScope(Dispatchers.Default + Job())
        val undecided = object : GuestChoiceStore {
            override val remembered: Flow<Boolean> = emptyFlow()
            override suspend fun remember() = Unit
            override suspend fun forget() = Unit
        }
        val koin = koinApplication {
            modules(
                module {
                    single<UserPreferences> { preferences }
                    single { AppAppearance(preferences, preferences.readAppearanceBlocking(), scope) }
                    single { AppEntry(testSessionRepository(TestAuthenticator(), scope), undecided) }
                    single { AppVersion { "1.2.0" } }
                    single {
                        ConnectionMonitor(
                            connectivity = FakeConnectivityObserver(online = true),
                            apiOutcomes = ApiOutcomes(),
                            statusProbe = StatusProbe { true },
                            sessionRenewal = object : SessionRenewal {
                                override suspend fun renewForConnectionCheck() = RenewalOutcome.NotNeeded
                            },
                            scope = scope,
                        )
                    }
                },
            )
        }
        val controller = UIViewController()
        window.rootViewController = controller
        window.addSubview(controller.view)
        try {
            runComposeUiTest {
                mainClock.autoAdvance = false
                setContent {
                    KoinIsolatedContext(koin) {
                        CompositionLocalProvider(LocalSystemTheme provides system, LocalUIViewController provides controller) { App() }
                    }
                }
                onNodeWithText("Plantaludum").assertExists()
                check()
            }
        } finally {
            scope.cancel()
            koin.close()
        }
    }

    private fun ComposeUiTest.background(): Color = onRoot().captureToImage().toPixelMap()[0, 0]

    @Test
    fun theFirstFrameIsDarkWhenTheDarkThemeIsChosenOnALightPhone() = appTest(Appearance.Dark, SystemTheme.Light) {
        assertEquals(backgroundDark, background())
    }

    @Test
    fun theFirstFrameIsLightWhenTheLightThemeIsChosenOnADarkPhone() = appTest(Appearance.Light, SystemTheme.Dark) {
        assertEquals(backgroundLight, background())
    }

    @Test
    fun theFirstFrameFollowsThePhoneWithTheSystemTheme() {
        appTest(Appearance.System, SystemTheme.Dark) { assertEquals(backgroundDark, background()) }
        appTest(Appearance.System, SystemTheme.Light) { assertEquals(backgroundLight, background()) }
    }

    @Test
    fun aChangeOfTheAppearanceIsAppliedToTheScreenShownAndToTheSystemBars() = appTest(Appearance.System, SystemTheme.Light) {
        mainClock.autoAdvance = true
        assertEquals(backgroundLight, background())
        assertEquals(UIUserInterfaceStyle.UIUserInterfaceStyleUnspecified, window.rootViewController?.overrideUserInterfaceStyle)

        preferences.stored.value = Appearance.Dark
        waitUntil { background() == backgroundDark }
        waitUntil { window.rootViewController?.overrideUserInterfaceStyle == UIUserInterfaceStyle.UIUserInterfaceStyleDark }

        // The window would pass the style on to the browser page of the sign-in.
        assertEquals(UIUserInterfaceStyle.UIUserInterfaceStyleUnspecified, window.overrideUserInterfaceStyle)

        // Nothing stays forced, otherwise the app would no longer follow the phone.
        preferences.stored.value = Appearance.System
        waitUntil { background() == backgroundLight }
        waitUntil { window.rootViewController?.overrideUserInterfaceStyle == UIUserInterfaceStyle.UIUserInterfaceStyleUnspecified }
    }

    @Test
    fun theWelcomeScreenWhichDrawsNoBackgroundIsReadableInBothThemes() {
        listOf(true to backgroundDark, false to backgroundLight).forEach { (dark, expected) ->
            runComposeUiTest {
                var content = Color.Unspecified
                setContent {
                    PlantaludumTheme(darkTheme = dark) {
                        AppBackground {
                            content = LocalContentColor.current
                            WelcomeScreen(state = WelcomeState(), onAction = {})
                        }
                    }
                }
                assertEquals(expected, background())
                assertEquals(if (dark) onBackgroundDark else onBackgroundLight, content)
            }
        }
    }
}
