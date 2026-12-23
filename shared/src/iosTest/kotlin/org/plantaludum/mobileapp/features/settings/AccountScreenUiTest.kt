package org.plantaludum.mobileapp.features.settings

import androidx.compose.runtime.Composable
import androidx.compose.ui.semantics.SemanticsActions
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
import org.jetbrains.compose.resources.stringResource
import kotlinx.datetime.TimeZoneContext
import org.plantaludum.mobileapp.core.i18n.LocaleFormatter
import org.plantaludum.mobileapp.core.i18n.PlatformLocaleFormatter
import platform.Foundation.NSLocale
import org.plantaludum.mobileapp.core.ui.theme.PlantaludumTheme
import org.plantaludum.mobileapp.features.settings.presentation.account.ACCOUNT_DELETE_TAG
import org.plantaludum.mobileapp.features.settings.presentation.account.ACCOUNT_EDIT_TAG
import org.plantaludum.mobileapp.features.settings.presentation.account.ACCOUNT_EMAIL_TAG
import org.plantaludum.mobileapp.features.settings.presentation.account.ACCOUNT_PASSWORD_TAG
import org.plantaludum.mobileapp.features.settings.presentation.account.ACCOUNT_SIGN_OUT_TAG
import org.plantaludum.mobileapp.features.settings.presentation.account.ACCOUNT_USERNAME_TAG
import org.plantaludum.mobileapp.features.settings.presentation.account.AccountAction
import org.plantaludum.mobileapp.features.settings.presentation.account.AccountScreen
import org.plantaludum.mobileapp.features.settings.presentation.account.AccountState
import plantaludum.shared.generated.resources.Res
import plantaludum.shared.generated.resources.account_cd_back
import plantaludum.shared.generated.resources.account_change_password
import plantaludum.shared.generated.resources.account_delete
import plantaludum.shared.generated.resources.account_delete_line
import plantaludum.shared.generated.resources.account_deletion_unavailable
import plantaludum.shared.generated.resources.account_edit_information
import plantaludum.shared.generated.resources.account_email
import plantaludum.shared.generated.resources.account_email_not_verified
import plantaludum.shared.generated.resources.account_email_verified
import plantaludum.shared.generated.resources.account_information_title
import plantaludum.shared.generated.resources.account_manage_title
import plantaludum.shared.generated.resources.account_opens_in_browser
import plantaludum.shared.generated.resources.account_title
import plantaludum.shared.generated.resources.account_username
import plantaludum.shared.generated.resources.sign_out
import plantaludum.shared.generated.resources.sign_out_line
import org.plantaludum.mobileapp.features.settings.presentation.account.ACCOUNT_MEMBER_SINCE_TAG
import plantaludum.shared.generated.resources.account_member_since
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

private const val EMAIL = "firstname.lastname@example.org"

/** The texts of the screen in the language of the simulator, read in the composition under test. */
private class AccountTexts {
    var title = ""
    var back = ""
    var information = ""
    var manage = ""
    var username = ""
    var email = ""
    var memberSince = ""
    var verified = ""
    var notVerified = ""
    var edit = ""
    var password = ""
    var browser = ""
    var signOut = ""
    var signOutLine = ""
    var delete = ""
    var deleteLine = ""
    var unavailable = ""

    @Composable
    fun Read() {
        title = stringResource(Res.string.account_title)
        back = stringResource(Res.string.account_cd_back)
        information = stringResource(Res.string.account_information_title)
        manage = stringResource(Res.string.account_manage_title)
        username = stringResource(Res.string.account_username)
        email = stringResource(Res.string.account_email)
        memberSince = stringResource(Res.string.account_member_since)
        verified = stringResource(Res.string.account_email_verified, EMAIL)
        notVerified = stringResource(Res.string.account_email_not_verified, EMAIL)
        edit = stringResource(Res.string.account_edit_information)
        password = stringResource(Res.string.account_change_password)
        browser = stringResource(Res.string.account_opens_in_browser)
        signOut = stringResource(Res.string.sign_out)
        signOutLine = stringResource(Res.string.sign_out_line)
        delete = stringResource(Res.string.account_delete)
        deleteLine = stringResource(Res.string.account_delete_line)
        unavailable = stringResource(Res.string.account_deletion_unavailable)
    }
}

/** 14 March 2026 at 09:30 UTC. */
private const val MARCH_14_2026 = 1_773_480_600_000

/** The device formatter with a fixed language and zone, so that the entry does not follow the simulator. */
private object FrenchInParis : LocaleFormatter by PlatformLocaleFormatter {
    override fun monthYear(epochMillis: Long): String =
        PlatformLocaleFormatter.monthYear(epochMillis, NSLocale(localeIdentifier = "fr_FR"), TimeZoneContext.System.get("Europe/Paris"))
}

@OptIn(ExperimentalTestApi::class)
class AccountScreenUiTest {

    private val account = AccountState(username = "instelce", email = EMAIL, isEmailVerified = true)

    private fun accountTest(state: AccountState, check: ComposeUiTest.(texts: AccountTexts, actions: List<AccountAction>) -> Unit) = runComposeUiTest {
        val texts = AccountTexts()
        val actions = mutableListOf<AccountAction>()
        setContent {
            texts.Read()
            PlantaludumTheme { AccountScreen(state, onAction = { actions += it }, formatter = FrenchInParis) }
        }
        check(texts, actions)
    }

    private fun SemanticsNodeInteraction.spoken(): List<String> = fetchSemanticsNode().config.let { config ->
        config.getOrNull(SemanticsProperties.Text).orEmpty().map { it.text } + config.getOrNull(SemanticsProperties.ContentDescription).orEmpty()
    }

    @Test
    fun theScreenIsTitledAndItsBackControlIsLabelled() = accountTest(account) { texts, actions ->
        onNodeWithText(texts.title).assertIsDisplayed()

        onNodeWithContentDescription(texts.back).assertHasClickAction().performClick()
        assertEquals(listOf<AccountAction>(AccountAction.OnBackClick), actions)
    }

    @Test
    fun theUsernameAndTheVerifiedEmailAreReadAsInformation() = accountTest(account) { texts, _ ->
        val username = onNodeWithTag(ACCOUNT_USERNAME_TAG)
        assertEquals(listOf(texts.username, "instelce"), username.spoken())
        assertFalse(SemanticsActions.OnClick in username.fetchSemanticsNode().config)
        assertEquals(listOf(texts.email, texts.verified), onNodeWithTag(ACCOUNT_EMAIL_TAG).spoken())
        assertTrue(EMAIL in texts.verified && texts.verified != texts.notVerified)
    }

    @Test
    fun memberSinceShowsTheMonthAndTheYearAsAnInformation() = accountTest(account.copy(memberSince = MARCH_14_2026)) { texts, _ ->
        val entry = onNodeWithTag(ACCOUNT_MEMBER_SINCE_TAG).performScrollTo()
        assertEquals(listOf(texts.memberSince, "mars 2026"), entry.spoken())
        assertFalse(SemanticsActions.OnClick in entry.fetchSemanticsNode().config)
    }

    @Test
    fun withoutAKnownDateTheEntryIsNotShown() = accountTest(account) { texts, _ ->
        onNodeWithTag(ACCOUNT_MEMBER_SINCE_TAG).assertDoesNotExist()
        onNodeWithText(texts.memberSince).assertDoesNotExist()
        onNodeWithTag(ACCOUNT_USERNAME_TAG).assertIsDisplayed()
        onNodeWithTag(ACCOUNT_EMAIL_TAG).assertIsDisplayed()
    }

    @Test
    fun anEmailThatIsNotVerifiedSaysSo() = accountTest(account.copy(isEmailVerified = false)) { texts, _ ->
        assertEquals(listOf(texts.email, texts.notVerified), onNodeWithTag(ACCOUNT_EMAIL_TAG).spoken())
    }

    @Test
    fun anEmailWithoutVerificationStateIsShownAloneAndAMissingEmailIsNotShown() {
        accountTest(account.copy(isEmailVerified = null)) { texts, _ ->
            assertEquals(listOf(texts.email, EMAIL), onNodeWithTag(ACCOUNT_EMAIL_TAG).spoken())
        }
        accountTest(account.copy(email = null)) { _, _ ->
            onNodeWithTag(ACCOUNT_EMAIL_TAG).assertDoesNotExist()
        }
    }

    @Test
    fun theTwoGroupsAreHeadings() = accountTest(account) { texts, _ ->
        listOf(texts.information, texts.manage).forEach { title ->
            assertTrue(SemanticsProperties.Heading in onNodeWithText(title).fetchSemanticsNode().config, title)
        }
    }

    @Test
    fun theEntriesThatOpenThePagesOfTheServerSayThatTheyOpenInTheBrowser() = accountTest(account) { texts, actions ->
        listOf(
            ACCOUNT_EDIT_TAG to listOf(texts.edit, texts.browser),
            ACCOUNT_PASSWORD_TAG to listOf(texts.password, texts.browser),
            ACCOUNT_SIGN_OUT_TAG to listOf(texts.signOut, texts.signOutLine),
            ACCOUNT_DELETE_TAG to listOf(texts.delete, texts.deleteLine),
        ).forEach { (tag, spoken) ->
            val entry = onNodeWithTag(tag).performScrollTo().assertIsEnabled().assertHasClickAction()
            assertEquals(spoken, entry.spoken(), tag)
            entry.performClick()
        }
        assertEquals(
            listOf(
                AccountAction.OnEditInformationClick, AccountAction.OnChangePasswordClick,
                AccountAction.OnSignOutClick, AccountAction.OnDeleteAccountClick,
            ),
            actions,
        )
    }

    @Test
    fun noEntryCanBeTappedWhileAPageOfTheServerIsOpenOrASignOutRuns() {
        listOf(account.copy(isActionInProgress = true), account.copy(isSigningOut = true)).forEach { state ->
            accountTest(state) { _, _ ->
                listOf(ACCOUNT_EDIT_TAG, ACCOUNT_PASSWORD_TAG, ACCOUNT_SIGN_OUT_TAG, ACCOUNT_DELETE_TAG).forEach { tag ->
                    onNodeWithTag(tag).performScrollTo().assertIsNotEnabled()
                }
            }
        }
    }

    @Test
    fun aRefusedDeletionShowsItsMessageAndAcknowledgesIt() = accountTest(account.copy(isDeletionUnavailable = true)) { texts, actions ->
        waitUntil(timeoutMillis = 5_000) { onAllNodes(androidx.compose.ui.test.hasText(texts.unavailable)).fetchSemanticsNodes().isNotEmpty() }
        onNodeWithText(texts.unavailable).assertIsDisplayed()
        assertEquals(listOf<AccountAction>(AccountAction.OnDeletionMessageShown), actions)
    }

    @Test
    fun noMessageIsShownOtherwise() = accountTest(account) { texts, actions ->
        onNodeWithText(texts.unavailable).assertDoesNotExist()
        assertEquals(emptyList(), actions)
    }
}
