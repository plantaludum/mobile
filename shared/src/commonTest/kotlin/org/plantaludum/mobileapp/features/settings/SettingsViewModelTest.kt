package org.plantaludum.mobileapp.features.settings

import kotlinx.coroutines.flow.MutableStateFlow
import org.plantaludum.mobileapp.core.analytics.Consent
import org.plantaludum.mobileapp.core.analytics.ConsentController
import org.plantaludum.mobileapp.core.analytics.ConsentSync
import org.plantaludum.mobileapp.core.analytics.FakeConsentRepository
import org.plantaludum.mobileapp.core.analytics.FakeConsentStore
import org.plantaludum.mobileapp.core.analytics.RecordingAnalytics
import org.plantaludum.mobileapp.core.analytics.SessionEvents
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.plantaludum.mobileapp.core.auth.model.AuthException
import org.plantaludum.mobileapp.core.auth.model.SessionState
import org.plantaludum.mobileapp.core.auth.model.TokenSet
import org.plantaludum.mobileapp.core.auth.service.SessionRepository
import org.plantaludum.mobileapp.core.auth.service.TestAuthenticator
import org.plantaludum.mobileapp.core.auth.service.testIdToken
import org.plantaludum.mobileapp.core.auth.service.testSessionRepository
import org.plantaludum.mobileapp.core.data.FakeAccountAvatarSource
import org.plantaludum.mobileapp.core.domain.AppVersion
import org.plantaludum.mobileapp.core.preferences.AppAppearance
import org.plantaludum.mobileapp.core.preferences.Appearance
import org.plantaludum.mobileapp.core.preferences.FakeAppearancePreferences
import org.plantaludum.mobileapp.core.preferences.PlantNameDisplay
import org.plantaludum.mobileapp.features.settings.presentation.settings.SettingsAccount
import org.plantaludum.mobileapp.features.settings.presentation.settings.SettingsAction
import org.plantaludum.mobileapp.features.settings.presentation.settings.SettingsEvent
import org.plantaludum.mobileapp.features.settings.presentation.settings.SettingsState
import org.plantaludum.mobileapp.features.settings.presentation.settings.SettingsViewModel
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Duration.Companion.minutes
import kotlin.time.ExperimentalTime

@OptIn(ExperimentalCoroutinesApi::class, ExperimentalTime::class)
class SettingsViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    @BeforeTest
    fun setUp() = Dispatchers.setMain(dispatcher)

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private val tokens = TokenSet("access", "refresh", testIdToken("user-a", "alex"), Clock.System.now() + 5.minutes)
    private val auth = TestAuthenticator()
    private val events = mutableListOf<SettingsEvent>()
    private lateinit var session: SessionRepository
    private val consentStore = FakeConsentStore()
    private val avatars = FakeAccountAvatarSource()
    private val analytics = RecordingAnalytics()
    private val preferences = FakeAppearancePreferences()

    // The collector of the events is background work, which advanceUntilIdle alone leaves waiting.
    private fun TestScope.settle() {
        advanceUntilIdle()
        runCurrent()
    }

    private fun TestScope.viewModel(signedIn: Boolean = false): SettingsViewModel {
        if (signedIn) auth.stored = tokens
        session = testSessionRepository(auth, backgroundScope)
        settle()
        val consent = ConsentController(
            store = consentStore,
            analytics = analytics,
            sync = ConsentSync(consentStore, FakeConsentRepository()),
            sessionEvents = SessionEvents(analytics),
            session = session.state,
            guestRemembered = MutableStateFlow(true),
            scope = backgroundScope,
        )
        settle()
        val appearance = AppAppearance(preferences, preferences.stored.value, backgroundScope)
        val viewModel = SettingsViewModel(session, session, AppVersion { "1.2.0" }, consent, avatars, appearance, preferences)
        backgroundScope.launch { viewModel.state.collect {} }
        backgroundScope.launch { viewModel.events.collect { events += it } }
        settle()
        return viewModel
    }

    @Test
    fun aGuestSeesNoAccountAndTheInstalledVersion() = runTest(dispatcher) {
        assertEquals(SettingsState(account = null, version = "1.2.0"), viewModel().state.value)
    }

    @Test
    fun aSignedInUserSeesTheirAccountAndTheInstalledVersion() = runTest(dispatcher) {
        assertEquals(
            SettingsState(account = SettingsAccount(username = "alex", initials = "A"), version = "1.2.0"),
            viewModel(signedIn = true).state.value,
        )
    }

    @Test
    fun theFeedbackEntryChangesNothing() = runTest(dispatcher) {
        val viewModel = viewModel()

        viewModel.onAction(SettingsAction.OnFeedbackClick)
        settle()

        assertEquals(SettingsState(version = "1.2.0"), viewModel.state.value)
        assertEquals(emptyList(), events)
    }

    @Test
    fun theCreditsEntryChangesNothingForAGuest() = runTest(dispatcher) {
        val viewModel = viewModel()

        viewModel.onAction(SettingsAction.OnCreditsClick)
        settle()

        assertEquals(SettingsState(version = "1.2.0"), viewModel.state.value)
        assertEquals(emptyList(), events)
    }

    @Test
    fun theCreditsEntryChangesNothingForAnAccount() = runTest(dispatcher) {
        val viewModel = viewModel(signedIn = true)
        val account = viewModel.state.value

        viewModel.onAction(SettingsAction.OnCreditsClick)
        settle()

        assertEquals(SettingsAccount(username = "alex", initials = "A"), account.account)
        assertEquals(account, viewModel.state.value)
        assertEquals(emptyList(), events)
    }

    @Test
    fun theCardOfAGuestOpensTheChoiceWhichCanBeClosedWithoutOpeningAPage() = runTest(dispatcher) {
        val viewModel = viewModel()

        viewModel.onAction(SettingsAction.OnGuestCardClick)
        settle()
        assertTrue(viewModel.state.value.isGuestChoiceOpen)

        viewModel.onAction(SettingsAction.OnGuestChoiceDismiss)
        settle()

        assertEquals(SettingsState(version = "1.2.0"), viewModel.state.value)
        assertEquals(0, auth.loginCalls)
        assertEquals(emptyList(), events)
    }

    @Test
    fun aSuccessfulSignInAndSignUpCloseTheChoiceAndAreReported() = runTest(dispatcher) {
        listOf(SettingsAction.OnLogInClick, SettingsAction.OnCreateAccountClick).forEach { choice ->
            events.clear()
            auth.stored = null
            auth.login = { tokens }
            auth.register = { tokens }
            val viewModel = viewModel()
            viewModel.onAction(SettingsAction.OnGuestCardClick)

            viewModel.onAction(choice)
            settle()

            assertEquals(listOf<SettingsEvent>(SettingsEvent.SignedIn), events, "$choice")
            assertFalse(viewModel.state.value.isGuestChoiceOpen)
            assertIs<SessionState.Authenticated>(session.state.value)
        }
    }

    @Test
    fun aCancelledOrFailedAttemptShowsNothingAndAllowsANewOne() = runTest(dispatcher) {
        val viewModel = viewModel()
        val before = viewModel.state.value

        listOf(AuthException.Cancelled(), AuthException.Failed("server error")).forEach { failure ->
            auth.login = { throw failure }
            viewModel.onAction(SettingsAction.OnGuestCardClick)
            viewModel.onAction(SettingsAction.OnLogInClick)
            settle()

            assertEquals(before, viewModel.state.value)
        }
        assertEquals(2, auth.loginCalls)
        assertEquals(emptyList(), events)
        assertEquals(SessionState.Unauthenticated, session.state.value)
    }

    @Test
    fun aSecondChoiceIsIgnoredWhileTheFirstPageIsOpen() = runTest(dispatcher) {
        val browser = CompletableDeferred<TokenSet>()
        auth.register = { browser.await() }
        val viewModel = viewModel()

        viewModel.onAction(SettingsAction.OnCreateAccountClick)
        viewModel.onAction(SettingsAction.OnLogInClick)
        // The card opens no second choice either.
        viewModel.onAction(SettingsAction.OnGuestCardClick)
        settle()

        assertEquals(0, auth.loginCalls)
        assertEquals(SettingsState(version = "1.2.0", isAuthenticating = true), viewModel.state.value)
        browser.completeExceptionally(AuthException.Cancelled())
    }

    @Test
    fun theAccountCardFollowsTheAddressKeptForTheAccount() = runTest(dispatcher) {
        val viewModel = viewModel(signedIn = true)
        assertNull(viewModel.state.value.account?.avatarUrl)

        avatars.url.value = "https://api.example.org/api/v1/user-profiles/user-a/avatar?v=1"
        settle()

        assertEquals(SettingsAccount("alex", "A", avatarUrl = "https://api.example.org/api/v1/user-profiles/user-a/avatar?v=1"), viewModel.state.value.account)
    }

    @Test
    fun aGuestHasNoAccountWhateverTheAddressGiven() = runTest(dispatcher) {
        avatars.url.value = "https://api.example.org/api/v1/user-profiles/user-a/avatar?v=1"

        assertNull(viewModel().state.value.account)
    }

    @Test
    fun theAccountThatSignsOutKeepsItsAvatarOnScreen() = runTest(dispatcher) {
        avatars.url.value = "https://api.example.org/api/v1/user-profiles/user-a/avatar?v=1"
        val viewModel = viewModel(signedIn = true)
        viewModel.onAction(SettingsAction.OnSignOutClick)

        viewModel.onAction(SettingsAction.OnSignOutConfirm)
        // The address leaves with the session.
        avatars.url.value = null
        settle()

        assertEquals(SettingsAccount("alex", "A", avatarUrl = "https://api.example.org/api/v1/user-profiles/user-a/avatar?v=1"), viewModel.state.value.account)
    }

    @Test
    fun signOutAsksFirstAndCancelOrDismissChangesNothing() = runTest(dispatcher) {
        val viewModel = viewModel(signedIn = true)
        val before = viewModel.state.value

        viewModel.onAction(SettingsAction.OnSignOutClick)
        settle()
        assertEquals(before.copy(isSignOutDialogOpen = true), viewModel.state.value)

        // "Cancel", going back and a tap outside the dialog all send the same action.
        viewModel.onAction(SettingsAction.OnSignOutDismiss)
        settle()

        assertEquals(before, viewModel.state.value)
        assertEquals(0, auth.logoutCalls)
        assertIs<SessionState.Authenticated>(session.state.value)
    }

    @Test
    fun aConfirmedSignOutRunsOnceAndKeepsTheAccountOnScreen() = runTest(dispatcher) {
        val viewModel = viewModel(signedIn = true)
        viewModel.onAction(SettingsAction.OnSignOutClick)

        viewModel.onAction(SettingsAction.OnSignOutConfirm)
        viewModel.onAction(SettingsAction.OnSignOutConfirm)
        settle()

        assertEquals(1, auth.logoutCalls)
        assertEquals(SessionState.Unauthenticated, session.state.value)
        assertEquals(
            SettingsState(account = SettingsAccount("alex", "A"), version = "1.2.0", isSigningOut = true),
            viewModel.state.value,
        )
    }

    @Test
    fun aConfirmationWithoutDialogSignsNobodyOut() = runTest(dispatcher) {
        val viewModel = viewModel(signedIn = true)

        viewModel.onAction(SettingsAction.OnSignOutConfirm)
        settle()

        assertEquals(0, auth.logoutCalls)
    }

    @Test
    fun aGuestHasNoSignOutToConfirm() = runTest(dispatcher) {
        val viewModel = viewModel()

        viewModel.onAction(SettingsAction.OnSignOutClick)
        settle()

        assertFalse(viewModel.state.value.isSignOutDialogOpen)
        assertNull(viewModel.state.value.account)
    }

    @Test
    fun theSwitchShowsTheStoredAnswer() = runTest(dispatcher) {
        assertFalse(viewModel().state.value.usageStatistics)

        consentStore.stored.value = Consent.Refused
        assertFalse(viewModel().state.value.usageStatistics)

        consentStore.stored.value = Consent.Accepted
        assertTrue(viewModel().state.value.usageStatistics)
    }

    @Test
    fun turningTheSwitchOnThenOffStoresEachAnswerAndAppliesIt() = runTest(dispatcher) {
        consentStore.stored.value = Consent.Refused
        val viewModel = viewModel()

        viewModel.onAction(SettingsAction.OnUsageStatisticsChange(true))
        settle()
        assertTrue(viewModel.state.value.usageStatistics)
        assertEquals(Consent.Accepted, consentStore.stored.value)
        assertTrue(analytics.enabled)

        viewModel.onAction(SettingsAction.OnUsageStatisticsChange(false))
        settle()
        assertFalse(viewModel.state.value.usageStatistics)
        assertEquals(Consent.Refused, consentStore.stored.value)
        assertFalse(analytics.enabled)
    }

    @Test
    fun aChangeThatCannotBeStoredShowsTheStoredValue() = runTest(dispatcher) {
        consentStore.stored.value = Consent.Refused
        val viewModel = viewModel()
        consentStore.failing = true

        viewModel.onAction(SettingsAction.OnUsageStatisticsChange(true))
        settle()

        assertFalse(viewModel.state.value.usageStatistics)
        assertFalse(analytics.enabled)
    }

    @Test
    fun theStoredChoiceOfTheSpeciesNamesIsShownToAGuestAndToAnAccount() = runTest(dispatcher) {
        assertEquals(PlantNameDisplay.BOTH, viewModel().state.value.plantNameDisplay)
        preferences.storedPlantNameDisplay.value = PlantNameDisplay.SCIENTIFIC

        assertEquals(PlantNameDisplay.SCIENTIFIC, viewModel().state.value.plantNameDisplay)
        assertEquals(PlantNameDisplay.SCIENTIFIC, viewModel(signedIn = true).state.value.plantNameDisplay)
    }

    @Test
    fun aChangeOfTheSpeciesNamesIsStoredAndClosesTheChoice() = runTest(dispatcher) {
        val viewModel = viewModel()
        viewModel.onAction(SettingsAction.OnPlantNamesClick)
        settle()
        assertEquals(SettingsState(version = "1.2.0", isPlantNamesChoiceOpen = true), viewModel.state.value)

        viewModel.onAction(SettingsAction.OnPlantNamesChange(PlantNameDisplay.COMMON))
        settle()

        assertEquals(PlantNameDisplay.COMMON, preferences.storedPlantNameDisplay.value)
        assertEquals(SettingsState(version = "1.2.0", plantNameDisplay = PlantNameDisplay.COMMON), viewModel.state.value)
    }

    @Test
    fun aDismissedChoiceOfTheSpeciesNamesStoresNothing() = runTest(dispatcher) {
        preferences.storedPlantNameDisplay.value = PlantNameDisplay.SCIENTIFIC
        val viewModel = viewModel()

        viewModel.onAction(SettingsAction.OnPlantNamesClick)
        settle()
        viewModel.onAction(SettingsAction.OnPlantNamesDismiss)
        settle()

        assertEquals(SettingsState(version = "1.2.0", plantNameDisplay = PlantNameDisplay.SCIENTIFIC), viewModel.state.value)
        assertEquals(PlantNameDisplay.SCIENTIFIC, preferences.storedPlantNameDisplay.value)
    }

    @Test
    fun aChangeOfTheSpeciesNamesThatCannotBeStoredShowsTheStoredChoice() = runTest(dispatcher) {
        preferences.storedPlantNameDisplay.value = PlantNameDisplay.COMMON
        preferences.failing = true
        val viewModel = viewModel()

        viewModel.onAction(SettingsAction.OnPlantNamesClick)
        viewModel.onAction(SettingsAction.OnPlantNamesChange(PlantNameDisplay.SCIENTIFIC))
        settle()

        assertEquals(SettingsState(version = "1.2.0", plantNameDisplay = PlantNameDisplay.COMMON), viewModel.state.value)
    }

    @Test
    fun theStoredAppearanceIsShownToAGuestAndToAnAccount() = runTest(dispatcher) {
        preferences.stored.value = Appearance.Dark

        assertEquals(Appearance.Dark, viewModel().state.value.appearance)
        assertEquals(Appearance.Dark, viewModel(signedIn = true).state.value.appearance)
    }

    @Test
    fun aSelectedAppearanceIsStoredAndClosesTheChoice() = runTest(dispatcher) {
        val viewModel = viewModel()
        viewModel.onAction(SettingsAction.OnAppearanceClick)
        settle()
        assertEquals(SettingsState(version = "1.2.0", isAppearanceChoiceOpen = true), viewModel.state.value)

        viewModel.onAction(SettingsAction.OnAppearanceSelect(Appearance.Dark))
        settle()

        assertEquals(Appearance.Dark, preferences.stored.value)
        assertEquals(SettingsState(version = "1.2.0", appearance = Appearance.Dark), viewModel.state.value)
    }

    @Test
    fun aDismissedChoiceOfTheAppearanceChangesNothing() = runTest(dispatcher) {
        preferences.stored.value = Appearance.Light
        val viewModel = viewModel()
        val before = viewModel.state.value

        viewModel.onAction(SettingsAction.OnAppearanceClick)
        settle()
        viewModel.onAction(SettingsAction.OnAppearanceDismiss)
        settle()

        assertEquals(before, viewModel.state.value)
        assertEquals(Appearance.Light, preferences.stored.value)
    }

    @Test
    fun anAppearanceThatCannotBeStoredShowsTheStoredOne() = runTest(dispatcher) {
        preferences.stored.value = Appearance.Light
        val viewModel = viewModel()
        preferences.failing = true

        viewModel.onAction(SettingsAction.OnAppearanceClick)
        viewModel.onAction(SettingsAction.OnAppearanceSelect(Appearance.Dark))
        settle()

        assertEquals(SettingsState(version = "1.2.0", appearance = Appearance.Light), viewModel.state.value)
    }
}
