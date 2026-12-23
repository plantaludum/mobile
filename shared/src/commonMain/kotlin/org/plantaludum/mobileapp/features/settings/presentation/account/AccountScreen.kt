package org.plantaludum.mobileapp.features.settings.presentation.account

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.composables.icons.lucide.CalendarDays
import com.composables.icons.lucide.ChevronLeft
import kotlinx.coroutines.launch
import com.composables.icons.lucide.ExternalLink
import com.composables.icons.lucide.Lock
import com.composables.icons.lucide.LogOut
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Mail
import com.composables.icons.lucide.Pencil
import com.composables.icons.lucide.Trash2
import com.composables.icons.lucide.User
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.plantaludum.mobileapp.core.ui.components.SignOutDialog
import org.plantaludum.mobileapp.core.ui.theme.PlantaludumTheme
import org.plantaludum.mobileapp.core.i18n.LocaleFormatter
import org.plantaludum.mobileapp.core.i18n.PlatformLocaleFormatter
import org.plantaludum.mobileapp.features.settings.presentation.components.SettingsEntry
import org.plantaludum.mobileapp.features.settings.presentation.components.SettingsGroup
import org.plantaludum.mobileapp.features.settings.presentation.components.SettingsGroupTitle
import plantaludum.shared.generated.resources.Res
import plantaludum.shared.generated.resources.account_cd_back
import plantaludum.shared.generated.resources.account_change_password
import plantaludum.shared.generated.resources.account_delete
import plantaludum.shared.generated.resources.account_delete_line
import plantaludum.shared.generated.resources.account_deletion_unavailable
import plantaludum.shared.generated.resources.account_edit_information
import plantaludum.shared.generated.resources.account_email
import plantaludum.shared.generated.resources.account_member_since
import plantaludum.shared.generated.resources.account_email_not_verified
import plantaludum.shared.generated.resources.account_email_verified
import plantaludum.shared.generated.resources.account_information_title
import plantaludum.shared.generated.resources.account_manage_title
import plantaludum.shared.generated.resources.account_opens_in_browser
import plantaludum.shared.generated.resources.account_title
import plantaludum.shared.generated.resources.account_username
import plantaludum.shared.generated.resources.sign_out
import plantaludum.shared.generated.resources.sign_out_line

internal const val ACCOUNT_USERNAME_TAG = "account-username"
internal const val ACCOUNT_EMAIL_TAG = "account-email"
internal const val ACCOUNT_MEMBER_SINCE_TAG = "account-member-since"
internal const val ACCOUNT_EDIT_TAG = "account-edit"
internal const val ACCOUNT_PASSWORD_TAG = "account-password"
internal const val ACCOUNT_SIGN_OUT_TAG = "account-sign-out"
internal const val ACCOUNT_DELETE_TAG = "account-delete"

/** Account of the signed-in user, and the actions that the authentication server runs on its own pages. */
@Composable
fun AccountScreenRoot(
    contentPadding: PaddingValues = PaddingValues(),
    onBack: () -> Unit = {},
    viewModel: AccountViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    AccountScreen(
        state = state,
        onAction = { action ->
            when (action) {
                AccountAction.OnBackClick -> onBack()
                else -> viewModel.onAction(action)
            }
        },
        contentPadding = contentPadding,
    )
    if (state.isSignOutDialogOpen) {
        SignOutDialog(
            onCancel = { viewModel.onAction(AccountAction.OnSignOutDismiss) },
            onConfirm = { viewModel.onAction(AccountAction.OnSignOutConfirm) },
        )
    }
}

/** Account screen (Figma `1220:7521`). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccountScreen(
    state: AccountState,
    onAction: (AccountAction) -> Unit,
    contentPadding: PaddingValues = PaddingValues(),
    formatter: LocaleFormatter = PlatformLocaleFormatter,
) {
    val snackbars = remember { SnackbarHostState() }
    val deletionUnavailable = stringResource(Res.string.account_deletion_unavailable)
    val scope = rememberCoroutineScope()
    LaunchedEffect(state.isDeletionUnavailable) {
        if (!state.isDeletionUnavailable) return@LaunchedEffect
        // Acknowledged at once, so that the message is shown once even if the screen is rebuilt
        // while it is visible. The acknowledgement restarts this effect, so the message is shown
        // from another coroutine, which the restart does not cancel.
        onAction(AccountAction.OnDeletionMessageShown)
        scope.launch { snackbars.showSnackbar(deletionUnavailable) }
    }
    // One page of the server at a time, and none once the sign-out started.
    val canAct = !state.isActionInProgress && !state.isSigningOut
    Scaffold(
        modifier = Modifier.fillMaxSize().padding(contentPadding),
        containerColor = MaterialTheme.colorScheme.surface,
        // The shell reserves the bottom inset through contentPadding; the top bar handles the top one.
        contentWindowInsets = WindowInsets(0),
        snackbarHost = { SnackbarHost(snackbars) },
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(stringResource(Res.string.account_title)) },
                navigationIcon = {
                    IconButton(onClick = { onAction(AccountAction.OnBackClick) }) {
                        Icon(Lucide.ChevronLeft, contentDescription = stringResource(Res.string.account_cd_back))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface),
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(top = 8.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp),
        ) {
            Column {
                SettingsGroupTitle(stringResource(Res.string.account_information_title))
                SettingsGroup {
                    SettingsEntry(
                        icon = Lucide.User,
                        title = stringResource(Res.string.account_username),
                        line = state.username,
                        modifier = Modifier.testTag(ACCOUNT_USERNAME_TAG),
                    )
                    if (state.email != null) {
                        SettingsEntry(
                            icon = Lucide.Mail,
                            title = stringResource(Res.string.account_email),
                            line = when (state.isEmailVerified) {
                                true -> stringResource(Res.string.account_email_verified, state.email)
                                false -> stringResource(Res.string.account_email_not_verified, state.email)
                                null -> state.email
                            },
                            modifier = Modifier.testTag(ACCOUNT_EMAIL_TAG),
                        )
                    }
                    if (state.memberSince != null) {
                        SettingsEntry(
                            icon = Lucide.CalendarDays,
                            title = stringResource(Res.string.account_member_since),
                            line = formatter.monthYear(state.memberSince),
                            modifier = Modifier.testTag(ACCOUNT_MEMBER_SINCE_TAG),
                        )
                    }
                }
            }
            Column {
                SettingsGroupTitle(stringResource(Res.string.account_manage_title))
                SettingsGroup {
                    SettingsEntry(
                        icon = Lucide.Pencil,
                        title = stringResource(Res.string.account_edit_information),
                        line = stringResource(Res.string.account_opens_in_browser),
                        onClick = { onAction(AccountAction.OnEditInformationClick) },
                        enabled = canAct,
                        trailingIcon = Lucide.ExternalLink,
                        modifier = Modifier.testTag(ACCOUNT_EDIT_TAG),
                    )
                    SettingsEntry(
                        icon = Lucide.Lock,
                        title = stringResource(Res.string.account_change_password),
                        line = stringResource(Res.string.account_opens_in_browser),
                        onClick = { onAction(AccountAction.OnChangePasswordClick) },
                        enabled = canAct,
                        trailingIcon = Lucide.ExternalLink,
                        modifier = Modifier.testTag(ACCOUNT_PASSWORD_TAG),
                    )
                }
            }
            SettingsGroup {
                SettingsEntry(
                    icon = Lucide.LogOut,
                    title = stringResource(Res.string.sign_out),
                    line = stringResource(Res.string.sign_out_line),
                    onClick = { onAction(AccountAction.OnSignOutClick) },
                    enabled = canAct,
                    modifier = Modifier.testTag(ACCOUNT_SIGN_OUT_TAG),
                )
                SettingsEntry(
                    icon = Lucide.Trash2,
                    title = stringResource(Res.string.account_delete),
                    line = stringResource(Res.string.account_delete_line),
                    onClick = { onAction(AccountAction.OnDeleteAccountClick) },
                    enabled = canAct,
                    trailingIcon = Lucide.ExternalLink,
                    titleColor = MaterialTheme.colorScheme.error,
                    modifier = Modifier.testTag(ACCOUNT_DELETE_TAG),
                )
            }
        }
    }
}

@Preview
@Composable
private fun AccountPreview() {
    PlantaludumTheme {
        AccountScreen(
            state = AccountState(
                username = "instelce",
                email = "firstname.lastname@example.org",
                isEmailVerified = true,
                memberSince = 1_773_480_600_000,
            ),
            onAction = {},
        )
    }
}

@Preview(locale = "fr")
@Composable
private fun AccountFrenchPreview() = AccountPreview()

@Preview
@Composable
private fun AccountEmailNotVerifiedPreview() {
    PlantaludumTheme {
        AccountScreen(
            state = AccountState(username = "instelce", email = "firstname.lastname@example.org", isEmailVerified = false),
            onAction = {},
        )
    }
}
