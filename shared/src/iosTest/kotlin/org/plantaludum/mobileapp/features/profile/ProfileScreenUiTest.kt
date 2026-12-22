package org.plantaludum.mobileapp.features.profile

import androidx.compose.runtime.Composable
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.runComposeUiTest
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.plantaludum.mobileapp.core.ui.theme.PlantaludumTheme
import org.plantaludum.mobileapp.features.profile.domain.DayActivity.EMPTY
import org.plantaludum.mobileapp.features.profile.domain.DayActivity.LIGHT
import org.plantaludum.mobileapp.features.profile.domain.DayActivity.STRONG
import org.plantaludum.mobileapp.features.profile.domain.GuestFigures
import org.plantaludum.mobileapp.features.profile.presentation.ProfileAction
import org.plantaludum.mobileapp.features.profile.presentation.ProfileScreen
import org.plantaludum.mobileapp.features.profile.presentation.ProfileState
import org.plantaludum.mobileapp.features.profile.presentation.components.PROFILE_CREATE_ACCOUNT_TAG
import org.plantaludum.mobileapp.features.profile.presentation.components.PROFILE_FINISHED_GAMES_TAG
import org.plantaludum.mobileapp.features.profile.presentation.components.PROFILE_LOG_IN_TAG
import org.plantaludum.mobileapp.features.profile.presentation.components.PROFILE_EDIT_TAG
import org.plantaludum.mobileapp.features.profile.presentation.components.PROFILE_SPECIES_TAG
import org.plantaludum.mobileapp.features.profile.presentation.components.profileDayTag
import plantaludum.shared.generated.resources.Res
import plantaludum.shared.generated.resources.profile_cd_back
import plantaludum.shared.generated.resources.profile_cd_settings
import plantaludum.shared.generated.resources.profile_day_activity_light
import plantaludum.shared.generated.resources.profile_day_activity_none
import plantaludum.shared.generated.resources.profile_day_activity_strong
import plantaludum.shared.generated.resources.profile_day_friday
import plantaludum.shared.generated.resources.profile_day_monday
import plantaludum.shared.generated.resources.profile_day_tuesday
import plantaludum.shared.generated.resources.profile_edit
import plantaludum.shared.generated.resources.profile_finished_games
import plantaludum.shared.generated.resources.profile_guest_device
import plantaludum.shared.generated.resources.profile_guest_name
import plantaludum.shared.generated.resources.profile_invitation_title
import plantaludum.shared.generated.resources.profile_my_quizzes
import plantaludum.shared.generated.resources.profile_quizzes_reserved_title
import plantaludum.shared.generated.resources.profile_species_encountered
import plantaludum.shared.generated.resources.profile_week_active_days
import plantaludum.shared.generated.resources.profile_week_title
import plantaludum.shared.generated.resources.sign_out
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The texts of the screen in the language of the simulator, read in the composition under test. */
private class ProfileTexts {
    var back = ""
    var settings = ""
    var edit = ""
    var signOut = ""
    var guest = ""
    var device = ""
    var invitation = ""
    var week = ""
    var twoActiveDays = ""
    var finishedGames = ""
    var species = ""
    var myQuizzes = ""
    var reserved = ""
    var mondayEmpty = ""
    var tuesdayLight = ""
    var fridayStrong = ""

    @Composable
    fun Read() {
        back = stringResource(Res.string.profile_cd_back)
        settings = stringResource(Res.string.profile_cd_settings)
        edit = stringResource(Res.string.profile_edit)
        signOut = stringResource(Res.string.sign_out)
        guest = stringResource(Res.string.profile_guest_name)
        device = stringResource(Res.string.profile_guest_device)
        invitation = stringResource(Res.string.profile_invitation_title)
        week = stringResource(Res.string.profile_week_title)
        twoActiveDays = pluralStringResource(Res.plurals.profile_week_active_days, 2, 2)
        finishedGames = stringResource(Res.string.profile_finished_games)
        species = stringResource(Res.string.profile_species_encountered)
        myQuizzes = stringResource(Res.string.profile_my_quizzes)
        reserved = stringResource(Res.string.profile_quizzes_reserved_title)
        mondayEmpty = stringResource(Res.string.profile_day_activity_none, stringResource(Res.string.profile_day_monday))
        tuesdayLight = stringResource(Res.string.profile_day_activity_light, stringResource(Res.string.profile_day_tuesday))
        fridayStrong = stringResource(Res.string.profile_day_activity_strong, stringResource(Res.string.profile_day_friday))
    }
}

@OptIn(ExperimentalTestApi::class)
class ProfileScreenUiTest {

    private val guest = ProfileState.Guest(
        figures = GuestFigures(finishedGames = 5, speciesEncountered = 17, week = listOf(EMPTY, LIGHT, EMPTY, EMPTY, STRONG, EMPTY, EMPTY)),
    )

    private fun profileTest(state: ProfileState, check: ComposeUiTest.(texts: ProfileTexts, actions: List<ProfileAction>) -> Unit) = runComposeUiTest {
        val texts = ProfileTexts()
        val actions = mutableListOf<ProfileAction>()
        setContent {
            texts.Read()
            PlantaludumTheme { ProfileScreen(state, onAction = { actions += it }) }
        }
        check(texts, actions)
    }

    private fun SemanticsNodeInteraction.spoken(): List<String> = fetchSemanticsNode().config.let { config ->
        config.getOrNull(SemanticsProperties.Text).orEmpty().map { it.text } + config.getOrNull(SemanticsProperties.ContentDescription).orEmpty()
    }

    private fun SemanticsNodeInteraction.isHeading() = SemanticsProperties.Heading in fetchSemanticsNode().config

    @Test
    fun theGuestIsNamedAndTheBackButtonIsLabelled() = profileTest(guest) { texts, actions ->
        onNodeWithText(texts.guest).assertIsDisplayed()
        onNodeWithText(texts.device).assertIsDisplayed()

        onNodeWithContentDescription(texts.back).assertHasClickAction().performClick()
        assertEquals(listOf<ProfileAction>(ProfileAction.OnBackClick), actions)
    }

    @Test
    fun theSectionsAreHeadings() = profileTest(guest) { texts, _ ->
        listOf(texts.invitation, texts.week, texts.myQuizzes).forEach { title ->
            assertTrue(onNodeWithText(title).performScrollTo().isHeading(), title)
        }
        onNodeWithText(texts.reserved).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun theTwoActionsOfTheInvitationAreButtons() = profileTest(guest) { _, actions ->
        listOf(PROFILE_CREATE_ACCOUNT_TAG, PROFILE_LOG_IN_TAG).forEach { tag ->
            val button = onNodeWithTag(tag).performScrollTo().assertIsEnabled().assertHasClickAction()
            assertEquals(Role.Button, button.fetchSemanticsNode().config.getOrNull(SemanticsProperties.Role))
            button.performClick()
        }

        assertEquals(listOf(ProfileAction.OnCreateAccountClick, ProfileAction.OnLogInClick), actions)
    }

    @Test
    fun theTwoActionsCannotBeTappedWhileAnAttemptIsInProgress() = profileTest(guest.copy(isAuthenticating = true)) { _, _ ->
        onNodeWithTag(PROFILE_CREATE_ACCOUNT_TAG).assertIsNotEnabled()
        onNodeWithTag(PROFILE_LOG_IN_TAG).assertIsNotEnabled()
    }

    @Test
    fun aFigureIsReadWithItsLabelAsOneElement() = profileTest(guest) { texts, _ ->
        assertEquals(listOf("5", texts.finishedGames), onNodeWithTag(PROFILE_FINISHED_GAMES_TAG).performScrollTo().spoken())
        assertEquals(listOf("17", texts.species), onNodeWithTag(PROFILE_SPECIES_TAG).performScrollTo().spoken())
    }

    @Test
    fun aDayIsReadWithItsNameAndItsLevelAndNotWithItsLetter() = profileTest(guest) { texts, _ ->
        assertEquals(listOf(texts.mondayEmpty), onNodeWithTag(profileDayTag(0)).performScrollTo().spoken())
        assertEquals(listOf(texts.tuesdayLight), onNodeWithTag(profileDayTag(1)).spoken())
        assertEquals(listOf(texts.fridayStrong), onNodeWithTag(profileDayTag(4)).spoken())
        onNodeWithText(texts.twoActiveDays).assertIsDisplayed()
    }

    @Test
    fun noFigureIsShownBeforeTheGamesAreRead() = profileTest(ProfileState.Guest()) { texts, _ ->
        onNodeWithTag(PROFILE_FINISHED_GAMES_TAG).assertDoesNotExist()
        onNodeWithText(texts.week).assertDoesNotExist()
        onNodeWithTag(PROFILE_CREATE_ACCOUNT_TAG).assertIsDisplayed()
    }

    @Test
    fun anAccountShowsItsUsernameAndEditMyProfileWithoutSignOutOrGuestContent() =
        profileTest(ProfileState.Account(username = "alex", initials = "AM")) { texts, actions ->
            onNodeWithText("alex").assertIsDisplayed()
            // The initials of the avatar are decorative.
            onNodeWithText("AM").assertDoesNotExist()
            onNodeWithText(texts.invitation).assertDoesNotExist()
            onNodeWithTag(PROFILE_FINISHED_GAMES_TAG).assertDoesNotExist()
            onNodeWithText(texts.signOut).assertDoesNotExist()

            val edit = onNodeWithTag(PROFILE_EDIT_TAG).assertIsEnabled().assertHasClickAction()
            assertEquals(listOf(texts.edit), edit.spoken())
            edit.performClick()
            assertEquals(listOf<ProfileAction>(ProfileAction.OnEditProfileClick), actions)
        }

    @Test
    fun theGearIconOpensTheSettingsForAGuestAndForAnAccount() {
        listOf(guest, ProfileState.Account(username = "alex", initials = "AM")).forEach { state ->
            profileTest(state) { texts, actions ->
                val gear = onNodeWithContentDescription(texts.settings).assertHasClickAction()
                assertEquals(Role.Button, gear.fetchSemanticsNode().config.getOrNull(SemanticsProperties.Role))
                gear.performClick()
                assertEquals(listOf<ProfileAction>(ProfileAction.OnSettingsClick), actions)
            }
        }
    }
}
