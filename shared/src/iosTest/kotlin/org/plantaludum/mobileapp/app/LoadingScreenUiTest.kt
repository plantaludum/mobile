package org.plantaludum.mobileapp.app

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.runComposeUiTest
import org.plantaludum.mobileapp.core.ui.theme.PlantaludumTheme
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class LoadingScreenUiTest {

    @Test
    fun showsTheNameAndTheInstalledVersion() = runComposeUiTest {
        setContent { PlantaludumTheme { LoadingScreen(version = "1.2.0") } }

        onNodeWithText("Plantaludum").assertIsDisplayed()
        onNodeWithText("Version 1.2.0").assertIsDisplayed()
    }

    @Test
    fun theNameIsAHeading() = runComposeUiTest {
        setContent { PlantaludumTheme { LoadingScreen(version = "1.2.0") } }

        onNodeWithText("Plantaludum").assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading))
    }

    @Test
    fun theLogoIsNotAnnounced() = runComposeUiTest {
        setContent { PlantaludumTheme { LoadingScreen(version = "1.2.0") } }

        val described = onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.ContentDescription))
            .fetchSemanticsNodes()
        assertEquals(0, described.size)
    }
}
