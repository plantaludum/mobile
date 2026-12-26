package org.plantaludum.mobileapp.features.`quiz-create`

import org.plantaludum.mobileapp.core.analytics.AnalyticsCall
import org.plantaludum.mobileapp.core.analytics.AnalyticsEvent
import org.plantaludum.mobileapp.core.analytics.RecordingAnalytics
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.plantaludum.mobileapp.core.domain.EmptyResult
import org.plantaludum.mobileapp.core.domain.Result
import org.plantaludum.mobileapp.features.`quiz-create`.domain.DraftSpecies
import org.plantaludum.mobileapp.features.`quiz-create`.domain.EditableQuiz
import org.plantaludum.mobileapp.features.`quiz-create`.domain.QuizCreateError
import org.plantaludum.mobileapp.features.`quiz-create`.domain.QuizCreateRepository
import org.plantaludum.mobileapp.features.`quiz-create`.domain.QuizVisibilityChoice
import org.plantaludum.mobileapp.features.`quiz-create`.presentation.CreateQuizAction
import org.plantaludum.mobileapp.features.`quiz-create`.presentation.CreateQuizEvent
import org.plantaludum.mobileapp.features.`quiz-create`.presentation.CreateQuizState
import org.plantaludum.mobileapp.features.`quiz-create`.presentation.CreateQuizViewModel
import org.plantaludum.mobileapp.features.`quiz-create`.presentation.QuizFormLoad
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
    data class Call(val name: String, val visibility: QuizVisibilityChoice, val taxonIds: List<String>)

    val calls = mutableListOf<Call>()

    /** When set, a call waits for it, so that a test can act while the request is in flight. */
    var gate: CompletableDeferred<Unit>? = null

    override suspend fun create(name: String, visibility: QuizVisibilityChoice, taxonIds: List<String>): Result<String, QuizCreateError> {
        calls += Call(name, visibility, taxonIds)
        gate?.await()
        return answer
    }

    data class Update(val quizId: String, val name: String, val visibility: QuizVisibilityChoice, val species: List<DraftSpecies>)

    val loads = mutableListOf<String>()
    val updates = mutableListOf<Update>()
    var loadAnswer: Result<EditableQuiz, QuizCreateError> = Result.Error(QuizCreateError.Unknown)
    var updateAnswer: EmptyResult<QuizCreateError> = Result.Success(Unit)

    override suspend fun load(quizId: String): Result<EditableQuiz, QuizCreateError> {
        loads += quizId
        gate?.await()
        return loadAnswer
    }

    override suspend fun update(
        quizId: String,
        name: String,
        visibility: QuizVisibilityChoice,
        species: List<DraftSpecies>,
    ): EmptyResult<QuizCreateError> {
        updates += Update(quizId, name, visibility, species)
        gate?.await()
        return updateAnswer
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class CreateQuizViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private val fourSpecies = listOf("1", "2", "3", "4")

    @BeforeTest
    fun setUp() = Dispatchers.setMain(dispatcher)

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private fun draft(id: String) = DraftSpecies(id, "Espèce $id", "Species $id L.")

    /** Replaces the draft's species, through the two actions the form offers. */
    private fun CreateQuizViewModel.setSpecies(taxonIds: List<String>) {
        state.value.taxonIds.forEach { onAction(CreateQuizAction.OnSpeciesRemoved(it)) }
        onAction(CreateQuizAction.OnSpeciesAdded(taxonIds.map(::draft)))
    }

    private fun CreateQuizViewModel.fill(name: String = "Fleurs", taxonIds: List<String> = fourSpecies) {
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

        viewModel.fill(name = "Fleurs", taxonIds = listOf("1", "2", "3"))
        assertFalse(viewModel.state.value.canSubmit)

        viewModel.setSpecies(fourSpecies)
        assertTrue(viewModel.state.value.canSubmit)
    }

    @Test
    fun aDisabledFormSendsNothing() = runTest(dispatcher) {
        val repository = FakeQuizCreateRepository()
        val viewModel = CreateQuizViewModel(repository)
        viewModel.fill(taxonIds = listOf("1", "2", "3"))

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
        viewModel.setSpecies(listOf("7", "3"))

        viewModel.onAction(CreateQuizAction.OnAddSpeciesClick)
        advanceUntilIdle()

        assertEquals(CreateQuizEvent.OpenSpeciesSelect(listOf("7", "3"), remainingSlots = 8), viewModel.events.first())
        assertTrue(repository.calls.isEmpty())
    }

    @Test
    fun addedSpeciesGoAfterTheDraftInSelectionOrder() {
        val viewModel = CreateQuizViewModel(FakeQuizCreateRepository())

        viewModel.onAction(CreateQuizAction.OnSpeciesAdded(listOf(draft("5"), draft("2"))))
        viewModel.onAction(CreateQuizAction.OnSpeciesAdded(listOf(draft("9"), draft("1"))))

        assertEquals(listOf("5", "2", "9", "1"), viewModel.state.value.taxonIds)
        assertEquals("Espèce 9", viewModel.state.value.species[2].vernacularName)
    }

    @Test
    fun removingASpeciesUpdatesTheCountAndThePublishRule() {
        val viewModel = CreateQuizViewModel(FakeQuizCreateRepository())
        viewModel.fill(taxonIds = listOf("1", "2", "3", "4", "5"))
        assertTrue(viewModel.state.value.canSubmit)

        viewModel.onAction(CreateQuizAction.OnSpeciesRemoved("3"))
        assertEquals(listOf("1", "2", "4", "5"), viewModel.state.value.taxonIds)
        assertTrue(viewModel.state.value.canSubmit)

        viewModel.onAction(CreateQuizAction.OnSpeciesRemoved("1"))
        assertEquals(3, viewModel.state.value.species.size)
        assertFalse(viewModel.state.value.hasEnoughSpecies)
        assertFalse(viewModel.state.value.canSubmit)
    }

    @Test
    fun theTrashIconAsksForAConfirmationWithoutChangingTheDraft() {
        val viewModel = CreateQuizViewModel(FakeQuizCreateRepository())
        viewModel.setSpecies(listOf("1", "2", "3"))

        viewModel.onAction(CreateQuizAction.OnRemoveSpeciesClick("2"))

        assertEquals(draft("2"), viewModel.state.value.pendingRemoval)
        assertEquals(listOf("1", "2", "3"), viewModel.state.value.taxonIds)
    }

    @Test
    fun cancellingTheConfirmationKeepsTheDraft() {
        val viewModel = CreateQuizViewModel(FakeQuizCreateRepository())
        viewModel.setSpecies(listOf("1", "2", "3"))

        viewModel.onAction(CreateQuizAction.OnRemoveSpeciesClick("2"))
        viewModel.onAction(CreateQuizAction.OnRemovalDismissed)

        assertNull(viewModel.state.value.pendingRemoval)
        assertEquals(listOf("1", "2", "3"), viewModel.state.value.taxonIds)
    }

    @Test
    fun confirmingTheRemovalRemovesTheSpecies() {
        val viewModel = CreateQuizViewModel(FakeQuizCreateRepository())
        viewModel.setSpecies(listOf("1", "2", "3"))

        viewModel.onAction(CreateQuizAction.OnRemoveSpeciesClick("2"))
        viewModel.onAction(CreateQuizAction.OnSpeciesRemoved("2"))

        assertNull(viewModel.state.value.pendingRemoval)
        assertEquals(listOf("1", "3"), viewModel.state.value.taxonIds)
    }

    @Test
    fun atTenSpeciesTheSpeciesScreenDoesNotOpen() = runTest(dispatcher) {
        val viewModel = CreateQuizViewModel(FakeQuizCreateRepository())
        viewModel.fill(taxonIds = (1..10).map { "$it" })

        assertTrue(viewModel.state.value.isAtCapacity)
        assertEquals(0, viewModel.state.value.remainingSlots)
        assertTrue(viewModel.state.value.canSubmit)

        viewModel.onAction(CreateQuizAction.OnAddSpeciesClick)
        advanceUntilIdle()

        viewModel.onAction(CreateQuizAction.OnSpeciesRemoved("10"))
        viewModel.onAction(CreateQuizAction.OnAddSpeciesClick)
        advanceUntilIdle()
        // Only the second click, below the cap, emitted an event.
        assertEquals(CreateQuizEvent.OpenSpeciesSelect((1..9).map { "$it" }, remainingSlots = 1), viewModel.events.first())
    }

    @Test
    fun duplicatesAndSpeciesBeyondTheCapAreDroppedAsADefence() {
        val viewModel = CreateQuizViewModel(FakeQuizCreateRepository())
        viewModel.setSpecies((1..8).map { "$it" })

        // The server exclusion and the species screen cap make this unreachable from the UI.
        viewModel.onAction(CreateQuizAction.OnSpeciesAdded(listOf(draft("2"), draft("9"), draft("10"), draft("11"))))

        assertEquals((1..10).map { "$it" }, viewModel.state.value.taxonIds)
    }

    @Test
    fun tenSpeciesArePublishedInTheirOrder() = runTest(dispatcher) {
        val repository = FakeQuizCreateRepository()
        val viewModel = CreateQuizViewModel(repository)
        val order = listOf("10", "3", "7", "1", "9", "2", "8", "4", "6", "5")
        viewModel.fill(taxonIds = order)

        viewModel.onAction(CreateQuizAction.OnSubmit)
        advanceUntilIdle()

        assertEquals(order, repository.calls.single().taxonIds)
    }

    @Test
    fun aCreatedQuizIsReportedOnceWithItsNumberOfSpeciesAndWithoutItsName() = runTest(dispatcher) {
        val analytics = RecordingAnalytics().apply { setEnabled(true) }
        val viewModel = CreateQuizViewModel(FakeQuizCreateRepository(), analytics)
        viewModel.fill(name = "Spring flowers", taxonIds = (1..8).map { it.toString() })

        viewModel.onAction(CreateQuizAction.OnSubmit)
        viewModel.onAction(CreateQuizAction.OnSubmit)
        advanceUntilIdle()

        assertEquals(listOf<AnalyticsEvent>(AnalyticsEvent.QuizCreated(speciesCount = 8)), analytics.events)
    }

    @Test
    fun aRefusedCreationIsNotReported() = runTest(dispatcher) {
        val analytics = RecordingAnalytics().apply { setEnabled(true) }
        val viewModel = CreateQuizViewModel(FakeQuizCreateRepository(Result.Error(QuizCreateError.Validation)), analytics)
        viewModel.fill()

        viewModel.onAction(CreateQuizAction.OnSubmit)
        advanceUntilIdle()

        assertTrue(analytics.calls.none { it is AnalyticsCall.Capture })
    }

    @Test
    fun theCreationFormClosesAtOnceEvenWhenItIsFilled() = runTest(dispatcher) {
        val viewModel = CreateQuizViewModel(FakeQuizCreateRepository())
        viewModel.fill()

        viewModel.onAction(CreateQuizAction.OnBack)

        assertFalse(viewModel.state.value.pendingDiscard)
        assertEquals(CreateQuizEvent.Close, viewModel.events.first())
    }

    // --- Edit mode ---

    private fun stored(
        count: Int = 6,
        visibility: QuizVisibilityChoice? = QuizVisibilityChoice.Private,
    ) = EditableQuiz("Alpine flowers", visibility, (1..count).map { draft("$it").copy(observationIds = listOf(it.toLong())) })

    private val repository = FakeQuizCreateRepository()

    private fun TestScope.editing(quiz: EditableQuiz = stored()): CreateQuizViewModel {
        repository.loadAnswer = Result.Success(quiz)
        return CreateQuizViewModel(repository, editedQuizId = "q1").also { advanceUntilIdle() }
    }

    private val CreateQuizViewModel.form get() = state.value

    @Test
    fun theEditFormLoadsThenShowsTheQuizInItsOrder() = runTest(dispatcher) {
        repository.loadAnswer = Result.Success(stored())
        repository.gate = CompletableDeferred()
        val viewModel = CreateQuizViewModel(repository, editedQuizId = "q1")
        runCurrent()
        assertEquals(QuizFormLoad.Loading, viewModel.form.load)

        repository.gate!!.complete(Unit)
        advanceUntilIdle()

        assertEquals(listOf("q1"), repository.loads)
        assertEquals(QuizFormLoad.Ready, viewModel.form.load)
        assertEquals("Alpine flowers", viewModel.form.name)
        assertEquals(QuizVisibilityChoice.Private, viewModel.form.visibility)
        assertEquals((1..6).map { "$it" }, viewModel.form.taxonIds)
        assertFalse(viewModel.form.canSubmit)
    }

    @Test
    fun aFailedLoadOffersARetryAndAMissingQuizDoesNot() = runTest(dispatcher) {
        repository.loadAnswer = Result.Error(QuizCreateError.Network)
        val viewModel = CreateQuizViewModel(repository, editedQuizId = "q1")
        advanceUntilIdle()
        assertEquals(QuizFormLoad.Failed(QuizCreateError.Network), viewModel.form.load)

        repository.loadAnswer = Result.Error(QuizCreateError.NotFound)
        viewModel.onAction(CreateQuizAction.OnRetryLoad)
        advanceUntilIdle()
        assertEquals(QuizFormLoad.NotFound, viewModel.form.load)

        viewModel.onAction(CreateQuizAction.OnRetryLoad)
        advanceUntilIdle()
        assertEquals(2, repository.loads.size)
        viewModel.onAction(CreateQuizAction.OnBack)
        assertEquals(CreateQuizEvent.Close, viewModel.events.first())
    }

    @Test
    fun aNameChangedThenRestoredIsNotADifference() = runTest(dispatcher) {
        val viewModel = editing()

        viewModel.onAction(CreateQuizAction.OnNameChange("Meadow flowers"))
        assertTrue(viewModel.form.canSubmit)
        viewModel.onAction(CreateQuizAction.OnNameChange(" Alpine flowers "))
        assertFalse(viewModel.form.isDirty)
        assertFalse(viewModel.form.canSubmit)
    }

    @Test
    fun theSpeciesRulesOfTheCreationApplyToAnEdit() = runTest(dispatcher) {
        val viewModel = editing(stored(count = 4))
        viewModel.onAction(CreateQuizAction.OnSpeciesRemoved("1"))
        assertFalse(viewModel.form.hasEnoughSpecies)
        assertFalse(viewModel.form.canSubmit)

        val five = editing(stored(count = 5))
        five.onAction(CreateQuizAction.OnSpeciesAdded(listOf(draft("9"))))
        assertEquals(listOf("1", "2", "3", "4", "5", "9"), five.form.taxonIds)
        assertTrue(five.form.canSubmit)
    }

    @Test
    fun aVisibilityThatIsNotOfferedOpensAsPrivateAndCountsAsADifference() = runTest(dispatcher) {
        assertEquals(QuizVisibilityChoice.Public, editing(stored(visibility = QuizVisibilityChoice.Public)).form.visibility)

        val shared = editing(stored(visibility = null))
        assertEquals(QuizVisibilityChoice.Private, shared.form.visibility)
        assertTrue(shared.form.canSubmit)

        shared.onAction(CreateQuizAction.OnSubmit)
        advanceUntilIdle()
        assertEquals(QuizVisibilityChoice.Private, repository.updates.single().visibility)
    }

    @Test
    fun aSaveSendsTheTrimmedNameAndThePinnedObservationsOnceForTwoTaps() = runTest(dispatcher) {
        val analytics = RecordingAnalytics().apply { setEnabled(true) }
        repository.loadAnswer = Result.Success(stored(count = 5))
        val viewModel = CreateQuizViewModel(repository, analytics, editedQuizId = "q1")
        advanceUntilIdle()
        viewModel.onAction(CreateQuizAction.OnNameChange("  Meadow  "))
        viewModel.onAction(CreateQuizAction.OnSpeciesRemoved("2"))
        viewModel.onAction(CreateQuizAction.OnSpeciesAdded(listOf(draft("9"))))
        repository.gate = CompletableDeferred()

        viewModel.onAction(CreateQuizAction.OnSubmit)
        viewModel.onAction(CreateQuizAction.OnSubmit)
        runCurrent()
        assertTrue(viewModel.form.isSubmitting)
        viewModel.onAction(CreateQuizAction.OnBack)
        assertFalse(viewModel.form.pendingDiscard)
        repository.gate!!.complete(Unit)
        advanceUntilIdle()

        val sent = repository.updates.single()
        assertEquals("q1", sent.quizId)
        assertEquals("Meadow", sent.name)
        assertEquals(listOf("1" to listOf(1L), "3" to listOf(3L), "4" to listOf(4L), "5" to listOf(5L), "9" to emptyList()), sent.species.map { it.taxonId to it.observationIds })
        assertEquals(CreateQuizEvent.Saved, viewModel.events.first())
        assertTrue(repository.calls.isEmpty())
        assertTrue(analytics.events.isEmpty())
    }

    @Test
    fun aFailedSaveKeepsTheFormUntilItIsChangedOrSavedAgain() = runTest(dispatcher) {
        val errors = listOf(
            QuizCreateError.Network, QuizCreateError.Validation, QuizCreateError.Auth, QuizCreateError.NotFound, QuizCreateError.Server,
        )
        for (error in errors) {
            repository.updates.clear()
            repository.updateAnswer = Result.Error(error)
            val viewModel = editing()
            viewModel.onAction(CreateQuizAction.OnNameChange("Meadow"))
            viewModel.onAction(CreateQuizAction.OnSubmit)
            advanceUntilIdle()

            assertEquals(error, viewModel.form.error)
            assertEquals("Meadow", viewModel.form.name)
            assertEquals(QuizFormLoad.Ready, viewModel.form.load)
            assertTrue(viewModel.form.canSubmit)
            assertEquals(1, repository.updates.size)

            viewModel.onAction(CreateQuizAction.OnNameChange("Meadows"))
            assertNull(viewModel.form.error)
        }
    }

    @Test
    fun leavingAnEditAsksOnlyWhenSomethingWouldBeLost() = runTest(dispatcher) {
        val viewModel = editing()
        viewModel.onAction(CreateQuizAction.OnNameChange("Meadow"))

        viewModel.onAction(CreateQuizAction.OnBack)
        assertTrue(viewModel.form.pendingDiscard)

        viewModel.onAction(CreateQuizAction.OnDiscardDismissed)
        assertFalse(viewModel.form.pendingDiscard)
        assertEquals("Meadow", viewModel.form.name)

        viewModel.onAction(CreateQuizAction.OnBack)
        viewModel.onAction(CreateQuizAction.OnDiscardConfirmed)
        assertEquals(CreateQuizEvent.Close, viewModel.events.first())
        assertTrue(repository.updates.isEmpty())

        val untouched = editing()
        untouched.onAction(CreateQuizAction.OnBack)
        assertFalse(untouched.form.pendingDiscard)
        assertEquals(CreateQuizEvent.Close, untouched.events.first())
    }
}
