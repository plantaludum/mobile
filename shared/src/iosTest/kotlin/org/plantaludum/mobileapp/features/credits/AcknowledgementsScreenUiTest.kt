package org.plantaludum.mobileapp.features.credits

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalUriHandler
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
import org.plantaludum.mobileapp.core.ui.theme.PlantaludumTheme
import org.plantaludum.mobileapp.features.credits.data.CREDITED_PROJECTS
import org.plantaludum.mobileapp.features.credits.data.CreditedProject
import org.plantaludum.mobileapp.features.credits.presentation.acknowledgements.AcknowledgementsAction
import org.plantaludum.mobileapp.features.credits.presentation.acknowledgements.AcknowledgementsScreen
import org.plantaludum.mobileapp.features.credits.presentation.acknowledgements.AcknowledgementsScreenRoot
import org.plantaludum.mobileapp.features.credits.presentation.acknowledgements.AcknowledgementsState
import org.plantaludum.mobileapp.features.credits.presentation.acknowledgements.AcknowledgementsViewModel
import org.plantaludum.mobileapp.features.credits.presentation.acknowledgements.creditedProjectTag
import plantaludum.shared.generated.resources.Res
import plantaludum.shared.generated.resources.acknowledgements_botascopia
import plantaludum.shared.generated.resources.acknowledgements_intro
import plantaludum.shared.generated.resources.acknowledgements_licence
import plantaludum.shared.generated.resources.acknowledgements_modulith
import plantaludum.shared.generated.resources.credits_acknowledgements
import plantaludum.shared.generated.resources.credits_cd_back
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

private class AcknowledgementsTexts {
    var title = ""
    var back = ""
    var intro = ""
    var mitLicence = ""
    var modulith = ""
    var botascopia = ""

    @Composable
    fun Read() {
        title = stringResource(Res.string.credits_acknowledgements)
        back = stringResource(Res.string.credits_cd_back)
        intro = stringResource(Res.string.acknowledgements_intro)
        mitLicence = stringResource(Res.string.acknowledgements_licence, "MIT")
        modulith = stringResource(Res.string.acknowledgements_modulith)
        botascopia = stringResource(Res.string.acknowledgements_botascopia)
    }
}

@OptIn(ExperimentalTestApi::class)
class AcknowledgementsScreenUiTest {

    private val modulithUrl = "https://github.com/edreyer/modulith"
    private val botascopiaUrl = "https://botascopia.inria.fr"
    private val unlicensed = CreditedProject(
        name = "test-project",
        author = "someone",
        url = "https://example.org/test-project",
        license = null,
        sentence = Res.string.acknowledgements_modulith,
    )

    private fun acknowledgementsTest(
        projects: List<CreditedProject> = CREDITED_PROJECTS,
        check: ComposeUiTest.(texts: AcknowledgementsTexts, actions: List<AcknowledgementsAction>) -> Unit,
    ) = runComposeUiTest {
        val texts = AcknowledgementsTexts()
        val actions = mutableListOf<AcknowledgementsAction>()
        setContent {
            texts.Read()
            PlantaludumTheme { AcknowledgementsScreen(AcknowledgementsState(projects), onAction = { actions += it }) }
        }
        check(texts, actions)
    }

    @Test
    fun thePageIsTitledIntroducedAndItsBackControlIsLabelled() = acknowledgementsTest { texts, actions ->
        onNodeWithText(texts.title).assertIsDisplayed()
        onNodeWithText(texts.intro).assertIsDisplayed()

        onNodeWithContentDescription(texts.back).assertHasClickAction().performClick()
        assertEquals(listOf<AcknowledgementsAction>(AcknowledgementsAction.OnBackClick), actions)
    }

    @Test
    fun modulithIsListedWithItsAuthorItsLicenceAndWhatTheApiOwesToIt() = acknowledgementsTest { texts, _ ->
        val spoken = onNodeWithTag(creditedProjectTag("modulith")).assertIsDisplayed().spoken()

        assertEquals(listOf("modulith", "edreyer · ${texts.mitLicence}\n${texts.modulith}"), spoken)
        assertTrue("MIT" in texts.mitLicence, texts.mitLicence)
        assertTrue("API" in texts.modulith && "Plantaludum" in texts.modulith, texts.modulith)
    }

    @Test
    fun botascopiaIsListedUnderModulithWithoutALicenceAndWithTheSentenceAboutTheSpeciesDescriptions() = acknowledgementsTest { texts, actions ->
        val entry = onNodeWithTag(creditedProjectTag("Botascopia")).assertIsDisplayed().assertHasClickAction()

        assertEquals(listOf("Botascopia", "Botascopia\n${texts.botascopia}"), entry.spoken())
        assertTrue("description" in texts.botascopia && "Plantaludum" in texts.botascopia, texts.botascopia)
        assertTrue(
            onNodeWithTag(creditedProjectTag("modulith")).fetchSemanticsNode().positionInRoot.y < entry.fetchSemanticsNode().positionInRoot.y,
        )

        entry.performClick()
        assertEquals(listOf<AcknowledgementsAction>(AcknowledgementsAction.OnProjectClick(botascopiaUrl)), actions)
    }

    @Test
    fun aScreenReaderReadsTheNameTheAuthorAndTheSentenceAsAnEntryThatCanBeUsed() = acknowledgementsTest { texts, actions ->
        val entry = onNodeWithTag(creditedProjectTag("modulith")).assertIsEnabled().assertHasClickAction()
        val spoken = entry.spoken().joinToString(" ")
        listOf("modulith", "edreyer", texts.modulith).forEach { assertTrue(it in spoken, "$it in $spoken") }
        assertEquals(Role.Button, entry.fetchSemanticsNode().config.getOrNull(SemanticsProperties.Role))
        assertFalse(entry.has(SemanticsProperties.Disabled))

        entry.performClick()
        assertEquals(listOf<AcknowledgementsAction>(AcknowledgementsAction.OnProjectClick(modulithUrl)), actions)
    }

    @Test
    fun aProjectWithoutALicenceShowsItsNameItsAuthorAndItsSentenceOnly() = acknowledgementsTest(listOf(unlicensed)) { texts, _ ->
        assertEquals(listOf("test-project", "someone\n${texts.modulith}"), onNodeWithTag(creditedProjectTag("test-project")).spoken())
    }

    @Test
    fun aProjectAddedToTheListIsShownUnderTheOthersWithTheSameLayout() = acknowledgementsTest(CREDITED_PROJECTS + unlicensed) { _, _ ->
        val first = onNodeWithTag(creditedProjectTag("modulith")).assertIsDisplayed().fetchSemanticsNode()
        val added = onNodeWithTag(creditedProjectTag("test-project")).assertIsDisplayed().assertHasClickAction().fetchSemanticsNode()

        assertTrue(first.positionInRoot.y < added.positionInRoot.y)
        assertEquals(first.positionInRoot.x, added.positionInRoot.x)
        assertEquals(first.size, added.size)
    }

    @Test
    fun aTapOnAProjectOpensItsPageInTheBrowserAndTheAppStaysOnThePage() = runComposeUiTest {
        val browser = RecordingUriHandler()
        val texts = AcknowledgementsTexts()
        val viewModel = AcknowledgementsViewModel(CREDITED_PROJECTS)
        setContent {
            texts.Read()
            CompositionLocalProvider(LocalUriHandler provides browser) {
                PlantaludumTheme { AcknowledgementsScreenRoot(viewModel = viewModel) }
            }
        }

        onNodeWithTag(creditedProjectTag("modulith")).performClick()
        waitForIdle()

        assertEquals(listOf(modulithUrl), browser.opened)
        onNodeWithText(texts.title).assertIsDisplayed()
        onNodeWithTag(creditedProjectTag("modulith")).assertIsDisplayed()

        onNodeWithTag(creditedProjectTag("Botascopia")).performClick()
        waitForIdle()

        assertEquals(listOf(modulithUrl, botascopiaUrl), browser.opened)
        onNodeWithText(texts.title).assertIsDisplayed()
        onNodeWithTag(creditedProjectTag("Botascopia")).assertIsDisplayed()
    }
}
