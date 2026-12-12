package org.plantaludum.mobileapp.features.`quiz-create`

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.plantaludum.mobileapp.core.domain.Result
import org.plantaludum.mobileapp.features.`quiz-create`.domain.DraftSpecies
import org.plantaludum.mobileapp.features.`quiz-create`.domain.QuizCreateError
import org.plantaludum.mobileapp.features.`quiz-create`.domain.QuizCreateRepository
import org.plantaludum.mobileapp.features.`quiz-create`.domain.QuizVisibilityChoice
import org.plantaludum.mobileapp.features.`quiz-create`.presentation.CreateQuizAction
import org.plantaludum.mobileapp.features.`quiz-create`.presentation.CreateQuizEvent
import org.plantaludum.mobileapp.features.`quiz-create`.presentation.CreateQuizState
import org.plantaludum.mobileapp.features.`quiz-create`.presentation.CreateQuizViewModel
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

private class FakeQuizCreateRepository(
    var answer: Result<String, QuizCreateError> = Result.Success("new-quiz"),
) : QuizCreateRepository {
    data class Call(val name: String, val visibility: QuizVisibilityChoice, val taxonIds: List<Long>)

    val calls = mutableListOf<Call>()

    /** When set, a call waits for it, so that a test can act while the request is in flight. */
    var gate: CompletableDeferred<Unit>? = null

    override suspend fun create(name: String, visibility: QuizVisibilityChoice, taxonIds: List<Long>): Result<String, QuizCreateError> {
        calls += Call(name, visibility, taxonIds)
        gate?.await()
        return answer
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class CreateQuizViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private val fourSpecies = listOf(1L, 2L, 3L, 4L)

    @BeforeTest
    fun setUp() = Dispatchers.setMain(dispatcher)

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private fun draft(id: Long) = DraftSpecies(id, "Espèce $id", "Species $id L.")

    /** Replaces the draft's species, through the two actions the form offers. */
    private fun CreateQuizViewModel.setSpecies(taxonIds: List<Long>) {
        state.value.taxonIds.forEach { onAction(CreateQuizAction.OnSpeciesRemoved(it)) }
        onAction(CreateQuizAction.OnSpeciesAdded(taxonIds.map(::draft)))
    }

    private fun CreateQuizViewModel.fill(name: String = "Fleurs", taxonIds: List<Long> = fourSpecies) {
        onAction(CreateQuizAction.OnNameChange(name))
        setSpecies(taxonIds)
    }

    @Test
    fun theBlankFormIsPrivateAndCannotBeSubmitted() {
        val state = CreateQuizViewModel(FakeQuizCreateRepository()).state.value

        assertEquals(CreateQuizState(), state)
        assertEquals(QuizVisibilityChoice.Private, state.visibility)
        assertFalse(state.canSubmit)
    }

    @Test
    fun aBlankNameOrFewerThanFourSpeciesKeepTheButtonDisabled() {
        val viewModel = CreateQuizViewModel(FakeQuizCreateRepository())

        viewModel.fill(name = "   ")
        assertFalse(viewModel.state.value.canSubmit)

        viewModel.fill(name = "Fleurs", taxonIds = listOf(1L, 2L, 3L))
        assertFalse(viewModel.state.value.canSubmit)

        viewModel.setSpecies(fourSpecies)
        assertTrue(viewModel.state.value.canSubmit)
    }

    @Test
    fun aDisabledFormSendsNothing() = runTest(dispatcher) {
        val repository = FakeQuizCreateRepository()
        val viewModel = CreateQuizViewModel(repository)
        viewModel.fill(taxonIds = listOf(1L, 2L, 3L))

        viewModel.onAction(CreateQuizAction.OnSubmit)
        advanceUntilIdle()

        assertTrue(repository.calls.isEmpty())
    }

    @Test
    fun theNameIsTrimmedAndTheVisibilityIsSent() = runTest(dispatcher) {
        val repository = FakeQuizCreateRepository()
        val viewModel = CreateQuizViewModel(repository)
        viewModel.fill(name = "  Fleurs de ma cour  ")
        viewModel.onAction(CreateQuizAction.OnVisibilityChange(QuizVisibilityChoice.Public))

        viewModel.onAction(CreateQuizAction.OnSubmit)
        advanceUntilIdle()

        assertEquals(listOf(FakeQuizCreateRepository.Call("Fleurs de ma cour", QuizVisibilityChoice.Public, fourSpecies)), repository.calls)
    }

    @Test
    fun aDoubleTapSendsOneRequestAndTheFormIsBusyMeanwhile() = runTest(dispatcher) {
        val repository = FakeQuizCreateRepository().apply { gate = CompletableDeferred() }
        val viewModel = CreateQuizViewModel(repository)
        viewModel.fill()

        viewModel.onAction(CreateQuizAction.OnSubmit)
        runCurrent()
        assertTrue(viewModel.state.value.isSubmitting)
        assertFalse(viewModel.state.value.canSubmit)
        viewModel.onAction(CreateQuizAction.OnSubmit)
        repository.gate!!.complete(Unit)
        advanceUntilIdle()

        assertEquals(1, repository.calls.size)
    }

    @Test
    fun aSuccessEmitsOneCreatedEventAndKeepsTheFormLocked() = runTest(dispatcher) {
        val repository = FakeQuizCreateRepository()
        val viewModel = CreateQuizViewModel(repository)
        viewModel.fill()

        viewModel.onAction(CreateQuizAction.OnSubmit)
        advanceUntilIdle()

        assertEquals(CreateQuizEvent.Created("new-quiz"), viewModel.events.first())
        viewModel.onAction(CreateQuizAction.OnSubmit)
        advanceUntilIdle()
        assertEquals(1, repository.calls.size)
    }

    @Test
    fun everyErrorKeepsTheFormAndAllowsANewAttempt() = runTest(dispatcher) {
        val errors = listOf(QuizCreateError.Validation, QuizCreateError.Auth, QuizCreateError.Server, QuizCreateError.Network)
        for (error in errors) {
            val repository = FakeQuizCreateRepository(Result.Error(error))
            val viewModel = CreateQuizViewModel(repository)
            viewModel.fill()

            viewModel.onAction(CreateQuizAction.OnSubmit)
            advanceUntilIdle()

            val state = viewModel.state.value
            assertEquals(error, state.error)
            assertEquals("Fleurs", state.name)
            assertEquals(fourSpecies, state.taxonIds)
            assertTrue(state.canSubmit)

            repository.answer = Result.Success("new-quiz")
            viewModel.onAction(CreateQuizAction.OnSubmit)
            advanceUntilIdle()
            assertEquals(2, repository.calls.size)
            assertEquals(CreateQuizEvent.Created("new-quiz"), viewModel.events.first())
        }
    }

    @Test
    fun editingTheFormClearsTheError() = runTest(dispatcher) {
        val viewModel = CreateQuizViewModel(FakeQuizCreateRepository(Result.Error(QuizCreateError.Server)))
        viewModel.fill()
        viewModel.onAction(CreateQuizAction.OnSubmit)
        advanceUntilIdle()

        viewModel.onAction(CreateQuizAction.OnNameChange("Fleurs !"))

        assertNull(viewModel.state.value.error)
    }

    @Test
    fun theVisibilityGoesBackAndForth() {
        val viewModel = CreateQuizViewModel(FakeQuizCreateRepository())

        viewModel.onAction(CreateQuizAction.OnVisibilityChange(QuizVisibilityChoice.Public))
        assertEquals(QuizVisibilityChoice.Public, viewModel.state.value.visibility)
        viewModel.onAction(CreateQuizAction.OnVisibilityChange(QuizVisibilityChoice.Private))
        assertEquals(QuizVisibilityChoice.Private, viewModel.state.value.visibility)
    }

    @Test
    fun addingASpeciesOpensTheSpeciesScreenWithTheDraftAndTheFreeSlots() = runTest(dispatcher) {
        val repository = FakeQuizCreateRepository()
        val viewModel = CreateQuizViewModel(repository)
        viewModel.setSpecies(listOf(7L, 3L))

        viewModel.onAction(CreateQuizAction.OnAddSpeciesClick)
        advanceUntilIdle()

        assertEquals(CreateQuizEvent.OpenSpeciesSelect(listOf(7L, 3L), remainingSlots = 8), viewModel.events.first())
        assertTrue(repository.calls.isEmpty())
    }

    @Test
    fun addedSpeciesGoAfterTheDraftInSelectionOrder() {
        val viewModel = CreateQuizViewModel(FakeQuizCreateRepository())

        viewModel.onAction(CreateQuizAction.OnSpeciesAdded(listOf(draft(5), draft(2))))
        viewModel.onAction(CreateQuizAction.OnSpeciesAdded(listOf(draft(9), draft(1))))

        assertEquals(listOf(5L, 2L, 9L, 1L), viewModel.state.value.taxonIds)
        assertEquals("Espèce 9", viewModel.state.value.species[2].vernacularName)
    }

    @Test
    fun removingASpeciesUpdatesTheCountAndThePublishRule() {
        val viewModel = CreateQuizViewModel(FakeQuizCreateRepository())
        viewModel.fill(taxonIds = listOf(1L, 2L, 3L, 4L, 5L))
        assertTrue(viewModel.state.value.canSubmit)

        viewModel.onAction(CreateQuizAction.OnSpeciesRemoved(3L))
        assertEquals(listOf(1L, 2L, 4L, 5L), viewModel.state.value.taxonIds)
        assertTrue(viewModel.state.value.canSubmit)

        viewModel.onAction(CreateQuizAction.OnSpeciesRemoved(1L))
        assertEquals(3, viewModel.state.value.species.size)
        assertFalse(viewModel.state.value.hasEnoughSpecies)
        assertFalse(viewModel.state.value.canSubmit)
    }

    @Test
    fun theTrashIconAsksForAConfirmationWithoutChangingTheDraft() {
        val viewModel = CreateQuizViewModel(FakeQuizCreateRepository())
        viewModel.setSpecies(listOf(1L, 2L, 3L))

        viewModel.onAction(CreateQuizAction.OnRemoveSpeciesClick(2L))

        assertEquals(draft(2), viewModel.state.value.pendingRemoval)
        assertEquals(listOf(1L, 2L, 3L), viewModel.state.value.taxonIds)
    }

    @Test
    fun cancellingTheConfirmationKeepsTheDraft() {
        val viewModel = CreateQuizViewModel(FakeQuizCreateRepository())
        viewModel.setSpecies(listOf(1L, 2L, 3L))

        viewModel.onAction(CreateQuizAction.OnRemoveSpeciesClick(2L))
        viewModel.onAction(CreateQuizAction.OnRemovalDismissed)

        assertNull(viewModel.state.value.pendingRemoval)
        assertEquals(listOf(1L, 2L, 3L), viewModel.state.value.taxonIds)
    }

    @Test
    fun confirmingTheRemovalRemovesTheSpecies() {
        val viewModel = CreateQuizViewModel(FakeQuizCreateRepository())
        viewModel.setSpecies(listOf(1L, 2L, 3L))

        viewModel.onAction(CreateQuizAction.OnRemoveSpeciesClick(2L))
        viewModel.onAction(CreateQuizAction.OnSpeciesRemoved(2L))

        assertNull(viewModel.state.value.pendingRemoval)
        assertEquals(listOf(1L, 3L), viewModel.state.value.taxonIds)
    }

    @Test
    fun atTenSpeciesTheSpeciesScreenDoesNotOpen() = runTest(dispatcher) {
        val viewModel = CreateQuizViewModel(FakeQuizCreateRepository())
        viewModel.fill(taxonIds = (1L..10L).toList())

        assertTrue(viewModel.state.value.isAtCapacity)
        assertEquals(0, viewModel.state.value.remainingSlots)
        assertTrue(viewModel.state.value.canSubmit)

        viewModel.onAction(CreateQuizAction.OnAddSpeciesClick)
        advanceUntilIdle()

        viewModel.onAction(CreateQuizAction.OnSpeciesRemoved(10L))
        viewModel.onAction(CreateQuizAction.OnAddSpeciesClick)
        advanceUntilIdle()
        // Only the second click, below the cap, emitted an event.
        assertEquals(CreateQuizEvent.OpenSpeciesSelect((1L..9L).toList(), remainingSlots = 1), viewModel.events.first())
    }

    @Test
    fun duplicatesAndSpeciesBeyondTheCapAreDroppedAsADefence() {
        val viewModel = CreateQuizViewModel(FakeQuizCreateRepository())
        viewModel.setSpecies((1L..8L).toList())

        // The server exclusion and the species screen cap make this unreachable from the UI.
        viewModel.onAction(CreateQuizAction.OnSpeciesAdded(listOf(draft(2), draft(9), draft(10), draft(11))))

        assertEquals((1L..10L).toList(), viewModel.state.value.taxonIds)
    }

    @Test
    fun tenSpeciesArePublishedInTheirOrder() = runTest(dispatcher) {
        val repository = FakeQuizCreateRepository()
        val viewModel = CreateQuizViewModel(repository)
        val order = listOf(10L, 3L, 7L, 1L, 9L, 2L, 8L, 4L, 6L, 5L)
        viewModel.fill(taxonIds = order)

        viewModel.onAction(CreateQuizAction.OnSubmit)
        advanceUntilIdle()

        assertEquals(order, repository.calls.single().taxonIds)
    }
}
