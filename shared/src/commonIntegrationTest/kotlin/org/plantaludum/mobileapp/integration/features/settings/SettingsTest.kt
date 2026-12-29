package org.plantaludum.mobileapp.integration.features.settings

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.plantaludum.mobileapp.core.analytics.AnalyticsCall
import org.plantaludum.mobileapp.core.auth.model.AccountAction
import org.plantaludum.mobileapp.core.auth.model.SessionState
import org.plantaludum.mobileapp.core.auth.service.SessionRepository
import org.plantaludum.mobileapp.core.database.PlantaludumDatabase
import org.plantaludum.mobileapp.core.database.fillEveryTable
import org.plantaludum.mobileapp.core.database.tablesWithRows
import org.plantaludum.mobileapp.core.preferences.Appearance
import org.plantaludum.mobileapp.core.ui.components.SIGN_OUT_CANCEL_TAG
import org.plantaludum.mobileapp.core.ui.components.SIGN_OUT_CONFIRM_TAG
import org.plantaludum.mobileapp.features.settings.presentation.account.ACCOUNT_DELETE_TAG
import org.plantaludum.mobileapp.features.settings.presentation.account.AccountScreenRoot
import org.plantaludum.mobileapp.features.settings.presentation.settings.SETTINGS_ACCOUNT_CARD_TAG
import org.plantaludum.mobileapp.features.settings.presentation.settings.SETTINGS_APPEARANCE_TAG
import org.plantaludum.mobileapp.features.settings.presentation.settings.SETTINGS_SIGN_OUT_TAG
import org.plantaludum.mobileapp.features.settings.presentation.settings.SETTINGS_USAGE_STATISTICS_TAG
import org.plantaludum.mobileapp.features.settings.presentation.settings.SettingsScreenRoot
import org.plantaludum.mobileapp.features.settings.presentation.settings.settingsAppearanceTag
import org.plantaludum.mobileapp.integration.harness.IntegrationTestScope
import org.plantaludum.mobileapp.integration.harness.TestApp
import org.plantaludum.mobileapp.integration.harness.accountProfileReplies
import org.plantaludum.mobileapp.integration.harness.integrationTest
import plantaludum.shared.generated.resources.Res
import plantaludum.shared.generated.resources.account_member_since
import plantaludum.shared.generated.resources.settings_about_title
import plantaludum.shared.generated.resources.settings_account_line
import plantaludum.shared.generated.resources.settings_appearance_dark
import plantaludum.shared.generated.resources.settings_appearance_system
import plantaludum.shared.generated.resources.settings_guest_line
import plantaludum.shared.generated.resources.settings_guest_name
import plantaludum.shared.generated.resources.settings_usage_statistics
import plantaludum.shared.generated.resources.settings_version
import plantaludum.shared.generated.resources.sign_out_dialog_title
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** The tables that a sign-out keeps: what belongs to the user and not to the cache. */
private val DURABLE_TABLES = setOf("favorite_quiz", "favorite_pending_op", "quiz_game", "seen_photo")

@OptIn(ExperimentalTestApi::class)
class SettingsTest {

    @Test
    fun aGuestOpensTheSettingsAndSeesTheGuestCardWithoutSignOut() = integrationTest {
        setScreen { SettingsScreenRoot() }

        awaitText(Res.string.settings_guest_name)
        awaitText(Res.string.settings_guest_line)
        onNodeWithTag(SETTINGS_ACCOUNT_CARD_TAG).assertIsDisplayed()
        awaitText(label(Res.string.settings_version).replace("%1\$s", TestApp.VERSION))
        assertTrue(onAllNodesWithTag(SETTINGS_SIGN_OUT_TAG).fetchSemanticsNodes().isEmpty())
        // The screen is built from the device only.
        awaitCalls(0)
    }

    @Test
    fun theUsageStatisticsSwitchEnablesTheAnalyticsThenDisablesThemAndResetsTheIdentity() = integrationTest {
        app.awaitConsentDecided()
        setScreen { SettingsScreenRoot() }
        awaitText(Res.string.settings_usage_statistics)
        assertFalse(app.analytics.enabled)

        onNodeWithTag(SETTINGS_USAGE_STATISTICS_TAG).performScrollTo().performClick()
        waitUntil { app.analytics.enabled }

        onNodeWithTag(SETTINGS_USAGE_STATISTICS_TAG).performScrollTo().performClick()
        waitUntil { !app.analytics.enabled }
        waitUntil { app.analytics.calls.lastOrNull() == AnalyticsCall.Reset }
        assertEquals(
            listOf(AnalyticsCall.SetEnabled(true), AnalyticsCall.SetEnabled(false), AnalyticsCall.Reset),
            app.analytics.calls,
        )

        onNodeWithTag(SETTINGS_USAGE_STATISTICS_TAG).performScrollTo().performClick()
        waitUntil { app.analytics.enabled }
        // A guest: the answer stays on the device.
        awaitCalls(0)
    }

    @Test
    fun aGuestSelectsTheDarkThemeWhichIsShownOnTheEntryAndKeptInThePreferences() = integrationTest {
        setScreen { SettingsScreenRoot() }
        awaitText(Res.string.settings_appearance_system)

        onNodeWithTag(SETTINGS_APPEARANCE_TAG).performScrollTo().performClick()
        waitUntil { onAllNodesWithTag(settingsAppearanceTag(Appearance.Dark)).fetchSemanticsNodes().isNotEmpty() }
        onNodeWithTag(settingsAppearanceTag(Appearance.System)).assertIsSelected()
        onNodeWithTag(settingsAppearanceTag(Appearance.Dark)).assertIsNotSelected().performClick()

        waitUntil { onAllNodesWithTag(settingsAppearanceTag(Appearance.Dark)).fetchSemanticsNodes().isEmpty() }
        awaitText(Res.string.settings_appearance_dark)
        awaitNoText(label(Res.string.settings_appearance_system))
        assertEquals("dark", runBlocking { app.get<DataStore<Preferences>>().data.first() }[stringPreferencesKey("appearance")])
        // The choice stays on the device.
        awaitCalls(0)
    }

    @Test
    fun anAccountSignsOutFromTheSettingsAfterConfirmingAndKeepsItsGamesWithoutTheCache() = integrationTest {
        app.signIn("user-a", username = "alex")
        val database = app.get<PlantaludumDatabase>()
        val filled = runBlocking { database.fillEveryTable() }.toSet()
        assertTrue(filled.containsAll(DURABLE_TABLES + "quiz" + "taxon" + "account_profile"), "tables found: $filled")
        setScreen { SettingsScreenRoot() }
        awaitText("alex")
        awaitText(Res.string.settings_account_line)

        // Cancelling the confirmation leaves everything in place.
        onNodeWithTag(SETTINGS_SIGN_OUT_TAG).performScrollTo().performClick()
        awaitText(Res.string.sign_out_dialog_title)
        onNodeWithTag(SIGN_OUT_CANCEL_TAG).performClick()
        awaitNoText(label(Res.string.sign_out_dialog_title))
        assertIs<SessionState.Authenticated>(app.get<SessionRepository>().state.value)
        assertEquals(0, app.session.serverLogouts)
        assertEquals(filled, runBlocking { database.tablesWithRows() })

        onNodeWithTag(SETTINGS_SIGN_OUT_TAG).performScrollTo().performClick()
        awaitText(Res.string.sign_out_dialog_title)
        onNodeWithTag(SIGN_OUT_CONFIRM_TAG).performClick()

        awaitSignedOut()
        assertEquals(1, app.session.serverLogouts)
        assertNull(app.session.tokens)
        assertEquals(DURABLE_TABLES, runBlocking { database.tablesWithRows() })
        // The account stays on screen until the app leaves the main area. Its card is at the top,
        // which the scroll to "Sign out" can move out of view.
        onNodeWithTag(SETTINGS_ACCOUNT_CARD_TAG).performScrollTo()
        awaitText("alex")
        awaitCalls(0)
    }

    @Test
    fun anAccountWhoseDeletionIsConfirmedEndsWithEveryTableAndThePreferencesEmpty() = integrationTest(*accountProfileReplies("user-a", "alex").toTypedArray()) {
        app.signIn("user-a", username = "alex", email = "alex@example.org", emailVerified = true)
        val database = app.get<PlantaludumDatabase>()
        val preferences = app.get<DataStore<Preferences>>()
        runBlocking {
            database.fillEveryTable()
            preferences.edit { it[stringPreferencesKey("last_game_settings")] = "level=EASY" }
        }
        setScreen { AccountScreenRoot() }
        awaitText("alex")
        awaitText(Res.string.account_member_since)

        // The server shows its confirmation page and never returns: the user closes the browser,
        // which is what the harness answers by default, and the session is then refused.
        app.session.refusesRenewal = true
        onNodeWithTag(ACCOUNT_DELETE_TAG).performScrollTo().performClick()

        awaitSignedOut()
        assertEquals(listOf(AccountAction.DeleteAccount), app.session.openedActions)
        // The account no longer exists, so no logout is sent to the server.
        assertEquals(0, app.session.serverLogouts)
        assertNull(app.session.tokens)
        assertEquals(emptySet(), runBlocking { database.tablesWithRows() })
        assertTrue(runBlocking { preferences.data.first() }.asMap().isEmpty())
        // The Account screen asked for the member-since date when it opened, and nothing else.
        awaitCalls(2)
    }

    @Test
    fun aDeletionAbandonedByClosingTheBrowserKeepsTheSessionAndTheData() = integrationTest(*accountProfileReplies("user-a", "alex").toTypedArray()) {
        app.signIn("user-a", username = "alex")
        val database = app.get<PlantaludumDatabase>()
        val filled = runBlocking { database.fillEveryTable() }.toSet()
        setScreen { AccountScreenRoot() }
        awaitText("alex")
        awaitText(Res.string.account_member_since)

        onNodeWithTag(ACCOUNT_DELETE_TAG).performScrollTo().performClick()

        waitUntil { app.session.openedActions.isNotEmpty() && app.session.tokens?.accessToken == "renewed" }
        assertIs<SessionState.Authenticated>(app.get<SessionRepository>().state.value)
        assertNotNull(app.session.tokens)
        assertEquals(filled, runBlocking { database.tablesWithRows() })
        awaitText("alex")
        // The Account screen asked for the member-since date when it opened, and nothing else.
        awaitCalls(2)
    }
}

private fun IntegrationTestScope.awaitSignedOut() =
    waitUntil { app.get<SessionRepository>().state.value == SessionState.Unauthenticated }
