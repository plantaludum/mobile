package org.plantaludum.mobileapp.features.credits

import androidx.compose.runtime.Composable
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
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
import org.plantaludum.mobileapp.core.ui.theme.PlantaludumTheme
import org.plantaludum.mobileapp.features.credits.presentation.credits.CREDITS_ACKNOWLEDGEMENTS_TAG
import org.plantaludum.mobileapp.features.credits.presentation.credits.CREDITS_LIBRARIES_TAG
import org.plantaludum.mobileapp.features.credits.presentation.credits.CREDITS_PHOTOS_TAG
import org.plantaludum.mobileapp.features.credits.presentation.credits.CREDITS_STATEMENT_TAG
import org.plantaludum.mobileapp.features.credits.presentation.credits.CreditsAction
import org.plantaludum.mobileapp.features.credits.presentation.credits.CreditsScreen
import plantaludum.shared.generated.resources.Res
import plantaludum.shared.generated.resources.credits_acknowledgements
import plantaludum.shared.generated.resources.credits_acknowledgements_line
import plantaludum.shared.generated.resources.credits_cd_back
import plantaludum.shared.generated.resources.credits_libraries
import plantaludum.shared.generated.resources.credits_libraries_line
import plantaludum.shared.generated.resources.credits_photos
import plantaludum.shared.generated.resources.credits_photos_line
import plantaludum.shared.generated.resources.credits_statement
import plantaludum.shared.generated.resources.credits_title
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** The texts of the screen in the language of the simulator, read in the composition under test. */
private class CreditsTexts {
    var title = ""
    var back = ""
    var statement = ""
    var photos = ""
    var photosLine = ""
    var libraries = ""
    var librariesLine = ""
    var acknowledgements = ""
    var acknowledgementsLine = ""

    @Composable
    fun Read() {
        title = stringResource(Res.string.credits_title)
        back = stringResource(Res.string.credits_cd_back)
        statement = stringResource(Res.string.credits_statement)
        photos = stringResource(Res.string.credits_photos)
        photosLine = stringResource(Res.string.credits_photos_line)
        libraries = stringResource(Res.string.credits_libraries)
        librariesLine = stringResource(Res.string.credits_libraries_line)
        acknowledgements = stringResource(Res.string.credits_acknowledgements)
        acknowledgementsLine = stringResource(Res.string.credits_acknowledgements_line)
    }
}

private const val ENGLISH_STATEMENT = "Plantaludum's code was written by language models, under human direction and review."
private const val FRENCH_STATEMENT = "Le code de Plantaludum a été écrit par des modèles de langage, sous direction et relecture humaines."

@OptIn(ExperimentalTestApi::class)
class CreditsScreenUiTest {

    private fun creditsTest(check: ComposeUiTest.(texts: CreditsTexts, actions: List<CreditsAction>) -> Unit) = runComposeUiTest {
        val texts = CreditsTexts()
        val actions = mutableListOf<CreditsAction>()
        setContent {
            texts.Read()
            PlantaludumTheme { CreditsScreen(onAction = { actions += it }) }
        }
        check(texts, actions)
    }

    @Test
    fun theScreenIsTitledAndItsBackControlIsLabelled() = creditsTest { texts, actions ->
        onNodeWithText(texts.title).assertIsDisplayed()

        onNodeWithContentDescription(texts.back).assertHasClickAction().performClick()
        assertEquals(listOf<CreditsAction>(CreditsAction.OnBackClick), actions)
    }

    @Test
    fun theStatementComesFirstThenThePhotosTheLibrariesAndTheAcknowledgements() = creditsTest { _, _ ->
        val tops = listOf(CREDITS_STATEMENT_TAG, CREDITS_PHOTOS_TAG, CREDITS_LIBRARIES_TAG, CREDITS_ACKNOWLEDGEMENTS_TAG)
            .map { onNodeWithTag(it).assertIsDisplayed().top() }

        assertEquals(tops.sorted(), tops)
        assertEquals(tops.size, tops.toSet().size)
    }

    @Test
    fun theStatementReadsAsTheSpecSaysInTheLanguageOfTheDevice() = creditsTest { texts, _ ->
        assertTrue(texts.statement == ENGLISH_STATEMENT || texts.statement == FRENCH_STATEMENT, texts.statement)
        onNodeWithText(texts.statement).assertIsDisplayed()
    }

    @Test
    fun aTapOnTheStatementDoesNothing() = creditsTest { texts, actions ->
        val card = onNodeWithTag(CREDITS_STATEMENT_TAG)
        val text = onNodeWithText(texts.statement)
        assertFalse(card.has(SemanticsActions.OnClick))
        assertFalse(text.has(SemanticsActions.OnClick))
        assertFalse(text.has(SemanticsProperties.Role))

        card.performClick()
        text.performClick()

        assertEquals(emptyList(), actions)
        onNodeWithText(texts.title).assertIsDisplayed()
    }

    @Test
    fun eachEntryIsReadWithItsTitleAndItsLineAsAButtonAndOpensItsPage() = creditsTest { texts, actions ->
        listOf(
            Triple(CREDITS_PHOTOS_TAG, listOf(texts.photos, texts.photosLine), CreditsAction.OnPhotoCreditsClick),
            Triple(CREDITS_LIBRARIES_TAG, listOf(texts.libraries, texts.librariesLine), CreditsAction.OnLibrariesClick),
            Triple(CREDITS_ACKNOWLEDGEMENTS_TAG, listOf(texts.acknowledgements, texts.acknowledgementsLine), CreditsAction.OnAcknowledgementsClick),
        ).forEach { (tag, spoken, _) ->
            val entry = onNodeWithTag(tag).assertIsEnabled().assertHasClickAction()
            assertEquals(spoken, entry.spoken(), tag)
            assertTrue(spoken.all { it.isNotBlank() }, tag)
            assertEquals(Role.Button, entry.fetchSemanticsNode().config.getOrNull(SemanticsProperties.Role), tag)
            assertFalse(entry.has(SemanticsProperties.Disabled), tag)
            entry.performClick()
        }

        assertEquals(
            listOf(CreditsAction.OnPhotoCreditsClick, CreditsAction.OnLibrariesClick, CreditsAction.OnAcknowledgementsClick),
            actions,
        )
    }
}
