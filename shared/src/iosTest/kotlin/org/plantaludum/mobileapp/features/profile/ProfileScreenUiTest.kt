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
import org.plantaludum.mobileapp.features.profile.domain.GuestFigures
import org.plantaludum.mobileapp.features.profile.domain.MemberSince
import org.plantaludum.mobileapp.features.profile.presentation.AccountContent
import org.plantaludum.mobileapp.features.profile.presentation.AccountErrorKind
import org.plantaludum.mobileapp.features.profile.presentation.AccountFigures
import org.plantaludum.mobileapp.features.profile.presentation.ProfileAction
import org.plantaludum.mobileapp.features.profile.presentation.ProfileScreen
import org.plantaludum.mobileapp.features.profile.presentation.ProfileState
import org.plantaludum.mobileapp.features.profile.presentation.components.PROFILE_CREATE_ACCOUNT_TAG
import org.plantaludum.mobileapp.features.profile.presentation.components.PROFILE_FINISHED_GAMES_TAG
import org.plantaludum.mobileapp.features.profile.presentation.components.PROFILE_LOG_IN_TAG
import org.plantaludum.mobileapp.features.profile.presentation.components.PROFILE_EDIT_TAG
import org.plantaludum.mobileapp.features.profile.presentation.components.PROFILE_LOADING_TAG
import org.plantaludum.mobileapp.features.profile.presentation.components.PROFILE_RETRY_TAG
import org.plantaludum.mobileapp.features.profile.presentation.components.profileDayTag
import plantaludum.shared.generated.resources.Res
import plantaludum.shared.generated.resources.profile_cd_back
import plantaludum.shared.generated.resources.profile_cd_settings
import plantaludum.shared.generated.resources.profile_day_activity_light
import plantaludum.shared.generated.resources.profile_day_activity_none
import plantaludum.shared.generated.resources.profile_day_activity_strong
import plantaludum.shared.generated.resources.profile_day_friday
import plantaludum.shared.generated.resources.profile_day_monday
import plantaludum.shared.generated.resources.profile_day_thursday
import plantaludum.shared.generated.resources.profile_day_tuesday
import plantaludum.shared.generated.resources.profile_edit
import plantaludum.shared.generated.resources.profile_error
import plantaludum.shared.generated.resources.profile_error_network
import plantaludum.shared.generated.resources.profile_loading
import plantaludum.shared.generated.resources.profile_member_since_today
import plantaludum.shared.generated.resources.profile_member_since_weeks
import plantaludum.shared.generated.resources.profile_retry
import plantaludum.shared.generated.resources.profile_stale
import plantaludum.shared.generated.resources.profile_week_no_game
import plantaludum.shared.generated.resources.profile_finished_games
import plantaludum.shared.generated.resources.profile_guest_device
import plantaludum.shared.generated.resources.profile_guest_name
import plantaludum.shared.generated.resources.profile_invitation_title
import plantaludum.shared.generated.resources.profile_my_quizzes
import plantaludum.shared.generated.resources.profile_quizzes_reserved_title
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
    var myQuizzes = ""
    var reserved = ""
    var mondayEmpty = ""
    var mondayLight = ""
    var tuesdayLight = ""
    var fridayStrong = ""
    var thursdayStrong = ""
    var noGame = ""
    var memberSinceToday = ""
    var memberSinceThreeWeeks = ""
    var loading = ""
    var stale = ""
    var retry = ""
    var errorNetwork = ""
    var error = ""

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
        myQuizzes = stringResource(Res.string.profile_my_quizzes)
        reserved = stringResource(Res.string.profile_quizzes_reserved_title)
        mondayEmpty = stringResource(Res.string.profile_day_activity_none, stringResource(Res.string.profile_day_monday))
        mondayLight = stringResource(Res.string.profile_day_activity_light, stringResource(Res.string.profile_day_monday))
        tuesdayLight = stringResource(Res.string.profile_day_activity_light, stringResource(Res.string.profile_day_tuesday))
        fridayStrong = stringResource(Res.string.profile_day_activity_strong, stringResource(Res.string.profile_day_friday))
        thursdayStrong = stringResource(Res.string.profile_day_activity_strong, stringResource(Res.string.profile_day_thursday))
        noGame = stringResource(Res.string.profile_week_no_game)
        memberSinceToday = stringResource(Res.string.profile_member_since_today)
        memberSinceThreeWeeks = pluralStringResource(Res.plurals.profile_member_since_weeks, 3, 3)
        loading = stringResource(Res.string.profile_loading)
        stale = stringResource(Res.string.profile_stale)
        retry = stringResource(Res.string.profile_retry)
        errorNetwork = stringResource(Res.string.profile_error_network)
        error = stringResource(Res.string.profile_error)
    }
}

@OptIn(ExperimentalTestApi::class)
class ProfileScreenUiTest {

    private val guest = ProfileState.Guest(
        figures = GuestFigures(finishedGames = 5, week = listOf(0, 1, 0, 0, 2, 0, 0)),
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
    fun aWeekWithoutAnyGameReadsNoGameForAGuestAndForAnAccount() {
        val emptyWeek = List(7) { 0 }
        listOf(
            ProfileState.Guest(figures = GuestFigures(finishedGames = 3, week = emptyWeek)),
            account(AccountContent.Loaded(accountFigures.copy(week = emptyWeek))),
        ).forEach { state ->
            profileTest(state) { texts, _ ->
                onNodeWithText(texts.noGame).performScrollTo().assertIsDisplayed()
                assertEquals(listOf(texts.mondayEmpty), onNodeWithTag(profileDayTag(0)).spoken())
            }
        }
    }

    private val accountFigures = AccountFigures(memberSince = MemberSince.Weeks(3), finishedGames = 12, week = listOf(1, 0, 0, 2, 0, 0, 0))

    private fun account(content: AccountContent) = ProfileState.Account(username = "alex", initials = "AM", content = content)

    @Test
    fun anAccountShowsItsUsernameAndEditMyProfileWithoutSignOutOrGuestContent() =
        profileTest(account(AccountContent.Loaded(accountFigures))) { texts, actions ->
            onNodeWithText("alex").assertIsDisplayed()
            // The initials of the avatar are decorative.
            onNodeWithText("AM").assertDoesNotExist()
            onNodeWithText(texts.invitation).assertDoesNotExist()
            onNodeWithText(texts.myQuizzes).assertDoesNotExist()
            onNodeWithTag(PROFILE_CREATE_ACCOUNT_TAG).assertDoesNotExist()
            onNodeWithText(texts.signOut).assertDoesNotExist()

            val edit = onNodeWithTag(PROFILE_EDIT_TAG).assertIsEnabled().assertHasClickAction()
            assertEquals(listOf(texts.edit), edit.spoken())
            edit.performClick()
            assertEquals(listOf<ProfileAction>(ProfileAction.OnEditProfileClick), actions)
        }

    @Test
    fun anAccountShowsMemberSinceItsWeekAndItsFinishedGames() = profileTest(account(AccountContent.Loaded(accountFigures))) { texts, _ ->
        onNodeWithText(texts.memberSinceThreeWeeks).assertIsDisplayed()
        assertTrue(onNodeWithText(texts.week).performScrollTo().isHeading())
        assertEquals(listOf(texts.thursdayStrong), onNodeWithTag(profileDayTag(3)).spoken())
        assertEquals(listOf(texts.mondayLight), onNodeWithTag(profileDayTag(0)).spoken())
        onNodeWithText(texts.twoActiveDays).assertIsDisplayed()
        assertEquals(listOf("12", texts.finishedGames), onNodeWithTag(PROFILE_FINISHED_GAMES_TAG).performScrollTo().spoken())
        onNodeWithText(texts.stale).assertDoesNotExist()
        onNodeWithTag(PROFILE_RETRY_TAG).assertDoesNotExist()
    }

    @Test
    fun anAccountRegisteredTodaySaysSoAndAnUnknownDateShowsNoLine() {
        profileTest(account(AccountContent.Loaded(accountFigures.copy(memberSince = MemberSince.Today)))) { texts, _ ->
            onNodeWithText(texts.memberSinceToday).assertIsDisplayed()
        }
        profileTest(account(AccountContent.Loaded(accountFigures.copy(memberSince = null)))) { texts, _ ->
            onNodeWithText("alex").assertIsDisplayed()
            onNodeWithText(texts.memberSinceToday).assertDoesNotExist()
            onNodeWithText(texts.memberSinceThreeWeeks).assertDoesNotExist()
        }
    }

    @Test
    fun contentThatMayBeOutOfDateSaysSoAndOffersRetry() =
        profileTest(account(AccountContent.Loaded(accountFigures, isStale = true))) { texts, actions ->
            onNodeWithText(texts.stale).performScrollTo().assertIsDisplayed()
            onNodeWithText(texts.memberSinceThreeWeeks).assertExists()
            onNodeWithTag(PROFILE_FINISHED_GAMES_TAG).assertExists()

            val retry = onNodeWithTag(PROFILE_RETRY_TAG).assertHasClickAction()
            assertEquals(listOf(texts.retry), retry.spoken())
            retry.performClick()
            assertEquals(listOf<ProfileAction>(ProfileAction.OnRetryClick), actions)
        }

    @Test
    fun theWeekCardIsLeftOutWhenTheDaysKeptAreNotThoseOfTheWeek() =
        profileTest(account(AccountContent.Loaded(accountFigures.copy(week = null), isStale = true))) { texts, _ ->
            onNodeWithText(texts.week).assertDoesNotExist()
            onNodeWithTag(profileDayTag(0)).assertDoesNotExist()
            assertEquals(listOf("12", texts.finishedGames), onNodeWithTag(PROFILE_FINISHED_GAMES_TAG).performScrollTo().spoken())
        }

    @Test
    fun theLoadingStateIsUnderTheUsernameAndIsAnnounced() = profileTest(account(AccountContent.Loading)) { texts, _ ->
        onNodeWithText("alex").assertIsDisplayed()
        onNodeWithTag(PROFILE_EDIT_TAG).assertIsDisplayed()
        assertEquals(listOf(texts.loading), onNodeWithTag(PROFILE_LOADING_TAG).spoken())
        onNodeWithTag(PROFILE_FINISHED_GAMES_TAG).assertDoesNotExist()
        onNodeWithTag(PROFILE_RETRY_TAG).assertDoesNotExist()
    }

    @Test
    fun eachErrorHasItsMessageAndRetry() {
        listOf(AccountErrorKind.NO_CONNECTION, AccountErrorKind.OTHER).forEach { kind ->
            profileTest(account(AccountContent.Error(kind))) { texts, actions ->
                assertTrue(texts.errorNetwork != texts.error)
                val (shown, hidden) = if (kind == AccountErrorKind.NO_CONNECTION) texts.errorNetwork to texts.error else texts.error to texts.errorNetwork
                onNodeWithText("alex").assertIsDisplayed()
                onNodeWithText(shown).assertIsDisplayed()
                onNodeWithText(hidden).assertDoesNotExist()
                onNodeWithTag(PROFILE_FINISHED_GAMES_TAG).assertDoesNotExist()

                onNodeWithTag(PROFILE_RETRY_TAG).assertHasClickAction().performClick()
                assertEquals(listOf<ProfileAction>(ProfileAction.OnRetryClick), actions)
            }
        }
    }

    @Test
    fun theGearIconOpensTheSettingsForAGuestAndForAnAccount() {
        listOf(guest, account(AccountContent.Loading), account(AccountContent.Loaded(accountFigures))).forEach { state ->
            profileTest(state) { texts, actions ->
                val gear = onNodeWithContentDescription(texts.settings).assertHasClickAction()
                assertEquals(Role.Button, gear.fetchSemanticsNode().config.getOrNull(SemanticsProperties.Role))
                gear.performClick()
                assertEquals(listOf<ProfileAction>(ProfileAction.OnSettingsClick), actions)
            }
        }
    }
}
