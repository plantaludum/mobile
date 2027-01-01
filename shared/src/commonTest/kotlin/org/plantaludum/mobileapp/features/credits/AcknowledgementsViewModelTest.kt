package org.plantaludum.mobileapp.features.credits

import org.plantaludum.mobileapp.features.credits.data.CREDITED_PROJECTS
import org.plantaludum.mobileapp.features.credits.data.CreditedProject
import org.plantaludum.mobileapp.features.credits.presentation.acknowledgements.AcknowledgementsAction
import org.plantaludum.mobileapp.features.credits.presentation.acknowledgements.AcknowledgementsState
import org.plantaludum.mobileapp.features.credits.presentation.acknowledgements.AcknowledgementsViewModel
import plantaludum.shared.generated.resources.Res
import plantaludum.shared.generated.resources.acknowledgements_botascopia
import plantaludum.shared.generated.resources.acknowledgements_modulith
import kotlin.test.Test
import kotlin.test.assertEquals

class AcknowledgementsViewModelTest {

    private val modulith = CreditedProject(
        name = "modulith",
        author = "edreyer",
        url = "https://github.com/edreyer/modulith",
        license = "MIT",
        sentence = Res.string.acknowledgements_modulith,
    )

    private val botascopia = CreditedProject(
        name = "Botascopia",
        author = "Botascopia",
        url = "https://botascopia.inria.fr",
        license = null,
        sentence = Res.string.acknowledgements_botascopia,
    )

    @Test
    fun theBundledListCreditsModulithThenBotascopiaAndNothingElse() {
        assertEquals(listOf(modulith, botascopia), CREDITED_PROJECTS)
    }

    @Test
    fun aProjectAddedToTheListIsShownAfterTheOthersWithNoOtherChange() {
        val added = CreditedProject("test-project", "someone", "https://example.org/test-project", null, Res.string.acknowledgements_modulith)

        val viewModel = AcknowledgementsViewModel(CREDITED_PROJECTS + added)

        assertEquals(AcknowledgementsState(listOf(modulith, botascopia, added)), viewModel.state.value)
    }

    @Test
    fun aTapOnAProjectAndBackChangeNothing() {
        val viewModel = AcknowledgementsViewModel(CREDITED_PROJECTS)

        viewModel.onAction(AcknowledgementsAction.OnProjectClick(modulith.url))
        viewModel.onAction(AcknowledgementsAction.OnProjectClick(botascopia.url))
        viewModel.onAction(AcknowledgementsAction.OnBackClick)

        assertEquals(AcknowledgementsState(listOf(modulith, botascopia)), viewModel.state.value)
    }
}
