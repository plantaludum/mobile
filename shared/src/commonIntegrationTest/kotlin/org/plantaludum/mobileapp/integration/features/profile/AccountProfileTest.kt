package org.plantaludum.mobileapp.integration.features.profile

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import org.jetbrains.compose.resources.StringResource
import org.koin.compose.viewmodel.koinViewModel
import org.plantaludum.mobileapp.features.profile.presentation.ProfileScreenRoot
import org.plantaludum.mobileapp.features.profile.presentation.components.PROFILE_EDIT_TAG
import org.plantaludum.mobileapp.features.profile.presentation.components.PROFILE_FINISHED_GAMES_TAG
import org.plantaludum.mobileapp.features.profile.presentation.components.PROFILE_RETRY_TAG
import org.plantaludum.mobileapp.features.profile.presentation.components.profileDayTag
import org.plantaludum.mobileapp.integration.harness.IntegrationTestScope
import org.plantaludum.mobileapp.integration.harness.accountProfileOffline
import org.plantaludum.mobileapp.integration.harness.accountProfileReplies
import org.plantaludum.mobileapp.integration.harness.profileSectionReplies
import org.plantaludum.mobileapp.integration.harness.profileSectionsOffline
import org.plantaludum.mobileapp.integration.harness.integrationTest
import plantaludum.shared.generated.resources.Res
import plantaludum.shared.generated.resources.profile_day_activity_light
import plantaludum.shared.generated.resources.profile_day_activity_strong
import plantaludum.shared.generated.resources.profile_day_monday
import plantaludum.shared.generated.resources.profile_day_thursday
import plantaludum.shared.generated.resources.profile_error_network
import plantaludum.shared.generated.resources.profile_member_since_weeks
import plantaludum.shared.generated.resources.profile_stale
import plantaludum.shared.generated.resources.profile_week_active_days
import plantaludum.shared.generated.resources.profile_week_title
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class AccountProfileTest {

    // The account registered 22 days before the day of the scenario.
    private val figures =
        accountProfileReplies("user-a", "alex", completedGameCount = 12, week = listOf(1, 0, 0, 2, 0, 0, 0)) + profileSectionReplies("user-a")
    private val offline = accountProfileOffline() + profileSectionsOffline("user-a")

    @Test
    fun aSignedInUserSeesTheFiguresOfTheAccountThenTheContentKeptWithoutNetwork() {
        var opening by mutableIntStateOf(0)
        integrationTest(
            *(figures + offline + accountProfileReplies("user-a", "alex", completedGameCount = 13) + profileSectionReplies("user-a")).toTypedArray(),
        ) {
            app.signIn("user-a", username = "alex")
            setScreen {
                // A new key gives a new ViewModel, as after a relaunch of the app.
                ProfileScreenRoot(viewModel = koinViewModel(key = "profile-$opening"))
            }

            awaitText("alex")
            awaitAccountFigures()
            awaitNoText(label(Res.string.profile_stale))
            onNodeWithTag(PROFILE_EDIT_TAG).assertIsDisplayed()
            awaitCalls(4)

            // The network is lost and the app is opened again: what was received stays.
            opening++
            awaitText(Res.string.profile_stale)
            awaitAccountFigures()
            awaitCalls(8)

            onNodeWithTag(PROFILE_RETRY_TAG).performScrollTo().performClick()
            awaitNoText(label(Res.string.profile_stale))
            awaitFigure(PROFILE_FINISHED_GAMES_TAG, "13")
            awaitCalls(12)
        }
    }

    @Test
    fun withoutNetworkAndNothingKeptTheUsernameIsShownWithRetryWhichLoadsTheFigures() =
        integrationTest(*(offline + figures).toTypedArray()) {
            app.signIn("user-a", username = "alex")
            setScreen { ProfileScreenRoot() }

            awaitText("alex")
            awaitText(Res.string.profile_error_network)
            assertEquals(0, onAllNodesWithTag(PROFILE_FINISHED_GAMES_TAG).fetchSemanticsNodes().size)

            onNodeWithTag(PROFILE_RETRY_TAG).performClick()

            awaitAccountFigures()
            awaitNoText(label(Res.string.profile_error_network))
            awaitCalls(8)
        }

    private fun IntegrationTestScope.awaitAccountFigures() {
        awaitText(label(Res.plurals.profile_member_since_weeks, 3))
        awaitFigure(PROFILE_FINISHED_GAMES_TAG, "12")
        awaitText(Res.string.profile_week_title)
        awaitText(label(Res.plurals.profile_week_active_days, 2))
        assertEquals(dayLabel(Res.string.profile_day_activity_light, Res.string.profile_day_monday), spokenDay(0))
        assertEquals(dayLabel(Res.string.profile_day_activity_strong, Res.string.profile_day_thursday), spokenDay(3))
    }

    private fun IntegrationTestScope.dayLabel(
        activity: StringResource,
        day: StringResource,
    ) = label(activity).replace("%1\$s", label(day))

    private fun IntegrationTestScope.spokenDay(day: Int): String =
        onNodeWithTag(profileDayTag(day)).fetchSemanticsNode().config.getOrNull(SemanticsProperties.ContentDescription).orEmpty().single()
}
