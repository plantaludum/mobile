package org.plantaludum.mobileapp.features.feedback

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.plantaludum.mobileapp.core.domain.EmptyResult
import org.plantaludum.mobileapp.core.domain.Result
import org.plantaludum.mobileapp.features.favorites.FakeProfileSource
import org.plantaludum.mobileapp.features.feedback.domain.Feedback
import org.plantaludum.mobileapp.features.feedback.domain.FeedbackError
import org.plantaludum.mobileapp.features.feedback.domain.FeedbackRepository
import org.plantaludum.mobileapp.features.feedback.domain.FeedbackType
import org.plantaludum.mobileapp.features.feedback.presentation.feedback.FeedbackAction
import org.plantaludum.mobileapp.features.feedback.presentation.feedback.FeedbackState
import org.plantaludum.mobileapp.features.feedback.presentation.feedback.FeedbackViewModel
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

private class FakeFeedbackRepository(var answer: EmptyResult<FeedbackError> = Result.Success(Unit)) : FeedbackRepository {
    val sent = mutableListOf<Feedback>()

    /** When set, a call waits for it, so that a test can act while the request is in flight. */
    var gate: CompletableDeferred<Unit>? = null

    override suspend fun send(feedback: Feedback): EmptyResult<FeedbackError> {
        sent += feedback
        gate?.await()
        return answer
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class FeedbackViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private val repository = FakeFeedbackRepository()
    private val profile = FakeProfileSource()

    @BeforeTest
    fun setUp() = Dispatchers.setMain(dispatcher)

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private fun viewModel(signedIn: Boolean = false): FeedbackViewModel {
        profile.signIn(if (signedIn) "account-1" else null)
        return FeedbackViewModel(profile, repository)
    }

    private fun FeedbackViewModel.fill(type: FeedbackType = FeedbackType.Idea, message: String = "A dark theme, please.") {
        onAction(FeedbackAction.OnTypeSelect(type))
        onAction(FeedbackAction.OnMessageChange(message))
    }

    @Test
    fun theFormOpensEmptyAndCannotSend() {
        val state = viewModel(signedIn = true).state.value

        assertEquals(FeedbackState(isSignedIn = true), state)
        assertNull(state.type)
        assertFalse(state.canSend)
    }

    @Test
    fun sendNeedsATypeAndAValidMessage() {
        val withoutType = viewModel().apply { onAction(FeedbackAction.OnMessageChange("A valid message.")) }
        assertFalse(withoutType.state.value.canSend)

        val tooShort = viewModel().apply { fill(FeedbackType.Bug, "123456789") }
        assertFalse(tooShort.state.value.canSend)

        val ready = viewModel().apply { fill(FeedbackType.Idea, "1234567890") }
        assertTrue(ready.state.value.canSend)
    }

    @Test
    fun spacesAreNotAMessage() {
        val spaces = viewModel().apply { fill(message = " ".repeat(12)) }
        assertFalse(spaces.state.value.isMessageValid)

        val padded = viewModel().apply { fill(message = "12345678" + " ".repeat(10)) }
        assertFalse(padded.state.value.canSend)
    }

    @Test
    fun theCharacterAfterThe2000thIsDropped() {
        val viewModel = viewModel().apply { fill(message = "a".repeat(2000) + "b") }

        assertEquals("a".repeat(2000), viewModel.state.value.message)
        assertTrue(viewModel.state.value.canSend)
    }

    @Test
    fun choosingASecondTypeReplacesTheFirst() {
        val viewModel = viewModel()
        viewModel.onAction(FeedbackAction.OnTypeSelect(FeedbackType.Idea))
        viewModel.onAction(FeedbackAction.OnTypeSelect(FeedbackType.Bug))

        assertEquals(FeedbackType.Bug, viewModel.state.value.type)
    }

    @Test
    fun aGuestHasNoContactBoxAndSendsFalse() = runTest(dispatcher) {
        val viewModel = viewModel(signedIn = false).apply { fill() }
        viewModel.onAction(FeedbackAction.OnContactAllowedChange(true))
        assertFalse(viewModel.state.value.isSignedIn)
        assertFalse(viewModel.state.value.contactAllowed)

        viewModel.onAction(FeedbackAction.OnSend)
        advanceUntilIdle()

        assertEquals(listOf(Feedback(FeedbackType.Idea, "A dark theme, please.", contactAllowed = false)), repository.sent)
    }

    @Test
    fun aSignedInUserSendsTheAnswerOfTheContactBoxAndTheTrimmedMessage() = runTest(dispatcher) {
        val viewModel = viewModel(signedIn = true).apply { fill(message = "  A dark theme, please.\n\n") }
        viewModel.onAction(FeedbackAction.OnContactAllowedChange(true))

        viewModel.onAction(FeedbackAction.OnSend)
        advanceUntilIdle()

        assertEquals(listOf(Feedback(FeedbackType.Idea, "A dark theme, please.", contactAllowed = true)), repository.sent)
    }

    @Test
    fun aSessionThatEndsTakesTheContactAnswerAway() = runTest(dispatcher) {
        val viewModel = viewModel(signedIn = true)
        viewModel.onAction(FeedbackAction.OnContactAllowedChange(true))
        runCurrent()

        profile.signIn(null)
        runCurrent()

        assertFalse(viewModel.state.value.isSignedIn)
        assertFalse(viewModel.state.value.contactAllowed)
    }

    @Test
    fun twoTapsSendOneFeedbackAndTheFormDoesNotChangeMeanwhile() = runTest(dispatcher) {
        repository.gate = CompletableDeferred()
        val viewModel = viewModel().apply { fill() }

        viewModel.onAction(FeedbackAction.OnSend)
        viewModel.onAction(FeedbackAction.OnSend)
        runCurrent()
        assertTrue(viewModel.state.value.isSending)
        assertFalse(viewModel.state.value.canSend)
        viewModel.onAction(FeedbackAction.OnMessageChange("Another message, typed too late."))
        viewModel.onAction(FeedbackAction.OnTypeSelect(FeedbackType.Other))
        repository.gate!!.complete(Unit)
        advanceUntilIdle()

        assertEquals(1, repository.sent.size)
        assertEquals("A dark theme, please.", viewModel.state.value.message)
        assertEquals(FeedbackType.Idea, viewModel.state.value.type)
    }

    @Test
    fun aSuccessShowsTheThankYouState() = runTest(dispatcher) {
        val viewModel = viewModel().apply { fill() }

        viewModel.onAction(FeedbackAction.OnSend)
        advanceUntilIdle()

        assertTrue(viewModel.state.value.isSent)
        assertFalse(viewModel.state.value.isSending)
        // Nothing can be sent again from the thank-you state.
        viewModel.onAction(FeedbackAction.OnSend)
        advanceUntilIdle()
        assertEquals(1, repository.sent.size)
    }

    @Test
    fun everyErrorKeepsTheFormAndAllowsANewTry() = runTest(dispatcher) {
        listOf(FeedbackError.Network, FeedbackError.TooManyRequests, FeedbackError.Other).forEach { error ->
            repository.answer = Result.Error(error)
            val viewModel = viewModel(signedIn = true).apply { fill(FeedbackType.Bug, "The search field loses its text.") }
            viewModel.onAction(FeedbackAction.OnContactAllowedChange(true))

            viewModel.onAction(FeedbackAction.OnSend)
            advanceUntilIdle()

            val failed = viewModel.state.value
            assertEquals(error, failed.error)
            assertFalse(failed.isSent)
            assertEquals(FeedbackType.Bug, failed.type)
            assertEquals("The search field loses its text.", failed.message)
            assertTrue(failed.contactAllowed)
            assertTrue(failed.canSend)

            repository.answer = Result.Success(Unit)
            viewModel.onAction(FeedbackAction.OnSend)
            advanceUntilIdle()
            assertTrue(viewModel.state.value.isSent)
            assertNull(viewModel.state.value.error)
        }
    }

    @Test
    fun anEditClearsTheError() = runTest(dispatcher) {
        repository.answer = Result.Error(FeedbackError.Network)
        val viewModel = viewModel().apply { fill() }
        viewModel.onAction(FeedbackAction.OnSend)
        advanceUntilIdle()
        assertEquals(FeedbackError.Network, viewModel.state.value.error)

        viewModel.onAction(FeedbackAction.OnMessageChange("A dark theme, please!"))

        assertNull(viewModel.state.value.error)
    }
}
