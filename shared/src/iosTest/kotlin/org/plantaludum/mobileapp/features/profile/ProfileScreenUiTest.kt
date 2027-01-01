package org.plantaludum.mobileapp.features.profile

import androidx.compose.runtime.Composable
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.click
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.runComposeUiTest
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.plantaludum.mobileapp.core.i18n.LocaleFormatter
import org.plantaludum.mobileapp.core.i18n.RelativeDay
import org.plantaludum.mobileapp.core.ui.components.PHOTO_CREDITS_BUTTON_TAG
import org.plantaludum.mobileapp.core.ui.components.PHOTO_CREDITS_SHEET_TAG
import org.plantaludum.mobileapp.core.ui.theme.PlantaludumTheme
import org.plantaludum.mobileapp.features.`my-quizzes`.domain.MyQuiz
import org.plantaludum.mobileapp.features.`my-quizzes`.domain.MyQuizPhoto
import org.plantaludum.mobileapp.features.`my-quizzes`.domain.MyQuizzesPreview
import org.plantaludum.mobileapp.features.`my-quizzes`.domain.QuizVisibility
import org.plantaludum.mobileapp.features.profile.domain.GuestFigures
import org.plantaludum.mobileapp.features.profile.domain.MemberSince
import org.plantaludum.mobileapp.features.profile.presentation.AccountContent
import org.plantaludum.mobileapp.features.profile.presentation.AccountErrorKind
import org.plantaludum.mobileapp.features.profile.presentation.AccountFigures
import org.plantaludum.mobileapp.features.profile.presentation.ProfileAction
import org.plantaludum.mobileapp.features.profile.presentation.ProfileScreen
import org.plantaludum.mobileapp.features.profile.presentation.ProfileSection
import org.plantaludum.mobileapp.features.profile.presentation.ProfileState
import org.plantaludum.mobileapp.features.profile.presentation.components.PROFILE_CREATE_QUIZ_TAG
import org.plantaludum.mobileapp.features.profile.presentation.components.PROFILE_EXPLORE_TAG
import org.plantaludum.mobileapp.features.profile.presentation.components.PROFILE_GAME_HISTORY_LOADING_TAG
import org.plantaludum.mobileapp.features.profile.presentation.components.PROFILE_GAME_HISTORY_RETRY_TAG
import org.plantaludum.mobileapp.features.profile.presentation.components.PROFILE_GAME_HISTORY_TITLE_TAG
import org.plantaludum.mobileapp.features.profile.presentation.components.PROFILE_MY_QUIZZES_LOADING_TAG
import org.plantaludum.mobileapp.features.profile.presentation.components.PROFILE_MY_QUIZZES_RETRY_TAG
import org.plantaludum.mobileapp.features.profile.presentation.components.PROFILE_MY_QUIZZES_TITLE_TAG
import org.plantaludum.mobileapp.features.profile.presentation.components.profileQuizTag
import org.plantaludum.mobileapp.features.`quiz-play`.domain.GameLevel
import org.plantaludum.mobileapp.features.`quiz-play`.domain.GameSettings
import org.plantaludum.mobileapp.features.`quiz-play`.domain.PastGame
import org.plantaludum.mobileapp.features.`quiz-play`.domain.PlantPhoto
import org.plantaludum.mobileapp.features.`quiz-play`.presentation.history.components.pastGameTag
import org.plantaludum.mobileapp.features.profile.presentation.components.PROFILE_CREATE_ACCOUNT_TAG
import org.plantaludum.mobileapp.features.profile.presentation.components.PROFILE_FINISHED_GAMES_TAG
import org.plantaludum.mobileapp.features.profile.presentation.components.PROFILE_LOG_IN_TAG
import org.plantaludum.mobileapp.features.profile.presentation.components.PROFILE_EDIT_TAG
import org.plantaludum.mobileapp.features.profile.presentation.components.PROFILE_LOADING_TAG
import org.plantaludum.mobileapp.features.profile.presentation.components.PROFILE_RETRY_TAG
import org.plantaludum.mobileapp.features.profile.presentation.components.profileDayTag
import plantaludum.shared.generated.resources.Res
import plantaludum.shared.generated.resources.create_menu_quiz
import plantaludum.shared.generated.resources.games_day_today
import plantaludum.shared.generated.resources.games_day_yesterday
import plantaludum.shared.generated.resources.games_explore
import plantaludum.shared.generated.resources.history_cd_score
import plantaludum.shared.generated.resources.history_quiz_unavailable
import plantaludum.shared.generated.resources.my_quizzes_visibility_private
import plantaludum.shared.generated.resources.my_quizzes_visibility_public
import plantaludum.shared.generated.resources.play_level_expert
import plantaludum.shared.generated.resources.play_result_credits
import plantaludum.shared.generated.resources.play_summary_plants
import plantaludum.shared.generated.resources.profile_game_history
import plantaludum.shared.generated.resources.profile_game_history_empty
import plantaludum.shared.generated.resources.profile_game_history_error
import plantaludum.shared.generated.resources.profile_game_history_loading
import plantaludum.shared.generated.resources.profile_my_quizzes_count
import plantaludum.shared.generated.resources.profile_my_quizzes_empty
import plantaludum.shared.generated.resources.profile_my_quizzes_error
import plantaludum.shared.generated.resources.profile_my_quizzes_loading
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
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Instant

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
    var myQuizzesFour = ""
    var myQuizzesZero = ""
    var noQuiz = ""
    var createQuiz = ""
    var quizzesLoading = ""
    var quizzesError = ""
    var gameHistory = ""
    var noGamePlayed = ""
    var explore = ""
    var gamesLoading = ""
    var gamesError = ""
    var unavailable = ""
    var sevenPlants = ""
    var public = ""
    var private = ""
    var today = ""
    var yesterday = ""
    var expert = ""
    var sevenOutOfEight = ""
    var credits = ""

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
        myQuizzesFour = stringResource(Res.string.profile_my_quizzes_count, 4)
        myQuizzesZero = stringResource(Res.string.profile_my_quizzes_count, 0)
        noQuiz = stringResource(Res.string.profile_my_quizzes_empty)
        createQuiz = stringResource(Res.string.create_menu_quiz)
        quizzesLoading = stringResource(Res.string.profile_my_quizzes_loading)
        quizzesError = stringResource(Res.string.profile_my_quizzes_error)
        gameHistory = stringResource(Res.string.profile_game_history)
        noGamePlayed = stringResource(Res.string.profile_game_history_empty)
        explore = stringResource(Res.string.games_explore)
        gamesLoading = stringResource(Res.string.profile_game_history_loading)
        gamesError = stringResource(Res.string.profile_game_history_error)
        unavailable = stringResource(Res.string.history_quiz_unavailable)
        sevenPlants = pluralStringResource(Res.plurals.play_summary_plants, 7, 7)
        public = stringResource(Res.string.my_quizzes_visibility_public)
        private = stringResource(Res.string.my_quizzes_visibility_private)
        today = stringResource(Res.string.games_day_today)
        yesterday = stringResource(Res.string.games_day_yesterday)
        expert = stringResource(Res.string.play_level_expert)
        sevenOutOfEight = pluralStringResource(Res.plurals.history_cd_score, 7, 7, 8)
        credits = stringResource(Res.string.play_result_credits)
    }
}

/** Days chosen by the test through the end of a game: 0 today, 1 yesterday, else a date. */
private object ScriptedDays : LocaleFormatter {
    override fun countryName(isoCode: String): String? = null
    override fun formatDate(isoDate: String): String = isoDate
    override fun formatTime(isoTime: String): String? = null
    override fun monthYear(epochMillis: Long): String = ""
    override fun monthName(month: Int): String = ""
    override fun languageName(code: String): String? = null
    override fun relativeDay(epochMillis: Long, nowEpochMillis: Long): RelativeDay = when (epochMillis) {
        0L -> RelativeDay.Today
        1L -> RelativeDay.Yesterday
        else -> RelativeDay.Date("3 mars 2026")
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
            PlantaludumTheme { ProfileScreen(state, onAction = { actions += it }, formatter = ScriptedDays) }
        }
        check(texts, actions)
    }

    private fun SemanticsNodeInteraction.spoken(): List<String> = fetchSemanticsNode().config.let { config ->
        config.getOrNull(SemanticsProperties.Text).orEmpty().map { it.text } + config.getOrNull(SemanticsProperties.ContentDescription).orEmpty()
    }

    private fun SemanticsNodeInteraction.isHeading() = SemanticsProperties.Heading in fetchSemanticsNode().config

    @Test
    fun theGuestIsNamedAndTheScreenHasNoBackControl() = profileTest(guest) { texts, _ ->
        onNodeWithText(texts.guest).assertIsDisplayed()
        onNodeWithText(texts.device).assertIsDisplayed()

        onNodeWithContentDescription(texts.settings).assertHasClickAction()
        onNodeWithContentDescription(texts.back).assertDoesNotExist()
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
            onNodeWithText(texts.reserved).assertDoesNotExist()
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

    // ---- The two sections of an account ----

    private fun quiz(id: String, visibility: QuizVisibility = QuizVisibility.PUBLIC, hasPhoto: Boolean = true) = MyQuiz(
        id = id,
        name = "Quiz $id",
        plantCount = 7,
        photo = if (hasPhoto) MyQuizPhoto("https://example.org/$id.jpg", "Alex — CC_BY", "CC_BY") else null,
        visibility = visibility,
        updatedAt = null,
    )

    private fun game(id: String, day: Long, quizName: String? = "Quiz of $id") = PastGame(
        gameId = id,
        quizId = "quiz-$id",
        quizName = quizName,
        photo = quizName?.let { PlantPhoto(0, "https://example.org/$id.jpg", "Sam — CC_BY_NC", "CC_BY_NC") },
        endedAt = Instant.fromEpochMilliseconds(day),
        settings = GameSettings.Level(GameLevel.EXPERT),
        plantCount = 4,
        rightCount = 7,
        questionCount = 8,
    )

    private fun sections(
        myQuizzes: ProfileSection<MyQuizzesPreview> = ProfileSection.Loaded(MyQuizzesPreview(4, listOf(quiz("a"), quiz("b", QuizVisibility.PRIVATE, hasPhoto = false)))),
        lastGames: ProfileSection<List<PastGame>> = ProfileSection.Loaded(listOf(game("g1", 0), game("g2", 1, quizName = null))),
        content: AccountContent = AccountContent.Loaded(accountFigures),
    ) = account(content).copy(myQuizzes = myQuizzes, lastGames = lastGames)

    private fun SemanticsNodeInteraction.isButton() = fetchSemanticsNode().config.getOrNull(SemanticsProperties.Role) == Role.Button

    @Test
    fun theTitlesOfTheSectionsAreHeadingsAndButtonsThatOpenTheirScreens() = profileTest(sections()) { texts, actions ->
        val quizzes = onNodeWithTag(PROFILE_MY_QUIZZES_TITLE_TAG).performScrollTo().assertHasClickAction()
        assertEquals(listOf(texts.myQuizzesFour), quizzes.spoken())
        assertTrue(quizzes.isHeading() && quizzes.isButton())
        quizzes.performClick()

        val history = onNodeWithTag(PROFILE_GAME_HISTORY_TITLE_TAG).performScrollTo().assertHasClickAction()
        assertEquals(listOf(texts.gameHistory), history.spoken())
        assertTrue(history.isHeading() && history.isButton())
        history.performClick()

        assertEquals(listOf(ProfileAction.OnMyQuizzesClick, ProfileAction.OnGameHistoryClick), actions)
    }

    @Test
    fun aQuizOfTheCarouselIsOneButtonWithItsNameItsPlantsAndItsVisibility() = profileTest(sections()) { texts, actions ->
        val card = onNodeWithTag(profileQuizTag("a")).performScrollTo().assertHasClickAction()
        assertTrue(card.isButton())
        assertEquals(listOf("Quiz a", texts.sevenPlants + " · " + texts.public), card.spoken())
        // A quiz without a photo has the same card, with a placeholder.
        assertEquals(listOf("Quiz b", texts.sevenPlants + " · " + texts.private), onNodeWithTag(profileQuizTag("b")).spoken())

        card.performClick()
        assertEquals(listOf<ProfileAction>(ProfileAction.OnQuizClick("a")), actions)
    }

    @Test
    fun aPastGameIsReadInOneGoWithItsRightAnswersInWordsAndOpensItsQuiz() = profileTest(sections()) { texts, actions ->
        val row = onNodeWithTag(pastGameTag("g1")).performScrollTo().assertHasClickAction()
        assertTrue(row.isButton())
        // The profile does not show the number of plants.
        assertEquals(listOf("Quiz of g1", texts.today + " · " + texts.expert, texts.sevenOutOfEight), row.spoken())
        onNodeWithText("7/8", useUnmergedTree = true).assertDoesNotExist()

        row.performClick()
        assertEquals(listOf<ProfileAction>(ProfileAction.OnQuizClick("quiz-g1")), actions)
    }

    @Test
    fun anUnavailableQuizIsReadInOneGoButIsNotAButtonAndOpensNothing() = profileTest(sections()) { texts, actions ->
        val row = onNodeWithTag(pastGameTag("g2")).performScrollTo()

        assertEquals(listOf(texts.unavailable, texts.yesterday + " · " + texts.expert, texts.sevenOutOfEight), row.spoken())
        assertFalse(row.isButton())
        assertFalse(SemanticsActions.OnClick in row.fetchSemanticsNode().config)
        row.performTouchInput { click() }
        assertEquals(emptyList(), actions)
    }

    @Test
    fun withoutAnyQuizTheSectionCountsZeroAndOffersToCreateOne() =
        profileTest(sections(myQuizzes = ProfileSection.Loaded(MyQuizzesPreview(0, emptyList())))) { texts, actions ->
            assertEquals(listOf(texts.myQuizzesZero), onNodeWithTag(PROFILE_MY_QUIZZES_TITLE_TAG).performScrollTo().spoken())
            onNodeWithText(texts.noQuiz).performScrollTo().assertIsDisplayed()

            val create = onNodeWithTag(PROFILE_CREATE_QUIZ_TAG).performScrollTo().assertHasClickAction()
            assertEquals(listOf(texts.createQuiz), create.spoken())
            create.performClick()
            assertEquals(listOf<ProfileAction>(ProfileAction.OnCreateQuizClick), actions)
        }

    @Test
    fun withoutAnyFinishedGameTheSectionOffersToExplore() = profileTest(sections(lastGames = ProfileSection.Loaded(emptyList()))) { texts, actions ->
        onNodeWithText(texts.noGamePlayed).performScrollTo().assertIsDisplayed()

        val explore = onNodeWithTag(PROFILE_EXPLORE_TAG).performScrollTo().assertHasClickAction()
        assertEquals(listOf(texts.explore), explore.spoken())
        explore.performClick()
        assertEquals(listOf<ProfileAction>(ProfileAction.OnExploreClick), actions)
    }

    @Test
    fun aSectionThatLoadsIsAnnouncedAndItsTitleHasNoNumber() =
        profileTest(sections(myQuizzes = ProfileSection.Loading, lastGames = ProfileSection.Loading)) { texts, _ ->
            assertEquals(listOf(texts.myQuizzes), onNodeWithTag(PROFILE_MY_QUIZZES_TITLE_TAG).performScrollTo().spoken())
            assertEquals(listOf(texts.quizzesLoading), onNodeWithTag(PROFILE_MY_QUIZZES_LOADING_TAG).performScrollTo().spoken())
            assertEquals(listOf(texts.gamesLoading), onNodeWithTag(PROFILE_GAME_HISTORY_LOADING_TAG).performScrollTo().spoken())
            // The figures do not wait for the sections.
            onNodeWithTag(PROFILE_FINISHED_GAMES_TAG).assertExists()
            onNodeWithText(texts.credits).assertDoesNotExist()
        }

    @Test
    fun aSectionThatFailedSaysSoAndHasItsOwnRetry() =
        profileTest(sections(myQuizzes = ProfileSection.Failed, lastGames = ProfileSection.Failed)) { texts, actions ->
            assertEquals(listOf(texts.myQuizzes), onNodeWithTag(PROFILE_MY_QUIZZES_TITLE_TAG).performScrollTo().spoken())
            onNodeWithText(texts.quizzesError).performScrollTo().assertIsDisplayed()
            onNodeWithText(texts.gamesError).performScrollTo().assertIsDisplayed()

            onNodeWithTag(PROFILE_MY_QUIZZES_RETRY_TAG).performScrollTo().performClick()
            onNodeWithTag(PROFILE_GAME_HISTORY_RETRY_TAG).performScrollTo().performClick()
            assertEquals(listOf(ProfileAction.OnRetryMyQuizzesClick, ProfileAction.OnRetryLastGamesClick), actions)
        }

    @Test
    fun theSectionsAreShownWhileTheFiguresFailedOrLoad() {
        listOf(AccountContent.Error(AccountErrorKind.NO_CONNECTION), AccountContent.Loading).forEach { content ->
            profileTest(sections(content = content)) { _, _ ->
                onNodeWithTag(PROFILE_FINISHED_GAMES_TAG).assertDoesNotExist()
                onNodeWithTag(profileQuizTag("a")).performScrollTo().assertIsDisplayed()
                onNodeWithTag(pastGameTag("g1")).performScrollTo().assertIsDisplayed()
            }
        }
    }

    @Test
    fun thePhotoCreditsListThePhotosOfBothSectionsUnderTheNameOfTheirQuiz() = profileTest(sections()) { texts, _ ->
        onNodeWithTag(PHOTO_CREDITS_BUTTON_TAG).performScrollTo().performClick()
        waitForIdle()

        onNodeWithTag(PHOTO_CREDITS_SHEET_TAG).assertIsDisplayed()
        onNodeWithText("Alex — CC BY").assertExists()
        onNodeWithText("Sam — CC BY-NC").assertExists()
        // Neither the quiz without a photo nor the unavailable quiz has a credit.
        onAllNodesWithText("Quiz b").assertCountEquals(1)
        onAllNodesWithText(texts.unavailable).assertCountEquals(1)
    }
}
