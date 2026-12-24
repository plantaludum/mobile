package org.plantaludum.mobileapp.core.analytics

import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.plantaludum.mobileapp.core.auth.model.SessionState
import org.plantaludum.mobileapp.core.auth.model.TokenSet
import org.plantaludum.mobileapp.core.auth.service.testIdToken
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds
import kotlin.time.ExperimentalTime
import kotlin.time.Instant

@OptIn(ExperimentalCoroutinesApi::class, ExperimentalTime::class)
class ConsentControllerTest {

    private val store = FakeConsentStore()
    private val repository = FakeConsentRepository()
    private val analytics = RecordingAnalytics()
    private val sessionEvents = SessionEvents(analytics)
    private val session = MutableStateFlow<SessionState>(SessionState.Loading)
    private val guestRemembered = MutableStateFlow(false)

    private fun account(subject: String) = SessionState.Authenticated(
        TokenSet("access-$subject", "refresh-$subject", testIdToken(subject), Instant.DISTANT_FUTURE),
    )

    /** A launch: the controller starts and everything that needs no waiting has run. */
    private fun TestScope.launch(events: SessionEvents = sessionEvents): ConsentController =
        ConsentController(store, analytics, ConsentSync(store, repository), events, session, guestRemembered, backgroundScope)
            .also { runCurrent() }

    private fun TestScope.guest(): ConsentController {
        guestRemembered.value = true
        session.value = SessionState.Unauthenticated
        return launch()
    }

    private fun TestScope.signedIn(subject: String = "user-a"): ConsentController {
        session.value = account(subject)
        return launch()
    }

    private val enabling get() = analytics.calls.filterIsInstance<AnalyticsCall.SetEnabled>().map { it.enabled }

    // Answers on the device

    @Test
    fun nothingIsEnabledWhileTheConsentWasNeverAnswered() = runTest {
        val controller = guest()

        assertEquals(ConsentGateState.Ask, controller.gate.value)
        assertTrue(analytics.calls.isEmpty())
    }

    @Test
    fun acceptingStoresTheAnswerEnablesTheAnalyticsAndOpensTheGate() = runTest {
        val controller = guest()

        controller.accept()
        runCurrent()

        assertEquals(Consent.Accepted, store.stored.value)
        assertEquals(listOf<AnalyticsCall>(AnalyticsCall.SetEnabled(true)), analytics.calls)
        assertEquals(ConsentGateState.Open, controller.gate.value)
    }

    @Test
    fun refusingStoresTheAnswerLeavesTheAnalyticsDisabledAndOpensTheGate() = runTest {
        val controller = guest()

        controller.refuse()
        runCurrent()

        assertEquals(Consent.Refused, store.stored.value)
        assertFalse(analytics.enabled)
        assertTrue(enabling.none { it })
        assertEquals(ConsentGateState.Open, controller.gate.value)
    }

    @Test
    fun aStoredAgreementEnablesTheAnalyticsAtLaunch() = runTest {
        store.stored.value = Consent.Accepted

        val controller = guest()

        assertTrue(analytics.enabled)
        assertEquals(ConsentGateState.Open, controller.gate.value)
        assertEquals(Consent.Accepted, controller.consent.value)
    }

    @Test
    fun aStoredRefusalOpensTheGateWithoutEnablingAnything() = runTest {
        store.stored.value = Consent.Refused

        val controller = guest()

        assertTrue(analytics.calls.isEmpty())
        assertEquals(ConsentGateState.Open, controller.gate.value)
    }

    @Test
    fun aWithdrawalDisablesTheAnalyticsThenResetsTheIdentity() = runTest {
        store.stored.value = Consent.Accepted
        val controller = guest()

        controller.refuse()
        runCurrent()

        assertEquals(
            listOf(AnalyticsCall.SetEnabled(true), AnalyticsCall.SetEnabled(false), AnalyticsCall.Reset),
            analytics.calls,
        )
    }

    @Test
    fun aConsentGivenAfterARefusalEnablesTheAnalytics() = runTest {
        store.stored.value = Consent.Refused
        val controller = guest()

        controller.accept()
        runCurrent()

        assertTrue(analytics.enabled)
    }

    @Test
    fun anAgreementThatCannotBeStoredOpensTheGateAndSendsNothing() = runTest {
        val controller = guest()
        store.failing = true

        controller.accept()
        runCurrent()

        assertEquals(ConsentGateState.Open, controller.gate.value)
        assertFalse(analytics.enabled)
        assertTrue(enabling.none { it })
        // Nothing is stored, so the next launch asks again.
        assertEquals(Consent.NotAsked, store.stored.value)
    }

    @Test
    fun aWithdrawalThatCannotBeStoredStillDisablesTheAnalytics() = runTest {
        store.stored.value = Consent.Accepted
        val controller = guest()
        store.failing = true

        controller.refuse()
        runCurrent()

        assertFalse(analytics.enabled)
        assertEquals(AnalyticsCall.Reset, analytics.calls.last())
        assertEquals(Consent.Accepted, controller.consent.value)
    }

    @Test
    fun anAgreementThatCannotBeStoredOverARefusalLeavesTheAnalyticsDisabled() = runTest {
        store.stored.value = Consent.Refused
        val controller = guest()
        store.failing = true

        controller.accept()
        runCurrent()

        assertFalse(analytics.enabled)
        assertEquals(Consent.Refused, controller.consent.value)
    }

    // End of a session

    @Test
    fun aSessionThatEndsForgetsTheAnswerDisablesTheAnalyticsAndResetsTheIdentity() = runTest {
        store.stored.value = Consent.Accepted
        repository.account = AccountConsent.Accepted
        val controller = signedIn()
        store.pendingAnswer = "user-a" to true
        assertTrue(analytics.enabled)

        // A sign-out, a session refused by the server and an account deletion all show as this.
        session.value = SessionState.Unauthenticated
        runCurrent()

        assertEquals(Consent.NotAsked, store.stored.value)
        assertNull(store.pendingAnswer)
        assertFalse(analytics.enabled)
        assertEquals(listOf(AnalyticsCall.SetEnabled(false), AnalyticsCall.Reset), analytics.calls.takeLast(2))
        assertEquals(ConsentGateState.Ask, controller.gate.value)
    }

    @Test
    fun aSessionThatEndsAfterADeviceWipeLeavesTheAnalyticsDisabled() = runTest {
        store.stored.value = Consent.Accepted
        repository.account = AccountConsent.Accepted
        signedIn()

        // The account deletion empties the preferences before the session shows as ended.
        store.stored.value = Consent.NotAsked
        session.value = SessionState.Unauthenticated
        runCurrent()

        assertFalse(analytics.enabled)
        assertEquals(AnalyticsCall.Reset, analytics.calls.last())
    }

    @Test
    fun aSessionRefusedAtLaunchForgetsTheAnswerOfItsAccount() = runTest {
        store.stored.value = Consent.Accepted
        store.pendingAnswer = "user-a" to true
        // A sign-in forgets the guest choice, so a refused session leaves none.
        guestRemembered.value = false
        val controller = launch()

        session.value = SessionState.Unauthenticated
        runCurrent()

        assertEquals(Consent.NotAsked, store.stored.value)
        assertNull(store.pendingAnswer)
        assertFalse(analytics.enabled)
        assertEquals(ConsentGateState.Ask, controller.gate.value)
    }

    @Test
    fun aSignInMadeWhileTheLaunchForgetsTheAnswerKeepsItsEntry() = runTest {
        // The guest choice is read from the storage, which is slow here.
        val read = CompletableDeferred<Unit>()
        val slowGuestChoice = flow {
            read.await()
            emit(false)
        }
        ConsentController(store, analytics, ConsentSync(store, repository), sessionEvents, session, slowGuestChoice, backgroundScope)
        session.value = SessionState.Unauthenticated
        runCurrent()

        sessionEvents.entered(AnalyticsEvent.LoggedIn(AuthOrigin.Welcome), "user-a")
        session.value = account("user-a")
        read.complete(Unit)
        runCurrent()

        assertEquals(AnalyticsEvent.LoggedIn(AuthOrigin.Welcome), sessionEvents.entry.value?.event)
    }

    @Test
    fun aGuestWhoNeverSignedInKeepsTheirAnswerAcrossLaunches() = runTest {
        store.stored.value = Consent.Refused
        guestRemembered.value = true
        val controller = launch()

        session.value = SessionState.Unauthenticated
        runCurrent()

        assertEquals(Consent.Refused, store.stored.value)
        assertEquals(ConsentGateState.Open, controller.gate.value)
    }

    @Test
    fun anAnswerThatCannotBeForgottenStillAsksTheNextPerson() = runTest {
        store.stored.value = Consent.Accepted
        repository.account = AccountConsent.Accepted
        val controller = signedIn()
        store.failing = true

        session.value = SessionState.Unauthenticated
        runCurrent()

        assertFalse(analytics.enabled)
        assertEquals(ConsentGateState.Ask, controller.gate.value)
    }

    // Answer of the account

    @Test
    fun anAnswerOfASignedInUserIsAppliedThenSentToTheApi() = runTest {
        val controller = signedIn()

        controller.refuse()
        assertEquals(Consent.Refused, store.stored.value)
        runCurrent()

        assertEquals(listOf(false), repository.recorded)
        assertNull(store.pendingAnswer)
    }

    @Test
    fun anAnswerThatDoesNotReachTheApiAppliesAndIsKeptForLater() = runTest {
        repository.account = AccountConsent.Refused
        val controller = signedIn()
        repository.failing = true

        controller.accept()
        runCurrent()

        assertTrue(analytics.enabled)
        assertEquals("user-a" to true, store.pendingAnswer)
    }

    @Test
    fun anAnswerOfAGuestIsNeverSentToTheApi() = runTest {
        val controller = guest()

        controller.accept()
        controller.refuse()
        runCurrent()

        assertEquals(0, repository.reads)
        assertEquals(0, repository.recordAttempts)
        assertNull(store.pendingAnswer)
    }

    @Test
    fun aSignOutTriesOnceMoreToSendAnAnswerThatWaits() = runTest {
        repository.account = AccountConsent.Accepted
        val controller = signedIn()
        store.pendingAnswer = "user-a" to false

        controller.beforeSignOut()

        assertEquals(listOf(false), repository.recorded)
        assertNull(store.pendingAnswer)
    }

    @Test
    fun aSignOutIsNotHeldBackByAnAnswerThatStillCannotBeSent() = runTest {
        repository.account = AccountConsent.Accepted
        val controller = signedIn()
        store.pendingAnswer = "user-a" to false
        repository.failing = true

        controller.beforeSignOut()

        assertEquals("user-a" to false, store.pendingAnswer)
    }

    @Test
    fun anAnswerGivenWhileTheAccountIsReadWinsOverTheAnswerOfTheAccount() = runTest {
        repository.account = AccountConsent.Refused
        repository.readGate = CompletableDeferred()
        val controller = signedIn()

        controller.accept()
        repository.readGate?.complete(Unit)
        runCurrent()

        assertEquals(Consent.Accepted, store.stored.value)
        assertEquals(listOf(true), repository.recorded)
        assertEquals(AnalyticsCall.Identify("user-a"), analytics.calls.last())
    }

    // The gate of a session

    @Test
    fun aSessionOnADeviceWithoutAnswerWaitsForTheAccountThenOpens() = runTest {
        repository.account = AccountConsent.Refused
        repository.readGate = CompletableDeferred()
        val controller = signedIn()
        assertEquals(ConsentGateState.Waiting, controller.gate.value)

        repository.readGate?.complete(Unit)
        runCurrent()

        assertEquals(ConsentGateState.Open, controller.gate.value)
        assertEquals(Consent.Refused, store.stored.value)
        assertTrue(analytics.calls.isEmpty())
    }

    @Test
    fun theWaitForTheAccountIsBoundedAndThePageIsThenShown() = runTest {
        repository.readGate = CompletableDeferred()
        val controller = signedIn()

        advanceTimeBy(2.9.seconds)
        assertEquals(ConsentGateState.Waiting, controller.gate.value)
        advanceTimeBy(0.2.seconds)

        assertEquals(ConsentGateState.Ask, controller.gate.value)
    }

    @Test
    fun anAccountWithoutAnswerOnADeviceWithoutAnswerShowsThePage() = runTest {
        val controller = signedIn()

        assertEquals(ConsentGateState.Ask, controller.gate.value)
        assertEquals(1, repository.reads)
    }

    @Test
    fun aFailedReadShowsThePageOnADeviceWithoutAnswer() = runTest {
        repository.failing = true

        val controller = signedIn()

        assertEquals(ConsentGateState.Ask, controller.gate.value)
    }

    @Test
    fun aSessionOnADeviceWithAnAnswerOpensAtOnce() = runTest {
        store.stored.value = Consent.Accepted
        repository.readGate = CompletableDeferred()

        val controller = signedIn()

        assertEquals(ConsentGateState.Open, controller.gate.value)
        // The account is not known yet: its refusal on another device must come first.
        assertTrue(analytics.calls.isEmpty())
    }

    @Test
    fun nothingIsShownWhileTheSessionIsRestored() = runTest {
        store.stored.value = Consent.Accepted

        val controller = launch()

        assertEquals(ConsentGateState.Waiting, controller.gate.value)
        assertTrue(analytics.calls.isEmpty())
    }

    // Identity

    @Test
    fun aLaunchWithASessionIdentifiesTheAccountOnceItsAnswerIsKnown() = runTest {
        store.stored.value = Consent.Accepted
        repository.account = AccountConsent.Accepted

        signedIn()

        assertEquals(listOf(AnalyticsCall.SetEnabled(true), AnalyticsCall.Identify("user-a")), analytics.calls)
    }

    @Test
    fun aFailedReadAppliesTheAnswerOfTheDeviceAndIdentifiesTheAccount() = runTest {
        store.stored.value = Consent.Accepted
        repository.failing = true

        signedIn()

        assertEquals(listOf(AnalyticsCall.SetEnabled(true), AnalyticsCall.Identify("user-a")), analytics.calls)
    }

    @Test
    fun anAccountThatRefusedElsewhereIsNeverIdentified() = runTest {
        store.stored.value = Consent.Accepted
        repository.account = AccountConsent.Refused

        signedIn()

        assertEquals(Consent.Refused, store.stored.value)
        assertTrue(analytics.calls.isEmpty())
    }

    @Test
    fun aGuestWhoSignsInKeepsTheirEventsAndIsIdentified() = runTest {
        store.stored.value = Consent.Accepted
        guest()

        session.value = account("user-a")
        runCurrent()

        // No reset and no disabling in between: the events sent as a guest follow the account.
        assertEquals(listOf(AnalyticsCall.SetEnabled(true), AnalyticsCall.Identify("user-a")), analytics.calls)
        assertEquals(listOf(true), repository.recorded)
    }

    @Test
    fun aGuestWhoSignsInToAnAccountThatRefusedIsDisabled() = runTest {
        store.stored.value = Consent.Accepted
        repository.account = AccountConsent.Refused
        guest()

        session.value = account("user-a")
        runCurrent()

        assertEquals(Consent.Refused, store.stored.value)
        assertEquals(
            listOf(AnalyticsCall.SetEnabled(true), AnalyticsCall.SetEnabled(false), AnalyticsCall.Reset),
            analytics.calls,
        )
    }

    @Test
    fun aRenewedTokenOfTheSameAccountChangesNothing() = runTest {
        store.stored.value = Consent.Accepted
        repository.account = AccountConsent.Accepted
        signedIn()
        val before = analytics.calls

        session.value = account("user-a").let { it.copy(tokens = it.tokens.copy(accessToken = "renewed")) }
        runCurrent()

        assertEquals(before, analytics.calls)
        assertEquals(1, repository.reads)
    }

    @Test
    fun aSessionWithoutASubjectStaysAnonymous() = runTest {
        store.stored.value = Consent.Accepted
        session.value = SessionState.Authenticated(TokenSet("access", "refresh", "not-a-token", Instant.DISTANT_FUTURE))

        launch()

        assertEquals(listOf<AnalyticsCall>(AnalyticsCall.SetEnabled(true)), analytics.calls)
        assertEquals(0, repository.reads)
    }

    // Entry event

    @Test
    fun theEntryOfAnAccountIsSentAfterItsIdentificationOnAccept() = runTest {
        session.value = SessionState.Unauthenticated
        val controller = launch()
        session.value = account("user-a")
        sessionEvents.entered(AnalyticsEvent.LoggedIn(AuthOrigin.Welcome), "user-a")
        runCurrent()
        assertEquals(ConsentGateState.Ask, controller.gate.value)
        assertTrue(analytics.calls.isEmpty())

        controller.accept()
        runCurrent()

        assertEquals(
            listOf(
                AnalyticsCall.SetEnabled(true),
                AnalyticsCall.Identify("user-a"),
                AnalyticsCall.Capture(AnalyticsEvent.LoggedIn(AuthOrigin.Welcome)),
            ),
            analytics.calls,
        )
        assertNull(sessionEvents.entry.value)
    }

    @Test
    fun theEntryOfAGuestIsSentOnAccept() = runTest {
        val controller = guest()
        sessionEvents.entered(AnalyticsEvent.GuestEntered, subject = null)
        runCurrent()

        controller.accept()
        runCurrent()

        assertEquals(listOf<AnalyticsEvent>(AnalyticsEvent.GuestEntered), analytics.events)
    }

    @Test
    fun theEntryIsDroppedOnRefuseAndNotSentByALaterAgreement() = runTest {
        val controller = guest()
        sessionEvents.entered(AnalyticsEvent.GuestEntered, subject = null)

        controller.refuse()
        runCurrent()
        assertNull(sessionEvents.entry.value)
        controller.accept()
        runCurrent()

        assertTrue(analytics.calls.none { it is AnalyticsCall.Capture })
    }

    @Test
    fun theEntryOfAnAccountWhoseAnswerIsAcceptedIsSentWithoutThePage() = runTest {
        repository.account = AccountConsent.Accepted
        session.value = SessionState.Unauthenticated
        launch()

        session.value = account("user-a")
        sessionEvents.entered(AnalyticsEvent.SignedUp(AuthOrigin.Profile), "user-a")
        runCurrent()

        assertEquals(
            listOf(AnalyticsCall.Identify("user-a"), AnalyticsCall.Capture(AnalyticsEvent.SignedUp(AuthOrigin.Profile))),
            analytics.sent,
        )
    }

    @Test
    fun theEntryOfAnAccountThatRefusedIsDropped() = runTest {
        repository.account = AccountConsent.Refused
        session.value = SessionState.Unauthenticated
        launch()

        session.value = account("user-a")
        sessionEvents.entered(AnalyticsEvent.LoggedIn(AuthOrigin.Welcome), "user-a")
        runCurrent()

        assertNull(sessionEvents.entry.value)
        assertTrue(analytics.calls.isEmpty())
    }

    @Test
    fun theEntryOfAGuestWhoSignsInWaitsForTheIdentification() = runTest {
        store.stored.value = Consent.Accepted
        repository.readGate = CompletableDeferred()
        guest()

        // The session reports the entry at the very moment it opens.
        sessionEvents.entered(AnalyticsEvent.LoggedIn(AuthOrigin.Profile), "user-a")
        runCurrent()
        session.value = account("user-a")
        runCurrent()
        assertTrue(analytics.events.isEmpty())

        repository.readGate?.complete(Unit)
        runCurrent()

        assertEquals(
            listOf(AnalyticsCall.Identify("user-a"), AnalyticsCall.Capture(AnalyticsEvent.LoggedIn(AuthOrigin.Profile))),
            analytics.sent,
        )
    }

    @Test
    fun aRelaunchHoldsNoEntry() = runTest {
        guestRemembered.value = true
        session.value = SessionState.Unauthenticated
        // The process ended on the consent page: the entry it held in memory is gone with it.
        sessionEvents.entered(AnalyticsEvent.GuestEntered, subject = null)

        val relaunched = launch(events = SessionEvents(analytics))
        relaunched.accept()
        runCurrent()

        assertTrue(analytics.enabled)
        assertTrue(analytics.calls.none { it is AnalyticsCall.Capture })
    }

    @Test
    fun aSessionThatEndsDropsTheEntryThatWaited() = runTest {
        session.value = SessionState.Unauthenticated
        launch()
        session.value = account("user-a")
        sessionEvents.entered(AnalyticsEvent.LoggedIn(AuthOrigin.Welcome), "user-a")
        runCurrent()

        session.value = SessionState.Unauthenticated
        runCurrent()

        assertNull(sessionEvents.entry.value)
    }
}
