package org.plantaludum.mobileapp.features.onboarding

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.plantaludum.mobileapp.core.analytics.Consent
import org.plantaludum.mobileapp.core.analytics.ConsentController
import org.plantaludum.mobileapp.core.analytics.ConsentGateState
import org.plantaludum.mobileapp.core.analytics.ConsentSync
import org.plantaludum.mobileapp.core.analytics.FakeConsentRepository
import org.plantaludum.mobileapp.core.analytics.FakeConsentStore
import org.plantaludum.mobileapp.core.analytics.RecordingAnalytics
import org.plantaludum.mobileapp.core.analytics.SessionEvents
import org.plantaludum.mobileapp.core.auth.model.SessionState
import org.plantaludum.mobileapp.features.onboarding.presentation.consent.ConsentAction
import org.plantaludum.mobileapp.features.onboarding.presentation.consent.ConsentViewModel
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class ConsentViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    @BeforeTest
    fun setUp() = Dispatchers.setMain(dispatcher)

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private val store = FakeConsentStore()
    private val analytics = RecordingAnalytics()
    private lateinit var consent: ConsentController

    private fun TestScope.settle() {
        advanceUntilIdle()
        runCurrent()
    }

    private fun TestScope.viewModel(): ConsentViewModel {
        consent = ConsentController(
            store = store,
            analytics = analytics,
            sync = ConsentSync(store, FakeConsentRepository()),
            sessionEvents = SessionEvents(analytics),
            session = MutableStateFlow(SessionState.Unauthenticated),
            guestRemembered = MutableStateFlow(true),
            scope = backgroundScope,
        )
        settle()
        assertEquals(ConsentGateState.Ask, consent.gate.value)
        return ConsentViewModel(consent)
    }

    @Test
    fun acceptStoresTheAnswerEnablesTheAnalyticsAndOpensTheMainArea() = runTest(dispatcher) {
        val viewModel = viewModel()

        viewModel.onAction(ConsentAction.OnAcceptClick)
        assertTrue(viewModel.state.value.isAnswering)
        settle()

        assertEquals(Consent.Accepted, store.stored.value)
        assertTrue(analytics.enabled)
        assertEquals(ConsentGateState.Open, consent.gate.value)
        assertFalse(viewModel.state.value.isAnswering)
    }

    @Test
    fun noThanksStoresTheAnswerLeavesTheAnalyticsDisabledAndOpensTheMainArea() = runTest(dispatcher) {
        val viewModel = viewModel()

        viewModel.onAction(ConsentAction.OnRefuseClick)
        settle()

        assertEquals(Consent.Refused, store.stored.value)
        assertFalse(analytics.enabled)
        assertTrue(analytics.sent.isEmpty())
        assertEquals(ConsentGateState.Open, consent.gate.value)
    }

    @Test
    fun anAnswerThatCannotBeStoredOpensTheMainAreaWithTheAnalyticsDisabled() = runTest(dispatcher) {
        val viewModel = viewModel()
        store.failing = true

        viewModel.onAction(ConsentAction.OnAcceptClick)
        settle()

        assertEquals(Consent.NotAsked, store.stored.value)
        assertFalse(analytics.enabled)
        assertEquals(ConsentGateState.Open, consent.gate.value)
        assertFalse(viewModel.state.value.isAnswering)
    }

    @Test
    fun aSecondTapWhileTheAnswerIsStoredIsIgnored() = runTest(dispatcher) {
        val viewModel = viewModel()

        viewModel.onAction(ConsentAction.OnAcceptClick)
        viewModel.onAction(ConsentAction.OnRefuseClick)
        settle()

        assertEquals(Consent.Accepted, store.stored.value)
    }
}
