package org.plantaludum.mobileapp.features.credits

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.runComposeUiTest
import org.jetbrains.compose.resources.stringResource
import org.plantaludum.mobileapp.core.domain.Result
import org.plantaludum.mobileapp.core.ui.components.LIST_LOADING_TAG
import org.plantaludum.mobileapp.core.ui.components.LIST_RETRY_TAG
import org.plantaludum.mobileapp.core.ui.theme.PlantaludumTheme
import org.plantaludum.mobileapp.features.credits.domain.Library
import org.plantaludum.mobileapp.features.credits.presentation.`library-detail`.LIBRARY_LICENCE_TAG
import org.plantaludum.mobileapp.features.credits.presentation.`library-detail`.LIBRARY_LICENCE_TEXT_TAG
import org.plantaludum.mobileapp.features.credits.presentation.`library-detail`.LIBRARY_VERSION_TAG
import org.plantaludum.mobileapp.features.credits.presentation.`library-detail`.LIBRARY_WEBSITE_TAG
import org.plantaludum.mobileapp.features.credits.presentation.`library-detail`.LibraryDetailAction
import org.plantaludum.mobileapp.features.credits.presentation.`library-detail`.LibraryDetailScreen
import org.plantaludum.mobileapp.features.credits.presentation.`library-detail`.LibraryDetailScreenRoot
import org.plantaludum.mobileapp.features.credits.presentation.`library-detail`.LibraryDetailState
import org.plantaludum.mobileapp.features.credits.presentation.`library-detail`.LibraryDetailViewModel
import plantaludum.shared.generated.resources.Res
import plantaludum.shared.generated.resources.credits_cd_back
import plantaludum.shared.generated.resources.libraries_error
import plantaludum.shared.generated.resources.library_licence
import plantaludum.shared.generated.resources.library_licence_text
import plantaludum.shared.generated.resources.library_missing
import plantaludum.shared.generated.resources.library_version
import plantaludum.shared.generated.resources.library_website
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

private class LibraryTexts {
    var back = ""
    var version = ""
    var licence = ""
    var website = ""
    var licenceText = ""
    var error = ""
    var missing = ""

    @Composable
    fun Read() {
        back = stringResource(Res.string.credits_cd_back)
        version = stringResource(Res.string.library_version)
        licence = stringResource(Res.string.library_licence)
        website = stringResource(Res.string.library_website)
        licenceText = stringResource(Res.string.library_licence_text)
        error = stringResource(Res.string.libraries_error)
        missing = stringResource(Res.string.library_missing)
    }
}

@OptIn(ExperimentalTestApi::class)
class LibraryDetailScreenUiTest {

    private val appAuth = library(
        id = "swiftpm:AppAuth-iOS",
        name = "AppAuth for iOS",
        version = "3.0.0",
        website = "https://github.com/openid/AppAuth-iOS",
    )

    private fun shown(library: Library) = LibraryDetailState(isLoading = false, library = library)

    private fun detailTest(
        state: LibraryDetailState,
        check: ComposeUiTest.(texts: LibraryTexts, actions: List<LibraryDetailAction>) -> Unit,
    ) = runComposeUiTest {
        val texts = LibraryTexts()
        val actions = mutableListOf<LibraryDetailAction>()
        setContent {
            texts.Read()
            PlantaludumTheme { LibraryDetailScreen(state, onAction = { actions += it }) }
        }
        check(texts, actions)
    }

    @Test
    fun thePageIsTitledWithTheNameOfTheLibraryAndItsBackControlIsLabelled() = detailTest(shown(appAuth)) { texts, actions ->
        onNodeWithText("AppAuth for iOS").assertIsDisplayed()

        onNodeWithContentDescription(texts.back).assertHasClickAction().performClick()
        assertEquals(listOf<LibraryDetailAction>(LibraryDetailAction.OnBackClick), actions)
    }

    @Test
    fun theVersionAndTheLicenceAreReadWithTheirLabelAndCannotBeTapped() = detailTest(shown(appAuth)) { texts, actions ->
        val version = onNodeWithTag(LIBRARY_VERSION_TAG)
        val licence = onNodeWithTag(LIBRARY_LICENCE_TAG)
        assertEquals(listOf(texts.version, "3.0.0"), version.spoken())
        assertEquals(listOf(texts.licence, APACHE_NAME), licence.spoken())
        listOf(version, licence).forEach { entry ->
            assertFalse(entry.has(SemanticsActions.OnClick))
            assertFalse(entry.has(SemanticsProperties.Disabled))
            entry.performClick()
        }

        assertEquals(emptyList(), actions)
    }

    @Test
    fun theWebsiteEntryIsAButtonThatAsksForItsAddress() = detailTest(shown(appAuth)) { texts, actions ->
        val website = onNodeWithTag(LIBRARY_WEBSITE_TAG).assertHasClickAction()
        assertEquals(listOf(texts.website, "github.com/openid/AppAuth-iOS"), website.spoken())
        assertEquals(Role.Button, website.fetchSemanticsNode().config.getOrNull(SemanticsProperties.Role))

        website.performClick()
        assertEquals(listOf<LibraryDetailAction>(LibraryDetailAction.OnWebsiteClick("https://github.com/openid/AppAuth-iOS")), actions)
    }

    @Test
    fun theLicenceTextIsShownInItsOriginalLanguageUnderAHeading() = detailTest(shown(appAuth)) { texts, _ ->
        val heading = onNodeWithText(texts.licenceText).performScrollTo()
        assertTrue(heading.has(SemanticsProperties.Heading))
        val text = onNodeWithTag(LIBRARY_LICENCE_TEXT_TAG).performScrollTo().assertIsDisplayed()
        assertEquals(listOf(APACHE_TEXT), text.spoken())
        assertTrue(heading.top() < text.top())
    }

    @Test
    fun aLibraryWithoutALicenceTextShowsItsNameItsVersionAndItsWebsiteWithoutIt() =
        detailTest(shown(appAuth.copy(licenseText = null))) { texts, _ ->
            onNodeWithText("AppAuth for iOS").assertIsDisplayed()
            onNodeWithTag(LIBRARY_VERSION_TAG).assertIsDisplayed()
            onNodeWithTag(LIBRARY_LICENCE_TAG).assertIsDisplayed()
            onNodeWithTag(LIBRARY_WEBSITE_TAG).assertIsDisplayed()
            onNodeWithTag(LIBRARY_LICENCE_TEXT_TAG).assertDoesNotExist()
            onNodeWithText(texts.licenceText).assertDoesNotExist()
        }

    @Test
    fun aLibraryWithoutALicenceOrAWebsiteShowsNeitherEntry() =
        detailTest(shown(appAuth.copy(licenseName = null, licenseText = null, website = null))) { _, _ ->
            onNodeWithTag(LIBRARY_VERSION_TAG).assertIsDisplayed()
            onNodeWithTag(LIBRARY_LICENCE_TAG).assertDoesNotExist()
            onNodeWithTag(LIBRARY_WEBSITE_TAG).assertDoesNotExist()
        }

    @Test
    fun theLoadingTheErrorAndAMissingLibraryAreShown() {
        detailTest(LibraryDetailState(isLoading = true)) { _, _ -> onNodeWithTag(LIST_LOADING_TAG).assertIsDisplayed() }
        detailTest(LibraryDetailState(isLoading = false, hasFailed = true)) { texts, actions ->
            onNodeWithText(texts.error).assertIsDisplayed()
            onNodeWithTag(LIST_RETRY_TAG).performClick()
            assertEquals(listOf<LibraryDetailAction>(LibraryDetailAction.OnRetryClick), actions)
        }
        detailTest(LibraryDetailState(isLoading = false, isMissing = true)) { texts, _ ->
            onNodeWithText(texts.missing).assertIsDisplayed()
            onNodeWithTag(LIST_RETRY_TAG).assertDoesNotExist()
        }
    }

    private fun rootTest(browser: UriHandler, check: ComposeUiTest.() -> Unit) = runComposeUiTest {
        val viewModel = LibraryDetailViewModel(appAuth.id, FakeLibraryRepository(Result.Success(listOf(appAuth))))
        setContent {
            CompositionLocalProvider(LocalUriHandler provides browser) {
                PlantaludumTheme { LibraryDetailScreenRoot(libraryId = appAuth.id, viewModel = viewModel) }
            }
        }
        waitForIdle()
        check()
    }

    @Test
    fun aTapOnTheWebsiteOpensItInTheBrowserAndTheAppStaysOnThePage() {
        val browser = RecordingUriHandler()
        rootTest(browser) {
            onNodeWithTag(LIBRARY_WEBSITE_TAG).performClick()
            waitForIdle()

            assertEquals(listOf("https://github.com/openid/AppAuth-iOS"), browser.opened)
            onNodeWithText("AppAuth for iOS").assertIsDisplayed()
            onNodeWithTag(LIBRARY_VERSION_TAG).assertIsDisplayed()
        }
    }

    @Test
    fun aDeviceThatCannotOpenTheAddressStaysOnThePage() {
        val browser = object : UriHandler {
            override fun openUri(uri: String) = throw IllegalArgumentException("No app opens $uri")
        }
        rootTest(browser) {
            onNodeWithTag(LIBRARY_WEBSITE_TAG).performClick()
            waitForIdle()

            onNodeWithText("AppAuth for iOS").assertIsDisplayed()
        }
    }
}
