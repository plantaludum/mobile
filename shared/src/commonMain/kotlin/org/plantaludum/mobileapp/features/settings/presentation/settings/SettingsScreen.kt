package org.plantaludum.mobileapp.features.settings.presentation.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.composables.icons.lucide.ChartColumn
import com.composables.icons.lucide.ChevronRight
import com.composables.icons.lucide.FileText
import com.composables.icons.lucide.Heart
import com.composables.icons.lucide.Info
import com.composables.icons.lucide.Leaf
import com.composables.icons.lucide.LogIn
import com.composables.icons.lucide.LogOut
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.MessageSquare
import com.composables.icons.lucide.Palette
import com.composables.icons.lucide.Shield
import com.composables.icons.lucide.User
import com.composables.icons.lucide.UserPlus
import com.composables.icons.lucide.X
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.plantaludum.mobileapp.core.preferences.Appearance
import org.plantaludum.mobileapp.core.preferences.PlantNameDisplay
import org.plantaludum.mobileapp.core.ui.components.Avatar
import org.plantaludum.mobileapp.core.ui.components.SignOutDialog
import org.plantaludum.mobileapp.core.ui.theme.PlantaludumTheme
import org.plantaludum.mobileapp.features.settings.presentation.components.SettingsChoiceContent
import org.plantaludum.mobileapp.features.settings.presentation.components.SettingsChoiceOption
import org.plantaludum.mobileapp.features.settings.presentation.components.SettingsChoiceSheet
import org.plantaludum.mobileapp.features.settings.presentation.components.SettingsEntry
import org.plantaludum.mobileapp.features.settings.presentation.components.SettingsGroup
import org.plantaludum.mobileapp.features.settings.presentation.components.SettingsGroupShape
import org.plantaludum.mobileapp.features.settings.presentation.components.SettingsGroupTitle
import org.plantaludum.mobileapp.features.settings.presentation.components.SettingsSwitchEntry
import plantaludum.shared.generated.resources.Res
import plantaludum.shared.generated.resources.settings_about
import plantaludum.shared.generated.resources.settings_about_title
import plantaludum.shared.generated.resources.settings_account_line
import plantaludum.shared.generated.resources.settings_appearance
import plantaludum.shared.generated.resources.settings_appearance_choice_title
import plantaludum.shared.generated.resources.settings_appearance_dark
import plantaludum.shared.generated.resources.settings_appearance_light
import plantaludum.shared.generated.resources.settings_appearance_system
import plantaludum.shared.generated.resources.settings_cd_close
import plantaludum.shared.generated.resources.settings_create_account
import plantaludum.shared.generated.resources.settings_credits
import plantaludum.shared.generated.resources.settings_credits_line
import plantaludum.shared.generated.resources.settings_guest_line
import plantaludum.shared.generated.resources.settings_feedback
import plantaludum.shared.generated.resources.settings_feedback_line
import plantaludum.shared.generated.resources.settings_guest_name
import plantaludum.shared.generated.resources.settings_log_in
import plantaludum.shared.generated.resources.settings_plant_names
import plantaludum.shared.generated.resources.settings_plant_names_both
import plantaludum.shared.generated.resources.settings_plant_names_both_line
import plantaludum.shared.generated.resources.settings_plant_names_common
import plantaludum.shared.generated.resources.settings_plant_names_common_line
import plantaludum.shared.generated.resources.settings_plant_names_scientific
import plantaludum.shared.generated.resources.settings_plant_names_scientific_line
import plantaludum.shared.generated.resources.settings_preferences_title
import plantaludum.shared.generated.resources.settings_privacy
import plantaludum.shared.generated.resources.settings_privacy_line
import plantaludum.shared.generated.resources.settings_support
import plantaludum.shared.generated.resources.settings_support_line
import plantaludum.shared.generated.resources.settings_title
import plantaludum.shared.generated.resources.settings_usage_statistics
import plantaludum.shared.generated.resources.settings_usage_statistics_line
import plantaludum.shared.generated.resources.settings_version
import plantaludum.shared.generated.resources.sign_out
import plantaludum.shared.generated.resources.sign_out_line

internal const val SETTINGS_ACCOUNT_CARD_TAG = "settings-account-card"
internal const val SETTINGS_CREDITS_TAG = "settings-credits"
internal const val SETTINGS_PRIVACY_TAG = "settings-privacy"
internal const val SETTINGS_SUPPORT_TAG = "settings-support"
internal const val SETTINGS_FEEDBACK_TAG = "settings-feedback"
internal const val SETTINGS_ABOUT_TAG = "settings-about"
internal const val SETTINGS_APPEARANCE_TAG = "settings-appearance"
internal const val SETTINGS_PLANT_NAMES_TAG = "settings-plant-names"
internal const val SETTINGS_USAGE_STATISTICS_TAG = "settings-usage-statistics"
internal const val SETTINGS_SIGN_OUT_TAG = "settings-sign-out"
internal const val SETTINGS_CREATE_ACCOUNT_TAG = "settings-create-account"
internal const val SETTINGS_LOG_IN_TAG = "settings-log-in"

/** Tag of the option of [appearance] in the choice of the appearance. */
internal fun settingsAppearanceTag(appearance: Appearance) = "settings-appearance-${appearance.name}"

/** Tag of the option of [display] in the choice of the species names. */
internal fun settingsPlantNamesTag(display: PlantNameDisplay) = "settings-plant-names-${display.name}"

/**
 * Settings of a guest or of a signed-in user. [onSignedIn] is called once a sign-in or a sign-up
 * started from the settings of a guest opened a session: the caller then rebuilds the main area.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreenRoot(
    contentPadding: PaddingValues = PaddingValues(),
    onClose: () -> Unit = {},
    onOpenAccount: () -> Unit = {},
    onOpenFeedback: () -> Unit = {},
    onOpenCredits: () -> Unit = {},
    onSignedIn: () -> Unit = {},
    viewModel: SettingsViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val currentOnSignedIn by rememberUpdatedState(onSignedIn)
    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                SettingsEvent.SignedIn -> currentOnSignedIn()
            }
        }
    }
    SettingsScreen(
        state = state,
        onAction = { action ->
            when (action) {
                SettingsAction.OnCloseClick -> onClose()
                SettingsAction.OnAccountClick -> onOpenAccount()
                SettingsAction.OnFeedbackClick -> onOpenFeedback()
                SettingsAction.OnCreditsClick -> onOpenCredits()
                else -> viewModel.onAction(action)
            }
        },
        contentPadding = contentPadding,
    )
    if (state.isGuestChoiceOpen) {
        ModalBottomSheet(
            onDismissRequest = { viewModel.onAction(SettingsAction.OnGuestChoiceDismiss) },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ) {
            GuestChoiceContent(onAction = viewModel::onAction)
        }
    }
    if (state.isAppearanceChoiceOpen) {
        SettingsChoiceSheet(
            title = stringResource(Res.string.settings_appearance_choice_title),
            options = appearanceOptions(),
            selected = state.appearance,
            onSelect = { viewModel.onAction(SettingsAction.OnAppearanceSelect(it)) },
            onDismiss = { viewModel.onAction(SettingsAction.OnAppearanceDismiss) },
        )
    }
    if (state.isPlantNamesChoiceOpen) {
        SettingsChoiceSheet(
            title = stringResource(Res.string.settings_plant_names),
            options = plantNamesOptions(),
            selected = state.plantNameDisplay,
            onSelect = { viewModel.onAction(SettingsAction.OnPlantNamesChange(it)) },
            onDismiss = { viewModel.onAction(SettingsAction.OnPlantNamesDismiss) },
        )
    }
    if (state.isSignOutDialogOpen) {
        SignOutDialog(
            onCancel = { viewModel.onAction(SettingsAction.OnSignOutDismiss) },
            onConfirm = { viewModel.onAction(SettingsAction.OnSignOutConfirm) },
        )
    }
}

/**
 * Settings screen (Figma `1220:6983` for an account, `1220:7278` for a guest). The "Preferences"
 * group is the same for a guest and for an account.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    state: SettingsState,
    onAction: (SettingsAction) -> Unit,
    contentPadding: PaddingValues = PaddingValues(),
) {
    Scaffold(
        modifier = Modifier.fillMaxSize().padding(contentPadding),
        containerColor = MaterialTheme.colorScheme.surface,
        // The shell reserves the bottom inset through contentPadding; the top bar handles the top one.
        contentWindowInsets = WindowInsets(0),
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(stringResource(Res.string.settings_title)) },
                actions = {
                    IconButton(onClick = { onAction(SettingsAction.OnCloseClick) }) {
                        Icon(Lucide.X, contentDescription = stringResource(Res.string.settings_cd_close))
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
            AccountCard(state, onAction)
            Column {
                SettingsGroupTitle(stringResource(Res.string.settings_preferences_title))
                SettingsGroup {
                    SettingsEntry(
                        icon = Lucide.Palette,
                        title = stringResource(Res.string.settings_appearance),
                        line = stringResource(state.appearance.label),
                        onClick = { onAction(SettingsAction.OnAppearanceClick) },
                        trailingIcon = Lucide.ChevronRight,
                        modifier = Modifier.testTag(SETTINGS_APPEARANCE_TAG),
                    )
                    SettingsEntry(
                        icon = Lucide.Leaf,
                        title = stringResource(Res.string.settings_plant_names),
                        line = stringResource(state.plantNameDisplay.label),
                        onClick = { onAction(SettingsAction.OnPlantNamesClick) },
                        trailingIcon = Lucide.ChevronRight,
                        modifier = Modifier.testTag(SETTINGS_PLANT_NAMES_TAG),
                    )
                    SettingsSwitchEntry(
                        icon = Lucide.ChartColumn,
                        title = stringResource(Res.string.settings_usage_statistics),
                        line = stringResource(Res.string.settings_usage_statistics_line),
                        checked = state.usageStatistics,
                        onCheckedChange = { onAction(SettingsAction.OnUsageStatisticsChange(it)) },
                        modifier = Modifier.testTag(SETTINGS_USAGE_STATISTICS_TAG),
                    )
                }
            }
            Column {
                SettingsGroupTitle(stringResource(Res.string.settings_about_title))
                SettingsGroup {
                    SettingsEntry(
                        icon = Lucide.FileText,
                        title = stringResource(Res.string.settings_credits),
                        line = stringResource(Res.string.settings_credits_line),
                        onClick = { onAction(SettingsAction.OnCreditsClick) },
                        trailingIcon = Lucide.ChevronRight,
                        modifier = Modifier.testTag(SETTINGS_CREDITS_TAG),
                    )
                    // "Privacy" and "Support the project" have no screen yet. "About" opens nothing
                    // either.
                    SettingsEntry(
                        icon = Lucide.Shield,
                        title = stringResource(Res.string.settings_privacy),
                        line = stringResource(Res.string.settings_privacy_line),
                        onClick = {},
                        enabled = false,
                        modifier = Modifier.testTag(SETTINGS_PRIVACY_TAG),
                    )
                    SettingsEntry(
                        icon = Lucide.Heart,
                        title = stringResource(Res.string.settings_support),
                        line = stringResource(Res.string.settings_support_line),
                        onClick = {},
                        enabled = false,
                        modifier = Modifier.testTag(SETTINGS_SUPPORT_TAG),
                    )
                    SettingsEntry(
                        icon = Lucide.MessageSquare,
                        title = stringResource(Res.string.settings_feedback),
                        line = stringResource(Res.string.settings_feedback_line),
                        onClick = { onAction(SettingsAction.OnFeedbackClick) },
                        trailingIcon = Lucide.ChevronRight,
                        modifier = Modifier.testTag(SETTINGS_FEEDBACK_TAG),
                    )
                    SettingsEntry(
                        icon = Lucide.Info,
                        title = stringResource(Res.string.settings_about),
                        line = stringResource(Res.string.settings_version, state.version),
                        modifier = Modifier.testTag(SETTINGS_ABOUT_TAG),
                    )
                }
            }
            if (state.account != null) {
                SettingsGroup {
                    SettingsEntry(
                        icon = Lucide.LogOut,
                        title = stringResource(Res.string.sign_out),
                        line = stringResource(Res.string.sign_out_line),
                        onClick = { onAction(SettingsAction.OnSignOutClick) },
                        enabled = !state.isSigningOut,
                        modifier = Modifier.testTag(SETTINGS_SIGN_OUT_TAG),
                    )
                }
            }
        }
    }
}

/** The way to the account: the Account screen for a signed-in user, the choice for a guest. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun AccountCard(state: SettingsState, onAction: (SettingsAction) -> Unit) {
    val account = state.account
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clip(SettingsGroupShape)
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .clickable(
                enabled = !state.isAuthenticating && !state.isSigningOut,
                role = Role.Button,
                onClick = { onAction(if (account != null) SettingsAction.OnAccountClick else SettingsAction.OnGuestCardClick) },
            )
            .testTag(SETTINGS_ACCOUNT_CARD_TAG)
            .padding(16.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // The name next to the avatar says whose account it is, so a screen reader skips the avatar.
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(MaterialShapes.Cookie12Sided.toShape())
                .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                .clearAndSetSemantics { },
            contentAlignment = Alignment.Center,
        ) {
            if (account != null) {
                Avatar(url = account.avatarUrl, modifier = Modifier.matchParentSize()) {
                    Text(account.initials, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            } else {
                Icon(Lucide.User, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(24.dp))
            }
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = account?.username ?: stringResource(Res.string.settings_guest_name),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = stringResource(if (account != null) Res.string.settings_account_line else Res.string.settings_guest_line),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Icon(Lucide.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(20.dp))
    }
}

/** The choice of a guest who taps the account card. Each entry opens a page of the authentication server. */
@Composable
internal fun GuestChoiceContent(onAction: (SettingsAction) -> Unit, modifier: Modifier = Modifier) {
    Column(modifier = modifier.fillMaxWidth().navigationBarsPadding().padding(bottom = 16.dp)) {
        GuestChoice(Lucide.UserPlus, stringResource(Res.string.settings_create_account), SETTINGS_CREATE_ACCOUNT_TAG) {
            onAction(SettingsAction.OnCreateAccountClick)
        }
        GuestChoice(Lucide.LogIn, stringResource(Res.string.settings_log_in), SETTINGS_LOG_IN_TAG) {
            onAction(SettingsAction.OnLogInClick)
        }
    }
}

@Composable
private fun GuestChoice(icon: ImageVector, label: String, tag: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .testTag(tag)
            .padding(horizontal = 24.dp, vertical = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(24.dp))
        Text(label, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
    }
}

private val Appearance.label: StringResource
    get() = when (this) {
        Appearance.System -> Res.string.settings_appearance_system
        Appearance.Light -> Res.string.settings_appearance_light
        Appearance.Dark -> Res.string.settings_appearance_dark
    }

@Composable
private fun appearanceOptions(): List<SettingsChoiceOption<Appearance>> = Appearance.entries.map {
    SettingsChoiceOption(value = it, label = stringResource(it.label), tag = settingsAppearanceTag(it))
}

/** The choice between the appearances, in the order of the enum, with the current one selected. */
@Composable
internal fun AppearanceChoiceContent(selected: Appearance, onAction: (SettingsAction) -> Unit, modifier: Modifier = Modifier) {
    SettingsChoiceContent(
        title = stringResource(Res.string.settings_appearance_choice_title),
        options = appearanceOptions(),
        selected = selected,
        onSelect = { onAction(SettingsAction.OnAppearanceSelect(it)) },
        modifier = modifier,
    )
}

private val PlantNameDisplay.label: StringResource
    get() = when (this) {
        PlantNameDisplay.BOTH -> Res.string.settings_plant_names_both
        PlantNameDisplay.COMMON -> Res.string.settings_plant_names_common
        PlantNameDisplay.SCIENTIFIC -> Res.string.settings_plant_names_scientific
    }

private val PlantNameDisplay.line: StringResource
    get() = when (this) {
        PlantNameDisplay.BOTH -> Res.string.settings_plant_names_both_line
        PlantNameDisplay.COMMON -> Res.string.settings_plant_names_common_line
        PlantNameDisplay.SCIENTIFIC -> Res.string.settings_plant_names_scientific_line
    }

@Composable
private fun plantNamesOptions(): List<SettingsChoiceOption<PlantNameDisplay>> = PlantNameDisplay.entries.map {
    SettingsChoiceOption(value = it, label = stringResource(it.label), line = stringResource(it.line), tag = settingsPlantNamesTag(it))
}

/** The choice of the species names, in the order of the enum, with the current one selected. */
@Composable
internal fun PlantNamesChoiceContent(selected: PlantNameDisplay, onAction: (SettingsAction) -> Unit, modifier: Modifier = Modifier) {
    SettingsChoiceContent(
        title = stringResource(Res.string.settings_plant_names),
        options = plantNamesOptions(),
        selected = selected,
        onSelect = { onAction(SettingsAction.OnPlantNamesChange(it)) },
        modifier = modifier,
    )
}

@Preview
@Composable
private fun SettingsAccountPreview() {
    PlantaludumTheme {
        SettingsScreen(state = SettingsState(account = SettingsAccount("instelce", "I"), version = "1.0"), onAction = {})
    }
}

@Preview(locale = "fr")
@Composable
private fun SettingsAccountFrenchPreview() = SettingsAccountPreview()

@Preview
@Composable
private fun SettingsGuestPreview() {
    PlantaludumTheme { SettingsScreen(state = SettingsState(version = "1.0"), onAction = {}) }
}

@Preview
@Composable
private fun GuestChoicePreview() {
    PlantaludumTheme { GuestChoiceContent(onAction = {}) }
}

@Preview
@Composable
private fun SettingsLightThemePreview() {
    PlantaludumTheme(darkTheme = false) {
        SettingsScreen(state = SettingsState(version = "1.0", appearance = Appearance.Light), onAction = {})
    }
}

@Preview
@Composable
private fun SettingsDarkThemePreview() {
    PlantaludumTheme(darkTheme = true) {
        SettingsScreen(state = SettingsState(version = "1.0", appearance = Appearance.Dark), onAction = {})
    }
}

@Preview
@Composable
private fun AppearanceChoiceLightPreview() {
    PlantaludumTheme(darkTheme = false) {
        Surface(color = MaterialTheme.colorScheme.surfaceContainerLow) { AppearanceChoiceContent(Appearance.Light, onAction = {}) }
    }
}

@Preview
@Composable
private fun AppearanceChoiceDarkPreview() {
    PlantaludumTheme(darkTheme = true) {
        Surface(color = MaterialTheme.colorScheme.surfaceContainerLow) { AppearanceChoiceContent(Appearance.Dark, onAction = {}) }
    }
}

@Preview
@Composable
private fun PlantNamesChoicePreview() {
    PlantaludumTheme {
        Surface(color = MaterialTheme.colorScheme.surfaceContainerLow) { PlantNamesChoiceContent(PlantNameDisplay.COMMON, onAction = {}) }
    }
}

@Preview(locale = "fr")
@Composable
private fun PlantNamesChoiceFrenchPreview() = PlantNamesChoicePreview()
