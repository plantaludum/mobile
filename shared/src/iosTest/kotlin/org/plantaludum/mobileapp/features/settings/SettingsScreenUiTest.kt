package org.plantaludum.mobileapp.features.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.state.ToggleableState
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
import org.plantaludum.mobileapp.core.preferences.Appearance
import org.plantaludum.mobileapp.core.preferences.PlantNameDisplay
import org.plantaludum.mobileapp.core.ui.components.SIGN_OUT_CANCEL_TAG
import org.plantaludum.mobileapp.core.ui.components.SIGN_OUT_CONFIRM_TAG
import org.plantaludum.mobileapp.core.ui.components.SignOutDialog
import org.plantaludum.mobileapp.core.ui.theme.PlantaludumTheme
import org.plantaludum.mobileapp.features.settings.presentation.settings.AppearanceChoiceContent
import org.plantaludum.mobileapp.features.settings.presentation.settings.GuestChoiceContent
import org.plantaludum.mobileapp.features.settings.presentation.settings.PlantNamesChoiceContent
import org.plantaludum.mobileapp.features.settings.presentation.settings.SETTINGS_ABOUT_TAG
import org.plantaludum.mobileapp.features.settings.presentation.settings.SETTINGS_ACCOUNT_CARD_TAG
import org.plantaludum.mobileapp.features.settings.presentation.settings.SETTINGS_APPEARANCE_TAG
import org.plantaludum.mobileapp.features.settings.presentation.settings.SETTINGS_CREATE_ACCOUNT_TAG
import org.plantaludum.mobileapp.features.settings.presentation.settings.SETTINGS_CREDITS_TAG
import org.plantaludum.mobileapp.features.settings.presentation.settings.SETTINGS_FEEDBACK_TAG
import org.plantaludum.mobileapp.features.settings.presentation.settings.SETTINGS_LOG_IN_TAG
import org.plantaludum.mobileapp.features.settings.presentation.settings.SETTINGS_PLANT_NAMES_TAG
import org.plantaludum.mobileapp.features.settings.presentation.settings.SETTINGS_PRIVACY_TAG
import org.plantaludum.mobileapp.features.settings.presentation.settings.SETTINGS_SIGN_OUT_TAG
import org.plantaludum.mobileapp.features.settings.presentation.settings.SETTINGS_SUPPORT_TAG
import org.plantaludum.mobileapp.features.settings.presentation.settings.SETTINGS_USAGE_STATISTICS_TAG
import org.plantaludum.mobileapp.features.settings.presentation.settings.SettingsAccount
import org.plantaludum.mobileapp.features.settings.presentation.settings.SettingsAction
import org.plantaludum.mobileapp.features.settings.presentation.settings.SettingsScreen
import org.plantaludum.mobileapp.features.settings.presentation.settings.SettingsState
import org.plantaludum.mobileapp.features.settings.presentation.settings.settingsAppearanceTag
import org.plantaludum.mobileapp.features.settings.presentation.settings.settingsPlantNamesTag
import plantaludum.shared.generated.resources.Res
import plantaludum.shared.generated.resources.settings_about
import plantaludum.shared.generated.resources.settings_about_title
import plantaludum.shared.generated.resources.settings_account_line
import plantaludum.shared.generated.resources.settings_appearance
import plantaludum.shared.generated.resources.settings_appearance_dark
import plantaludum.shared.generated.resources.settings_appearance_light
import plantaludum.shared.generated.resources.settings_appearance_system
import plantaludum.shared.generated.resources.settings_cd_close
import plantaludum.shared.generated.resources.settings_create_account
import plantaludum.shared.generated.resources.settings_credits
import plantaludum.shared.generated.resources.settings_credits_line
import plantaludum.shared.generated.resources.settings_feedback
import plantaludum.shared.generated.resources.settings_feedback_line
import plantaludum.shared.generated.resources.settings_guest_line
import plantaludum.shared.generated.resources.settings_plant_names
import plantaludum.shared.generated.resources.settings_plant_names_both
import plantaludum.shared.generated.resources.settings_plant_names_both_line
import plantaludum.shared.generated.resources.settings_plant_names_common
import plantaludum.shared.generated.resources.settings_plant_names_common_line
import plantaludum.shared.generated.resources.settings_plant_names_scientific
import plantaludum.shared.generated.resources.settings_plant_names_scientific_line
import plantaludum.shared.generated.resources.settings_preferences_title
import plantaludum.shared.generated.resources.settings_usage_statistics
import plantaludum.shared.generated.resources.settings_usage_statistics_line
import plantaludum.shared.generated.resources.settings_guest_name
import plantaludum.shared.generated.resources.settings_log_in
import plantaludum.shared.generated.resources.settings_privacy
import plantaludum.shared.generated.resources.settings_privacy_line
import plantaludum.shared.generated.resources.settings_support
import plantaludum.shared.generated.resources.settings_support_line
import plantaludum.shared.generated.resources.settings_title
import plantaludum.shared.generated.resources.settings_version
import plantaludum.shared.generated.resources.sign_out
import plantaludum.shared.generated.resources.sign_out_dialog_cancel
import plantaludum.shared.generated.resources.sign_out_dialog_text
import plantaludum.shared.generated.resources.sign_out_dialog_title
import plantaludum.shared.generated.resources.sign_out_line
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** The texts of the screen in the language of the simulator, read in the composition under test. */
private class SettingsTexts {
    var title = ""
    var close = ""
    var accountLine = ""
    var guest = ""
    var guestLine = ""
    var createAccount = ""
    var logIn = ""
    var preferencesTitle = ""
    var appearance = ""
    var appearances = emptyMap<Appearance, String>()
    var plantNames = ""
    var plantNamesLabels = emptyMap<PlantNameDisplay, String>()
    var plantNamesLines = emptyMap<PlantNameDisplay, String>()
    var usageStatistics = ""
    var usageStatisticsLine = ""
    var aboutTitle = ""
    var credits = ""
    var creditsLine = ""
    var privacy = ""
    var privacyLine = ""
    var support = ""
    var supportLine = ""
    var feedback = ""
    var feedbackLine = ""
    var about = ""
    var version = ""
    var signOut = ""
    var signOutLine = ""
    var dialogTitle = ""
    var dialogText = ""
    var cancel = ""

    @Composable
    fun Read() {
        title = stringResource(Res.string.settings_title)
        close = stringResource(Res.string.settings_cd_close)
        accountLine = stringResource(Res.string.settings_account_line)
        guest = stringResource(Res.string.settings_guest_name)
        guestLine = stringResource(Res.string.settings_guest_line)
        createAccount = stringResource(Res.string.settings_create_account)
        logIn = stringResource(Res.string.settings_log_in)
        aboutTitle = stringResource(Res.string.settings_about_title)
        credits = stringResource(Res.string.settings_credits)
        creditsLine = stringResource(Res.string.settings_credits_line)
        privacy = stringResource(Res.string.settings_privacy)
        privacyLine = stringResource(Res.string.settings_privacy_line)
        support = stringResource(Res.string.settings_support)
        supportLine = stringResource(Res.string.settings_support_line)
        preferencesTitle = stringResource(Res.string.settings_preferences_title)
        appearance = stringResource(Res.string.settings_appearance)
        appearances = mapOf(
            Appearance.System to stringResource(Res.string.settings_appearance_system),
            Appearance.Light to stringResource(Res.string.settings_appearance_light),
            Appearance.Dark to stringResource(Res.string.settings_appearance_dark),
        )
        plantNames = stringResource(Res.string.settings_plant_names)
        plantNamesLabels = mapOf(
            PlantNameDisplay.BOTH to stringResource(Res.string.settings_plant_names_both),
            PlantNameDisplay.COMMON to stringResource(Res.string.settings_plant_names_common),
            PlantNameDisplay.SCIENTIFIC to stringResource(Res.string.settings_plant_names_scientific),
        )
        plantNamesLines = mapOf(
            PlantNameDisplay.BOTH to stringResource(Res.string.settings_plant_names_both_line),
            PlantNameDisplay.COMMON to stringResource(Res.string.settings_plant_names_common_line),
            PlantNameDisplay.SCIENTIFIC to stringResource(Res.string.settings_plant_names_scientific_line),
        )
        usageStatistics = stringResource(Res.string.settings_usage_statistics)
        usageStatisticsLine = stringResource(Res.string.settings_usage_statistics_line)
        feedback = stringResource(Res.string.settings_feedback)
        feedbackLine = stringResource(Res.string.settings_feedback_line)
        about = stringResource(Res.string.settings_about)
        version = stringResource(Res.string.settings_version, "1.2.0")
        signOut = stringResource(Res.string.sign_out)
        signOutLine = stringResource(Res.string.sign_out_line)
        dialogTitle = stringResource(Res.string.sign_out_dialog_title)
        dialogText = stringResource(Res.string.sign_out_dialog_text)
        cancel = stringResource(Res.string.sign_out_dialog_cancel)
    }
}

@OptIn(ExperimentalTestApi::class)
class SettingsScreenUiTest {

    private val guest = SettingsState(version = "1.2.0")
    private val account = SettingsState(account = SettingsAccount("instelce", "IN"), version = "1.2.0")

    private fun settingsTest(
        state: SettingsState,
        content: @Composable (onAction: (SettingsAction) -> Unit) -> Unit = { SettingsScreen(state, onAction = it) },
        check: ComposeUiTest.(texts: SettingsTexts, actions: List<SettingsAction>) -> Unit,
    ) = runComposeUiTest {
        val texts = SettingsTexts()
        val actions = mutableListOf<SettingsAction>()
        setContent {
            texts.Read()
            PlantaludumTheme { content { actions += it } }
        }
        check(texts, actions)
    }

    private fun SemanticsNodeInteraction.spoken(): List<String> = fetchSemanticsNode().config.let { config ->
        config.getOrNull(SemanticsProperties.Text).orEmpty().map { it.text } + config.getOrNull(SemanticsProperties.ContentDescription).orEmpty()
    }

    private fun SemanticsNodeInteraction.has(key: androidx.compose.ui.semantics.SemanticsPropertyKey<*>) = key in fetchSemanticsNode().config

    @Test
    fun theScreenIsTitledAndItsCloseControlIsLabelled() = settingsTest(account) { texts, actions ->
        onNodeWithText(texts.title).assertIsDisplayed()

        onNodeWithContentDescription(texts.close).assertHasClickAction().performClick()
        assertEquals(listOf<SettingsAction>(SettingsAction.OnCloseClick), actions)
    }

    @Test
    fun theCardOfAnAccountReadsTheUsernameAndItsLineAndSkipsTheAvatar() = settingsTest(account) { texts, actions ->
        val card = onNodeWithTag(SETTINGS_ACCOUNT_CARD_TAG).assertIsEnabled().assertHasClickAction()
        assertEquals(listOf("instelce", texts.accountLine), card.spoken())
        // The initials of the avatar are decorative.
        onNodeWithText("IN").assertDoesNotExist()

        card.performClick()
        assertEquals(listOf<SettingsAction>(SettingsAction.OnAccountClick), actions)
    }

    @Test
    fun theCardOfAGuestReadsGuestAndItsLineAndOpensTheChoice() = settingsTest(guest) { texts, actions ->
        val card = onNodeWithTag(SETTINGS_ACCOUNT_CARD_TAG).assertHasClickAction()
        assertEquals(listOf(texts.guest, texts.guestLine), card.spoken())

        card.performClick()
        assertEquals(listOf<SettingsAction>(SettingsAction.OnGuestCardClick), actions)
    }

    @Test
    fun thePreferencesGroupIsAHeadingBetweenTheAccountCardAndTheAboutGroupForGuestsAndAccounts() {
        listOf(guest, account).forEach { state ->
            settingsTest(state) { texts, _ ->
                val title = onNodeWithText(texts.preferencesTitle).performScrollTo()
                assertTrue(title.has(SemanticsProperties.Heading))
                val tops = listOf(
                    onNodeWithTag(SETTINGS_ACCOUNT_CARD_TAG),
                    title,
                    onNodeWithTag(SETTINGS_APPEARANCE_TAG),
                    onNodeWithTag(SETTINGS_PLANT_NAMES_TAG),
                    onNodeWithTag(SETTINGS_USAGE_STATISTICS_TAG),
                    onNodeWithTag(SETTINGS_CREDITS_TAG),
                ).map { it.fetchSemanticsNode().positionInRoot.y }
                assertEquals(tops.sorted(), tops)
                assertEquals(tops.size, tops.toSet().size)
            }
        }
    }

    @Test
    fun theAppearanceEntryIsReadWithTheAppearanceChosenAsAButtonForGuestsAndAccounts() {
        listOf(guest, account).forEach { state ->
            Appearance.entries.forEach { appearance ->
                settingsTest(state.copy(appearance = appearance)) { texts, actions ->
                    val entry = onNodeWithTag(SETTINGS_APPEARANCE_TAG).performScrollTo().assertIsEnabled().assertHasClickAction()
                    assertEquals(listOf(texts.appearance, texts.appearances.getValue(appearance)), entry.spoken())
                    assertEquals(Role.Button, entry.fetchSemanticsNode().config.getOrNull(SemanticsProperties.Role))

                    entry.performClick()
                    assertEquals(listOf<SettingsAction>(SettingsAction.OnAppearanceClick), actions)
                }
            }
        }
    }

    @Test
    fun theChoiceOfTheAppearanceOffersThreeRadioButtonsInOrderWithTheCurrentOneSelected() = settingsTest(
        guest,
        content = { AppearanceChoiceContent(selected = Appearance.Light, onAction = it) },
    ) { texts, actions ->
        val order = listOf(Appearance.System, Appearance.Light, Appearance.Dark)
        val options = order.map { onNodeWithTag(settingsAppearanceTag(it)).assertIsDisplayed().assertHasClickAction() }

        assertEquals(order.map { listOf(texts.appearances.getValue(it)) }, options.map { it.spoken() })
        val configs = options.map { it.fetchSemanticsNode().config }
        assertEquals(List(3) { Role.RadioButton }, configs.map { it.getOrNull(SemanticsProperties.Role) })
        assertEquals(listOf(false, true, false), configs.map { it.getOrNull(SemanticsProperties.Selected) })
        val tops = options.map { it.fetchSemanticsNode().positionInRoot.y }
        assertEquals(tops.sorted(), tops)
        assertTrue(onNodeWithText(texts.appearance).has(SemanticsProperties.Heading))

        options.forEach { it.performClick() }
        assertEquals(order.map { SettingsAction.OnAppearanceSelect(it) }, actions)
    }

    @Test
    fun aTapOnTheAppearanceEntryShowsTheChoiceAndASelectionShowsTheNewLine() {
        var state by mutableStateOf(guest.copy(appearance = Appearance.System))
        settingsTest(guest, content = { onAction ->
            SettingsScreen(state, onAction = { action ->
                onAction(action)
                if (action == SettingsAction.OnAppearanceClick) state = state.copy(isAppearanceChoiceOpen = true)
            })
            if (state.isAppearanceChoiceOpen) {
                AppearanceChoiceContent(selected = state.appearance, onAction = { action ->
                    onAction(action)
                    if (action is SettingsAction.OnAppearanceSelect) state = state.copy(appearance = action.appearance, isAppearanceChoiceOpen = false)
                })
            }
        }) { texts, actions ->
            onNodeWithTag(settingsAppearanceTag(Appearance.Dark)).assertDoesNotExist()
            onNodeWithTag(SETTINGS_APPEARANCE_TAG).performScrollTo().performClick()
            onNodeWithTag(settingsAppearanceTag(Appearance.Dark)).performClick()

            onNodeWithTag(settingsAppearanceTag(Appearance.Dark)).assertDoesNotExist()
            assertEquals(listOf(texts.appearance, texts.appearances.getValue(Appearance.Dark)), onNodeWithTag(SETTINGS_APPEARANCE_TAG).spoken())
            assertEquals(listOf(SettingsAction.OnAppearanceClick, SettingsAction.OnAppearanceSelect(Appearance.Dark)), actions)
        }
    }

    @Test
    fun theSpeciesNamesEntryIsReadWithTheCurrentChoiceAsAButtonForGuestsAndAccounts() {
        listOf(guest, account).forEach { state ->
            PlantNameDisplay.entries.forEach { display ->
                settingsTest(state.copy(plantNameDisplay = display)) { texts, actions ->
                    val entry = onNodeWithTag(SETTINGS_PLANT_NAMES_TAG).performScrollTo().assertIsEnabled().assertHasClickAction()
                    assertEquals(listOf(texts.plantNames, texts.plantNamesLabels.getValue(display)), entry.spoken())
                    assertEquals(Role.Button, entry.fetchSemanticsNode().config.getOrNull(SemanticsProperties.Role))
                    assertFalse(entry.has(SemanticsProperties.Disabled))

                    entry.performClick()
                    assertEquals(listOf<SettingsAction>(SettingsAction.OnPlantNamesClick), actions)
                }
            }
        }
    }

    @Test
    fun theSpeciesNamesEntryReadsBothUntilAChoiceIsMadeInFrenchOrInEnglish() = settingsTest(guest) { texts, _ ->
        val spoken = onNodeWithTag(SETTINGS_PLANT_NAMES_TAG).performScrollTo().spoken()
        assertTrue(spoken == listOf("Species names", "Both") || spoken == listOf("Noms des espèces", "Les deux"), "$spoken")
        assertEquals(listOf(texts.plantNames, texts.plantNamesLabels.getValue(PlantNameDisplay.BOTH)), spoken)
    }

    @Test
    fun theChoiceOfTheSpeciesNamesOffersThreeRadioButtonsInOrderEachWithItsLineAndTheCurrentOneSelected() {
        val order = listOf(PlantNameDisplay.BOTH, PlantNameDisplay.COMMON, PlantNameDisplay.SCIENTIFIC)
        order.forEachIndexed { current, selected ->
            settingsTest(guest, content = { PlantNamesChoiceContent(selected = selected, onAction = it) }) { texts, actions ->
                val options = order.map { onNodeWithTag(settingsPlantNamesTag(it)).assertIsDisplayed().assertHasClickAction() }

                // A screen reader reads the title of an option, then its line, whichever option is the current one.
                assertEquals(
                    order.map { listOf(texts.plantNamesLabels.getValue(it), texts.plantNamesLines.getValue(it)) },
                    options.map { it.spoken() },
                )
                val configs = options.map { it.fetchSemanticsNode().config }
                assertEquals(List(3) { Role.RadioButton }, configs.map { it.getOrNull(SemanticsProperties.Role) })
                assertEquals(List(3) { it == current }, configs.map { it.getOrNull(SemanticsProperties.Selected) })
                val tops = options.map { it.fetchSemanticsNode().positionInRoot.y }
                assertEquals(tops.sorted(), tops)
                assertTrue(onNodeWithText(texts.plantNames).has(SemanticsProperties.Heading))

                options.forEach { it.performClick() }
                assertEquals(order.map { SettingsAction.OnPlantNamesChange(it) }, actions)
            }
        }
    }

    @Test
    fun theLinesOfTheChoiceOfTheSpeciesNamesReadAsTheSpecSaysInFrenchOrInEnglish() = settingsTest(
        guest,
        content = { PlantNamesChoiceContent(selected = PlantNameDisplay.BOTH, onAction = it) },
    ) { texts, _ ->
        val lines = PlantNameDisplay.entries.map { texts.plantNamesLines.getValue(it) }
        assertTrue(
            lines == listOf(
                "Common name and scientific name",
                "The scientific name is shown when a species has no common name",
                "Scientific name only",
            ) || lines == listOf(
                "Nom commun et nom scientifique",
                "Le nom scientifique est affiché quand une espèce n’a pas de nom commun",
                "Nom scientifique uniquement",
            ),
            "$lines",
        )
    }

    @Test
    fun aTapOnTheSpeciesNamesEntryShowsTheChoiceAndAChangeShowsTheNewLine() {
        var state by mutableStateOf(guest)
        settingsTest(guest, content = { onAction ->
            SettingsScreen(state, onAction = { action ->
                onAction(action)
                if (action == SettingsAction.OnPlantNamesClick) state = state.copy(isPlantNamesChoiceOpen = true)
            })
            if (state.isPlantNamesChoiceOpen) {
                PlantNamesChoiceContent(selected = state.plantNameDisplay, onAction = { action ->
                    onAction(action)
                    if (action is SettingsAction.OnPlantNamesChange) state = state.copy(plantNameDisplay = action.display, isPlantNamesChoiceOpen = false)
                })
            }
        }) { texts, actions ->
            onNodeWithTag(settingsPlantNamesTag(PlantNameDisplay.SCIENTIFIC)).assertDoesNotExist()
            onNodeWithTag(SETTINGS_PLANT_NAMES_TAG).performScrollTo().performClick()
            onNodeWithTag(settingsPlantNamesTag(PlantNameDisplay.SCIENTIFIC)).performClick()

            onNodeWithTag(settingsPlantNamesTag(PlantNameDisplay.SCIENTIFIC)).assertDoesNotExist()
            assertEquals(
                listOf(texts.plantNames, texts.plantNamesLabels.getValue(PlantNameDisplay.SCIENTIFIC)),
                onNodeWithTag(SETTINGS_PLANT_NAMES_TAG).spoken(),
            )
            assertEquals(listOf(SettingsAction.OnPlantNamesClick, SettingsAction.OnPlantNamesChange(PlantNameDisplay.SCIENTIFIC)), actions)
        }
    }

    @Test
    fun theUsageStatisticsEntryIsReadAsOneSwitchWithItsLineAndItsState() {
        settingsTest(guest) { texts, actions ->
            val entry = onNodeWithTag(SETTINGS_USAGE_STATISTICS_TAG).performScrollTo().assertIsEnabled()
            assertEquals(listOf(texts.usageStatistics, texts.usageStatisticsLine), entry.spoken())
            val config = entry.fetchSemanticsNode().config
            assertEquals(Role.Switch, config.getOrNull(SemanticsProperties.Role))
            assertEquals(ToggleableState.Off, config.getOrNull(SemanticsProperties.ToggleableState))

            entry.performClick()
            assertEquals(listOf<SettingsAction>(SettingsAction.OnUsageStatisticsChange(true)), actions)
        }
        settingsTest(account.copy(usageStatistics = true)) { _, actions ->
            val entry = onNodeWithTag(SETTINGS_USAGE_STATISTICS_TAG).performScrollTo()
            assertEquals(ToggleableState.On, entry.fetchSemanticsNode().config.getOrNull(SemanticsProperties.ToggleableState))

            entry.performClick()
            assertEquals(listOf<SettingsAction>(SettingsAction.OnUsageStatisticsChange(false)), actions)
        }
    }

    @Test
    fun theAboutGroupIsAHeadingFollowedByItsFiveEntriesInOrder() = settingsTest(guest) { texts, _ ->
        // "About" is both the title of the group and its last entry: the tags tell them apart.
        assertTrue(onNodeWithTag(SETTINGS_ABOUT_TAG).performScrollTo().spoken() == listOf(texts.about, texts.version))
        val tops = listOf(SETTINGS_CREDITS_TAG, SETTINGS_PRIVACY_TAG, SETTINGS_SUPPORT_TAG, SETTINGS_FEEDBACK_TAG, SETTINGS_ABOUT_TAG)
            .map { onNodeWithTag(it).fetchSemanticsNode().positionInRoot.y }
        assertEquals(tops.sorted(), tops)
        assertTrue(texts.aboutTitle.isNotEmpty())
    }

    @Test
    fun anEntryThatIsNotAvailableIsReadWithItsLineAnnouncedAsUnavailableAndOpensNothing() = settingsTest(account) { texts, actions ->
        listOf(
            SETTINGS_PRIVACY_TAG to listOf(texts.privacy, texts.privacyLine),
            SETTINGS_SUPPORT_TAG to listOf(texts.support, texts.supportLine),
        ).forEach { (tag, spoken) ->
            val entry = onNodeWithTag(tag).performScrollTo().assertIsNotEnabled()
            assertEquals(spoken, entry.spoken(), tag)
            assertTrue(entry.has(SemanticsProperties.Disabled), tag)
            entry.performClick()
        }
        assertEquals(emptyList(), actions)
    }

    @Test
    fun theCreditsEntryIsReadWithItsNewLineAsAButtonThatCanBeUsedForGuestsAndAccounts() {
        listOf(guest, account).forEach { state ->
            settingsTest(state) { texts, actions ->
                val entry = onNodeWithTag(SETTINGS_CREDITS_TAG).performScrollTo().assertIsEnabled().assertHasClickAction()
                assertEquals(listOf(texts.credits, texts.creditsLine), entry.spoken())
                assertTrue(
                    texts.creditsLine == "Photos, libraries and acknowledgements" || texts.creditsLine == "Photos, bibliothèques et remerciements",
                    texts.creditsLine,
                )
                assertEquals(Role.Button, entry.fetchSemanticsNode().config.getOrNull(SemanticsProperties.Role))
                assertFalse(entry.has(SemanticsProperties.Disabled))

                entry.performClick()
                assertEquals(listOf<SettingsAction>(SettingsAction.OnCreditsClick), actions)
            }
        }
    }

    @Test
    fun theFeedbackEntryIsReadWithItsLineAsAButtonThatCanBeUsedForGuestsAndAccounts() {
        listOf(guest, account).forEach { state ->
            settingsTest(state) { texts, actions ->
                val entry = onNodeWithTag(SETTINGS_FEEDBACK_TAG).performScrollTo().assertIsEnabled().assertHasClickAction()
                assertEquals(listOf(texts.feedback, texts.feedbackLine), entry.spoken())
                assertEquals(Role.Button, entry.fetchSemanticsNode().config.getOrNull(SemanticsProperties.Role))
                assertFalse(entry.has(SemanticsProperties.Disabled))

                entry.performClick()
                assertEquals(listOf<SettingsAction>(SettingsAction.OnFeedbackClick), actions)
            }
        }
    }

    @Test
    fun theAboutEntryShowsTheVersionAndCannotBeTapped() = settingsTest(account) { texts, actions ->
        val about = onNodeWithTag(SETTINGS_ABOUT_TAG).performScrollTo()
        assertEquals(listOf(texts.about, texts.version), about.spoken())
        assertFalse(about.has(SemanticsActions.OnClick))
        // It is information, not a control that is switched off.
        assertFalse(about.has(SemanticsProperties.Disabled))

        about.performClick()
        assertEquals(emptyList(), actions)
    }

    @Test
    fun signOutIsShownToAnAccountOnlyWithItsLine() {
        settingsTest(account) { texts, actions ->
            val signOut = onNodeWithTag(SETTINGS_SIGN_OUT_TAG).performScrollTo().assertIsEnabled().assertHasClickAction()
            assertEquals(listOf(texts.signOut, texts.signOutLine), signOut.spoken())
            assertEquals(Role.Button, signOut.fetchSemanticsNode().config.getOrNull(SemanticsProperties.Role))

            signOut.performClick()
            assertEquals(listOf<SettingsAction>(SettingsAction.OnSignOutClick), actions)
        }
        settingsTest(guest) { texts, _ ->
            onNodeWithTag(SETTINGS_SIGN_OUT_TAG).assertDoesNotExist()
            onNodeWithText(texts.signOut).assertDoesNotExist()
        }
    }

    @Test
    fun signOutCannotBeTappedAgainWhileItRuns() = settingsTest(account.copy(isSigningOut = true)) { _, _ ->
        onNodeWithTag(SETTINGS_SIGN_OUT_TAG).performScrollTo().assertIsNotEnabled()
        onNodeWithTag(SETTINGS_ACCOUNT_CARD_TAG).assertIsNotEnabled()
    }

    @Test
    fun theChoiceOfAGuestOffersToCreateAnAccountOrToLogIn() = settingsTest(guest, content = { GuestChoiceContent(onAction = it) }) { texts, actions ->
        listOf(SETTINGS_CREATE_ACCOUNT_TAG to texts.createAccount, SETTINGS_LOG_IN_TAG to texts.logIn).forEach { (tag, label) ->
            val choice = onNodeWithTag(tag).assertHasClickAction()
            assertEquals(listOf(label), choice.spoken())
            assertEquals(Role.Button, choice.fetchSemanticsNode().config.getOrNull(SemanticsProperties.Role))
            choice.performClick()
        }
        assertEquals(listOf(SettingsAction.OnCreateAccountClick, SettingsAction.OnLogInClick), actions)
    }

    @Test
    fun theSignOutDialogSaysWhatIsErasedAndOffersCancelAndSignOut() {
        var cancelled = 0
        var confirmed = 0
        settingsTest(account, content = { SignOutDialog(onCancel = { cancelled++ }, onConfirm = { confirmed++ }) }) { texts, _ ->
            onNodeWithText(texts.dialogTitle).assertIsDisplayed()
            onNodeWithText(texts.dialogText).assertIsDisplayed()
            assertEquals(listOf(texts.cancel), onNodeWithTag(SIGN_OUT_CANCEL_TAG).spoken())
            assertEquals(listOf(texts.signOut), onNodeWithTag(SIGN_OUT_CONFIRM_TAG).spoken())

            onNodeWithTag(SIGN_OUT_CANCEL_TAG).performClick()
            onNodeWithTag(SIGN_OUT_CONFIRM_TAG).performClick()
        }
        assertEquals(1 to 1, cancelled to confirmed)
    }

    @Test
    fun theHeadingsAreThePreferencesGroupThenTheAboutGroup() = settingsTest(account) { texts, _ ->
        val headings = onAllNodes(androidx.compose.ui.test.SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading))
            .fetchSemanticsNodes()
            .map { node -> node.config.getOrNull(SemanticsProperties.Text).orEmpty().joinToString { it.text } }
        // The title of the top bar is a heading of the screen too on some versions of the toolkit.
        assertEquals(listOf(texts.preferencesTitle, texts.aboutTitle), headings - texts.title)
    }
}
