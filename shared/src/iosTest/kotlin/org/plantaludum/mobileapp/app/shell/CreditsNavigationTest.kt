package org.plantaludum.mobileapp.app.shell

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.runComposeUiTest
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import org.koin.compose.KoinIsolatedContext
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import org.plantaludum.mobileapp.core.domain.Result
import org.plantaludum.mobileapp.core.ui.theme.PlantaludumTheme
import org.plantaludum.mobileapp.features.credits.FakeLibraryRepository
import org.plantaludum.mobileapp.features.credits.FakePhotoSourcesRepository
import org.plantaludum.mobileapp.features.credits.di.creditsModule
import org.plantaludum.mobileapp.features.credits.domain.LibraryRepository
import org.plantaludum.mobileapp.features.credits.domain.PhotoSourcesRepository
import org.plantaludum.mobileapp.features.credits.library
import org.plantaludum.mobileapp.features.credits.presentation.acknowledgements.creditedProjectTag
import org.plantaludum.mobileapp.features.credits.presentation.components.CREDITS_BACK_TAG
import org.plantaludum.mobileapp.features.credits.presentation.credits.CREDITS_ACKNOWLEDGEMENTS_TAG
import org.plantaludum.mobileapp.features.credits.presentation.credits.CREDITS_LIBRARIES_TAG
import org.plantaludum.mobileapp.features.credits.presentation.credits.CREDITS_PHOTOS_TAG
import org.plantaludum.mobileapp.features.credits.presentation.credits.CREDITS_STATEMENT_TAG
import org.plantaludum.mobileapp.features.credits.presentation.libraries.LIBRARIES_LIST_TAG
import org.plantaludum.mobileapp.features.credits.presentation.libraries.libraryEntryTag
import org.plantaludum.mobileapp.features.credits.presentation.`library-detail`.LIBRARY_VERSION_TAG
import org.plantaludum.mobileapp.features.settings.presentation.settings.SETTINGS_CREDITS_TAG
import org.plantaludum.mobileapp.features.settings.presentation.settings.SettingsAction
import org.plantaludum.mobileapp.features.settings.presentation.settings.SettingsScreen
import org.plantaludum.mobileapp.features.settings.presentation.settings.SettingsState
import kotlin.reflect.KClass
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The destinations of the credits as the shell declares them, under the Settings screen, with
 * the bindings of the app. Only the list of libraries is replaced, so that it is the same in
 * every build, and the photo sources, so that no request leaves the test.
 */
@OptIn(ExperimentalTestApi::class)
class CreditsNavigationTest {

    private val libraries = (1..60).map { library("example:library-$it", "Library ${it.toString().padStart(2, '0')}", "1.$it.0") }

    private val application = koinApplication {
        modules(
            creditsModule,
            module {
                single<LibraryRepository> { FakeLibraryRepository(Result.Success(libraries)) }
                single<PhotoSourcesRepository> { FakePhotoSourcesRepository() }
            },
        )
    }

    private val routes: List<KClass<*>> = listOf(
        SettingsRoute::class, CreditsRoute::class, PhotoCreditsRoute::class, LibrariesRoute::class, LibraryRoute::class,
        AcknowledgementsRoute::class,
    )

    private lateinit var navigation: NavHostController

    private fun creditsTest(check: ComposeUiTest.() -> Unit) = runComposeUiTest {
        setContent {
            KoinIsolatedContext(application) {
                PlantaludumTheme {
                    navigation = rememberNavController()
                    NavHost(navigation, startDestination = SettingsRoute(TopLevelDestination.Games)) {
                        composable<SettingsRoute>(typeMap = RouteArgumentTypes) { entry ->
                            val origin = entry.toRoute<SettingsRoute>().origin
                            SettingsScreen(
                                state = SettingsState(version = "1.2.0"),
                                onAction = { action ->
                                    if (action == SettingsAction.OnCreditsClick) {
                                        navigation.navigate(CreditsRoute(origin)) { launchSingleTop = true }
                                    }
                                },
                            )
                        }
                        creditsDestinations(navigation, PaddingValues())
                    }
                }
            }
        }
        waitForIdle()
        onNodeWithTag(SETTINGS_CREDITS_TAG).performScrollTo().performClick()
        waitForIdle()
        check()
    }

    /** The screens of the back stack, from the first one to the one shown. */
    private fun ComposeUiTest.stack(): List<KClass<*>> = runOnIdle {
        navigation.currentBackStack.value.mapNotNull { entry -> routes.firstOrNull { entry.destination.hasRoute(it) } }
    }

    private fun ComposeUiTest.barIsHidden(): Boolean = runOnIdle {
        !showsNavigationBar { route -> navigation.currentDestination?.hasRoute(route) == true }
    }

    private fun ComposeUiTest.back() {
        onNodeWithTag(CREDITS_BACK_TAG).performClick()
        waitForIdle()
    }

    @Test
    fun theCreditsOpenOverTheSettingsWithoutTheBarAndKeepTheirOrigin() = creditsTest {
        assertEquals(listOf(SettingsRoute::class, CreditsRoute::class), stack())
        assertTrue(barIsHidden())
        onNodeWithTag(CREDITS_STATEMENT_TAG).assertIsDisplayed()
        assertEquals(TopLevelDestination.Games, runOnIdle { originOf(navigation.currentBackStackEntry?.toRoute<CreditsRoute>()) })
    }

    @Test
    fun eachPageOpensOverTheCreditsWithoutTheBarAndBackReturnsToThem() = creditsTest {
        listOf(
            CREDITS_PHOTOS_TAG to PhotoCreditsRoute::class,
            CREDITS_LIBRARIES_TAG to LibrariesRoute::class,
            CREDITS_ACKNOWLEDGEMENTS_TAG to AcknowledgementsRoute::class,
        ).forEach { (entry, page) ->
            onNodeWithTag(entry).performClick()
            waitForIdle()

            assertEquals(listOf(SettingsRoute::class, CreditsRoute::class, page), stack(), entry)
            assertTrue(barIsHidden(), entry)

            back()
            assertEquals(listOf(SettingsRoute::class, CreditsRoute::class), stack(), entry)
            onNodeWithTag(CREDITS_STATEMENT_TAG).assertIsDisplayed()
        }
    }

    @Test
    fun thePagesShowTheirContent() = creditsTest {
        onNodeWithTag(CREDITS_LIBRARIES_TAG).performClick()
        waitForIdle()
        onNodeWithTag(libraryEntryTag("example:library-1")).assertIsDisplayed()
        back()

        onNodeWithTag(CREDITS_ACKNOWLEDGEMENTS_TAG).performClick()
        waitForIdle()
        onNodeWithTag(creditedProjectTag("modulith")).assertIsDisplayed()
    }

    @Test
    fun theDetailOfALibraryOpensOverTheListWithoutTheBarAndBackUnwindsOneScreenAtATime() = creditsTest {
        onNodeWithTag(CREDITS_LIBRARIES_TAG).performClick()
        waitForIdle()
        onNodeWithTag(libraryEntryTag("example:library-2")).performClick()
        waitForIdle()

        assertEquals(listOf(SettingsRoute::class, CreditsRoute::class, LibrariesRoute::class, LibraryRoute::class), stack())
        assertTrue(barIsHidden())
        onNodeWithText("Library 02").assertIsDisplayed()
        onNodeWithTag(LIBRARY_VERSION_TAG).assertIsDisplayed()

        back()
        assertEquals(listOf(SettingsRoute::class, CreditsRoute::class, LibrariesRoute::class), stack())
        back()
        assertEquals(listOf(SettingsRoute::class, CreditsRoute::class), stack())
        back()
        assertEquals(listOf<KClass<*>>(SettingsRoute::class), stack())
        assertTrue(barIsHidden())
        onNodeWithTag(SETTINGS_CREDITS_TAG).assertIsDisplayed()
    }

    @Test
    fun theListOfLibrariesIsShownAgainAtThePositionItWasLeftAt() = creditsTest {
        onNodeWithTag(CREDITS_LIBRARIES_TAG).performClick()
        waitForIdle()
        onNodeWithTag(LIBRARIES_LIST_TAG).performScrollToIndex(40)
        waitForIdle()
        onNodeWithTag(libraryEntryTag("example:library-1")).assertDoesNotExist()

        onNodeWithTag(libraryEntryTag("example:library-41")).assertIsDisplayed().performClick()
        waitForIdle()
        onNodeWithText("Library 41").assertIsDisplayed()
        back()

        assertEquals(listOf(SettingsRoute::class, CreditsRoute::class, LibrariesRoute::class), stack())
        onNodeWithTag(libraryEntryTag("example:library-41")).assertIsDisplayed()
        onNodeWithTag(libraryEntryTag("example:library-1")).assertDoesNotExist()
        assertTrue(barIsHidden())
    }
}
