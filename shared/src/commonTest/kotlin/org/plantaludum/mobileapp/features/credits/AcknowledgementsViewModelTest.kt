package org.plantaludum.mobileapp.features.credits

import org.plantaludum.mobileapp.features.credits.data.CREDITED_PROJECTS
import org.plantaludum.mobileapp.features.credits.data.CreditedProject
import org.plantaludum.mobileapp.features.credits.presentation.acknowledgements.AcknowledgementsAction
import org.plantaludum.mobileapp.features.credits.presentation.acknowledgements.AcknowledgementsState
import org.plantaludum.mobileapp.features.credits.presentation.acknowledgements.AcknowledgementsViewModel
import plantaludum.shared.generated.resources.Res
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

    @Test
    fun theBundledListCreditsModulithAndNothingElse() {
        assertEquals(listOf(modulith), CREDITED_PROJECTS)
    }

    @Test
    fun aProjectAddedToTheListIsShownAfterTheOthersWithNoOtherChange() {
        val added = CreditedProject("test-project", "someone", "https://example.org/test-project", null, Res.string.acknowledgements_modulith)

        val viewModel = AcknowledgementsViewModel(CREDITED_PROJECTS + added)

        assertEquals(AcknowledgementsState(listOf(modulith, added)), viewModel.state.value)
    }

    @Test
    fun aTapOnAProjectAndBackChangeNothing() {
        val viewModel = AcknowledgementsViewModel(CREDITED_PROJECTS)

        viewModel.onAction(AcknowledgementsAction.OnProjectClick(modulith.url))
        viewModel.onAction(AcknowledgementsAction.OnBackClick)

        assertEquals(AcknowledgementsState(listOf(modulith)), viewModel.state.value)
    }
}
