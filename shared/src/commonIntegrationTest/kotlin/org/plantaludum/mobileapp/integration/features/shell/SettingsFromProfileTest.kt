package org.plantaludum.mobileapp.integration.features.shell

import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import org.plantaludum.mobileapp.app.shell.AppShell
import org.plantaludum.mobileapp.app.shell.TopLevelDestination
import org.plantaludum.mobileapp.features.credits.presentation.components.CREDITS_BACK_TAG
import org.plantaludum.mobileapp.features.credits.presentation.credits.CREDITS_PHOTOS_TAG
import org.plantaludum.mobileapp.features.explore.presentation.feed.FEED_LIST_TAG
import org.plantaludum.mobileapp.features.profile.presentation.components.PROFILE_EDIT_TAG
import org.plantaludum.mobileapp.features.settings.presentation.account.ACCOUNT_USERNAME_TAG
import org.plantaludum.mobileapp.features.settings.presentation.settings.SETTINGS_ACCOUNT_CARD_TAG
import org.plantaludum.mobileapp.features.settings.presentation.settings.SETTINGS_CREDITS_TAG
import org.plantaludum.mobileapp.integration.harness.IntegrationTestScope
import org.plantaludum.mobileapp.integration.harness.awaitNoNavigationBar
import org.plantaludum.mobileapp.integration.harness.awaitSelectedTab
import org.plantaludum.mobileapp.integration.harness.integrationTest
import org.plantaludum.mobileapp.integration.harness.openSettings
import org.plantaludum.mobileapp.integration.harness.tapTab
import plantaludum.shared.generated.resources.Res
import plantaludum.shared.generated.resources.account_cd_back
import plantaludum.shared.generated.resources.settings_cd_close
import kotlin.test.Test

private const val USER = "u1"

class SettingsFromProfileTest {

    private fun IntegrationTestScope.awaitProfile() {
        awaitTag(PROFILE_EDIT_TAG)
        awaitNoTag(SETTINGS_ACCOUNT_CARD_TAG)
        awaitNoTag(ACCOUNT_USERNAME_TAG)
        awaitSelectedTab(TopLevelDestination.Profile)
    }

    private fun IntegrationTestScope.goBackFromAccount() =
        onNodeWithContentDescription(label(Res.string.account_cd_back)).performClick()

    @Test
    fun theAccountAndTheCreditsReturnToTheSettingsWhichCloseOnTheProfile() =
        integrationTest(longFeedReply(), ambient = signedInReplies(USER)) {
            app.signIn(USER, username = "alex")
            setScreen { AppShell() }
            awaitTag(FEED_LIST_TAG)
            openSettings()
            awaitNoNavigationBar()

            onNodeWithTag(SETTINGS_ACCOUNT_CARD_TAG).performClick()
            awaitTag(ACCOUNT_USERNAME_TAG)
            awaitNoTag(SETTINGS_ACCOUNT_CARD_TAG)
            awaitNoNavigationBar()
            goBackFromAccount()
            awaitTag(SETTINGS_ACCOUNT_CARD_TAG)
            awaitNoTag(ACCOUNT_USERNAME_TAG)

            onNodeWithTag(SETTINGS_CREDITS_TAG).performScrollTo().performClick()
            awaitTag(CREDITS_PHOTOS_TAG)
            awaitNoNavigationBar()
            onNodeWithTag(CREDITS_BACK_TAG).performClick()
            awaitTag(SETTINGS_CREDITS_TAG)
            awaitNoTag(CREDITS_PHOTOS_TAG)

            onNodeWithContentDescription(label(Res.string.settings_cd_close)).performClick()
            awaitProfile()
        }

    @Test
    fun theAccountOpenedFromTheProfileReturnsToTheProfile() =
        integrationTest(longFeedReply(), ambient = signedInReplies(USER)) {
            app.signIn(USER, username = "alex")
            setScreen { AppShell() }
            awaitTag(FEED_LIST_TAG)
            tapTab(TopLevelDestination.Profile)
            awaitTag(PROFILE_EDIT_TAG)

            onNodeWithTag(PROFILE_EDIT_TAG).performClick()
            awaitTag(ACCOUNT_USERNAME_TAG)
            awaitNoTag(PROFILE_EDIT_TAG)
            goBackFromAccount()

            awaitProfile()
        }
}
