package org.plantaludum.mobileapp.features.credits

import androidx.compose.runtime.Composable
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.runComposeUiTest
import org.jetbrains.compose.resources.stringResource
import org.plantaludum.mobileapp.core.ui.components.LIST_LOADING_TAG
import org.plantaludum.mobileapp.core.ui.components.LIST_RETRY_TAG
import org.plantaludum.mobileapp.core.ui.theme.PlantaludumTheme
import org.plantaludum.mobileapp.features.credits.presentation.libraries.LIBRARIES_LIST_TAG
import org.plantaludum.mobileapp.features.credits.presentation.libraries.LibrariesAction
import org.plantaludum.mobileapp.features.credits.presentation.libraries.LibrariesScreen
import org.plantaludum.mobileapp.features.credits.presentation.libraries.LibrariesState
import org.plantaludum.mobileapp.features.credits.presentation.libraries.libraryEntryTag
import plantaludum.shared.generated.resources.Res
import plantaludum.shared.generated.resources.credits_cd_back
import plantaludum.shared.generated.resources.credits_libraries
import plantaludum.shared.generated.resources.libraries_empty
import plantaludum.shared.generated.resources.libraries_error
import plantaludum.shared.generated.resources.libraries_loading
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

private class LibrariesTexts {
    var title = ""
    var back = ""
    var loading = ""
    var error = ""
    var empty = ""

    @Composable
    fun Read() {
        title = stringResource(Res.string.credits_libraries)
        back = stringResource(Res.string.credits_cd_back)
        loading = stringResource(Res.string.libraries_loading)
        error = stringResource(Res.string.libraries_error)
        empty = stringResource(Res.string.libraries_empty)
    }
}

@OptIn(ExperimentalTestApi::class)
class LibrariesScreenUiTest {

    private val appAuth = library("net.openid:appauth", "appauth", "0.11.1")
    private val coil = library("io.coil-kt.coil3:coil", "Coil", "3.4.0")
    private val ktor = library("io.ktor:ktor-client-core", "Ktor", "3.5.0")
    private val unlicensed = library("example:unlicensed", "Unlicensed", "2.0.0", licenseName = null, licenseText = null)
    private val bare = library("example:bare", "Bare", version = null, licenseName = null, licenseText = null)

    private fun shown(vararg libraries: org.plantaludum.mobileapp.features.credits.domain.Library) =
        LibrariesState(isLoading = false, libraries = libraries.toList())

    private fun librariesTest(
        state: LibrariesState,
        check: ComposeUiTest.(texts: LibrariesTexts, actions: List<LibrariesAction>) -> Unit,
    ) = runComposeUiTest {
        val texts = LibrariesTexts()
        val actions = mutableListOf<LibrariesAction>()
        setContent {
            texts.Read()
            PlantaludumTheme { LibrariesScreen(state, onAction = { actions += it }) }
        }
        check(texts, actions)
    }

    @Test
    fun thePageIsTitledAndItsBackControlIsLabelled() = librariesTest(shown(ktor)) { texts, actions ->
        onNodeWithText(texts.title).assertIsDisplayed()

        onNodeWithContentDescription(texts.back).assertHasClickAction().performClick()
        assertEquals(listOf<LibrariesAction>(LibrariesAction.OnBackClick), actions)
    }

    @Test
    fun anEntryShowsTheNameTheVersionAndTheLicenceOfItsLibrary() = librariesTest(shown(ktor)) { _, _ ->
        onNodeWithText("Ktor").assertIsDisplayed()
        onNodeWithText("3.5.0 · $APACHE_NAME").assertIsDisplayed()
    }

    @Test
    fun aScreenReaderReadsTheNameTheVersionAndTheLicenceAsAnEntryThatCanBeUsed() = librariesTest(shown(ktor)) { _, actions ->
        val entry = onNodeWithTag(libraryEntryTag(ktor.id)).assertIsEnabled().assertHasClickAction()
        assertEquals(listOf("Ktor", "3.5.0 · $APACHE_NAME"), entry.spoken())
        assertEquals(Role.Button, entry.fetchSemanticsNode().config.getOrNull(SemanticsProperties.Role))
        assertFalse(entry.has(SemanticsProperties.Disabled))

        entry.performClick()
        assertEquals(listOf<LibrariesAction>(LibrariesAction.OnLibraryClick(ktor.id)), actions)
    }

    @Test
    fun aLibraryWithoutALicenceShowsItsNameAndItsVersionOnly() = librariesTest(shown(unlicensed, bare)) { _, _ ->
        assertEquals(listOf("Unlicensed", "2.0.0"), onNodeWithTag(libraryEntryTag(unlicensed.id)).spoken())
        assertEquals(listOf("Bare"), onNodeWithTag(libraryEntryTag(bare.id)).spoken())
    }

    @Test
    fun theEntriesFollowTheOrderOfTheList() = librariesTest(shown(appAuth, coil, ktor)) { _, _ ->
        val tops = listOf(appAuth, coil, ktor).map { onNodeWithTag(libraryEntryTag(it.id)).assertIsDisplayed().top() }

        assertEquals(tops.sorted(), tops)
        assertEquals(tops.size, tops.toSet().size)
    }

    @Test
    fun theLoadingOfTheListIsAnnounced() = librariesTest(LibrariesState(isLoading = true)) { texts, _ ->
        assertEquals(listOf(texts.loading), onNodeWithTag(LIST_LOADING_TAG).spoken())
        onNodeWithTag(LIBRARIES_LIST_TAG).assertDoesNotExist()
    }

    @Test
    fun aListThatCannotBeReadShowsAMessageAndRetry() = librariesTest(LibrariesState(isLoading = false, hasFailed = true)) { texts, actions ->
        onNodeWithText(texts.error).assertIsDisplayed()

        onNodeWithTag(LIST_RETRY_TAG).assertHasClickAction().performClick()
        assertEquals(listOf<LibrariesAction>(LibrariesAction.OnRetryClick), actions)
    }

    @Test
    fun anEmptyListShowsAMessageWithoutAction() = librariesTest(shown()) { texts, _ ->
        onNodeWithText(texts.empty).assertIsDisplayed()
        onNodeWithTag(LIST_RETRY_TAG).assertDoesNotExist()
    }
}
