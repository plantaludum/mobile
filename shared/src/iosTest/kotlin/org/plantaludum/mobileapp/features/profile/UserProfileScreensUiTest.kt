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
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.runComposeUiTest
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.plantaludum.mobileapp.core.domain.LoadFailure
import org.plantaludum.mobileapp.core.ui.components.LIST_LOADING_TAG
import org.plantaludum.mobileapp.core.ui.components.LIST_NEXT_PAGE_RETRY_TAG
import org.plantaludum.mobileapp.core.ui.components.LIST_RETRY_TAG
import org.plantaludum.mobileapp.core.ui.components.PHOTO_CREDITS_BUTTON_TAG
import org.plantaludum.mobileapp.core.ui.components.PHOTO_CREDITS_SHEET_TAG
import org.plantaludum.mobileapp.core.ui.theme.PlantaludumTheme
import org.plantaludum.mobileapp.features.profile.domain.MemberSince
import org.plantaludum.mobileapp.features.profile.domain.PublicQuizPage
import org.plantaludum.mobileapp.features.profile.presentation.AccountErrorKind
import org.plantaludum.mobileapp.features.profile.presentation.AccountFigures
import org.plantaludum.mobileapp.features.profile.presentation.ProfileSection
import org.plantaludum.mobileapp.features.profile.presentation.components.PROFILE_FINISHED_GAMES_TAG
import org.plantaludum.mobileapp.features.profile.presentation.components.PROFILE_LOADING_TAG
import org.plantaludum.mobileapp.features.profile.presentation.components.PROFILE_RETRY_TAG
import org.plantaludum.mobileapp.features.profile.presentation.components.profileQuizTag
import org.plantaludum.mobileapp.features.profile.presentation.publicquizzes.PUBLIC_QUIZZES_LIST_TAG
import org.plantaludum.mobileapp.features.profile.presentation.publicquizzes.PUBLIC_QUIZZES_USERNAME_TAG
import org.plantaludum.mobileapp.features.profile.presentation.publicquizzes.PublicQuizzesAction
import org.plantaludum.mobileapp.features.profile.presentation.publicquizzes.PublicQuizzesScreen
import org.plantaludum.mobileapp.features.profile.presentation.publicquizzes.PublicQuizzesState
import org.plantaludum.mobileapp.features.profile.presentation.publicquizzes.publicQuizTag
import org.plantaludum.mobileapp.features.profile.presentation.user.USER_PROFILE_GONE_BACK_TAG
import org.plantaludum.mobileapp.features.profile.presentation.user.USER_PROFILE_GONE_TAG
import org.plantaludum.mobileapp.features.profile.presentation.user.USER_PROFILE_QUIZZES_LOADING_TAG
import org.plantaludum.mobileapp.features.profile.presentation.user.USER_PROFILE_QUIZZES_RETRY_TAG
import org.plantaludum.mobileapp.features.profile.presentation.user.USER_PROFILE_QUIZZES_TITLE_TAG
import org.plantaludum.mobileapp.features.profile.presentation.user.UserFigures
import org.plantaludum.mobileapp.features.profile.presentation.user.UserProfileAction
import org.plantaludum.mobileapp.features.profile.presentation.user.UserProfileScreen
import org.plantaludum.mobileapp.features.profile.presentation.user.UserProfileState
import plantaludum.shared.generated.resources.Res
import plantaludum.shared.generated.resources.create_menu_quiz
import plantaludum.shared.generated.resources.play_summary_plants
import plantaludum.shared.generated.resources.profile_account_gone
import plantaludum.shared.generated.resources.profile_back
import plantaludum.shared.generated.resources.profile_cd_back
import plantaludum.shared.generated.resources.profile_cd_settings
import plantaludum.shared.generated.resources.profile_edit
import plantaludum.shared.generated.resources.profile_error
import plantaludum.shared.generated.resources.profile_error_network
import plantaludum.shared.generated.resources.profile_finished_games
import plantaludum.shared.generated.resources.profile_game_history
import plantaludum.shared.generated.resources.profile_member_since_years
import plantaludum.shared.generated.resources.profile_public_quizzes
import plantaludum.shared.generated.resources.profile_public_quizzes_count
import plantaludum.shared.generated.resources.profile_public_quizzes_empty
import plantaludum.shared.generated.resources.profile_public_quizzes_error
import plantaludum.shared.generated.resources.profile_week_title
import plantaludum.shared.generated.resources.public_quizzes_error
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** The texts of the two screens in the language of the simulator, read in the composition under test. */
private class UserProfileTexts {
    var back = ""
    var settings = ""
    var edit = ""
    var gameHistory = ""
    var create = ""
    var memberTwoYears = ""
    var week = ""
    var finishedGames = ""
    var quizzes = ""
    var twelveQuizzes = ""
    var noQuiz = ""
    var noQuizzes = ""
    var quizzesError = ""
    var errorNetwork = ""
    var error = ""
    var gone = ""
    var goneBack = ""
    var twelvePlants = ""
    var listError = ""

    @Composable
    fun Read() {
        back = stringResource(Res.string.profile_cd_back)
        settings = stringResource(Res.string.profile_cd_settings)
        edit = stringResource(Res.string.profile_edit)
        gameHistory = stringResource(Res.string.profile_game_history)
        create = stringResource(Res.string.create_menu_quiz)
        memberTwoYears = pluralStringResource(Res.plurals.profile_member_since_years, 2, 2)
        week = stringResource(Res.string.profile_week_title)
        finishedGames = stringResource(Res.string.profile_finished_games)
        quizzes = stringResource(Res.string.profile_public_quizzes)
        twelveQuizzes = stringResource(Res.string.profile_public_quizzes_count, 12)
        noQuiz = stringResource(Res.string.profile_public_quizzes_empty)
        noQuizzes = stringResource(Res.string.profile_public_quizzes_count, 0)
        quizzesError = stringResource(Res.string.profile_public_quizzes_error)
        errorNetwork = stringResource(Res.string.profile_error_network)
        error = stringResource(Res.string.profile_error)
        gone = stringResource(Res.string.profile_account_gone)
        goneBack = stringResource(Res.string.profile_back)
        twelvePlants = pluralStringResource(Res.plurals.play_summary_plants, 12, 12)
        listError = stringResource(Res.string.public_quizzes_error)
    }
}

private fun SemanticsNodeInteraction.spoken(): List<String> = fetchSemanticsNode().config.let { config ->
    config.getOrNull(SemanticsProperties.Text).orEmpty().map { it.text } + config.getOrNull(SemanticsProperties.ContentDescription).orEmpty()
}

private fun SemanticsNodeInteraction.role() = fetchSemanticsNode().config.getOrNull(SemanticsProperties.Role)

private fun SemanticsNodeInteraction.isClickable() = SemanticsActions.OnClick in fetchSemanticsNode().config

private fun SemanticsNodeInteraction.isHeading() = SemanticsProperties.Heading in fetchSemanticsNode().config

@OptIn(ExperimentalTestApi::class)
class UserProfileScreensUiTest {

    private val figures = UserFigures.Loaded(AccountFigures(memberSince = MemberSince.Years(2), finishedGames = 318, week = listOf(1, 2, 1, 0, 3, 1, 0)))
    private val twelve = ProfileSection.Loaded(publicQuizPage(listOf(publicQuiz("a"), publicQuiz("b", photo = false)), totalPages = 2, total = 12))
    private val none = ProfileSection.Loaded(publicQuizPage(emptyList(), totalPages = 0))

    private val profileActions = mutableListOf<UserProfileAction>()
    private val listActions = mutableListOf<PublicQuizzesAction>()

    private fun ComposeUiTest.profile(
        figures: UserFigures = this@UserProfileScreensUiTest.figures,
        quizzes: ProfileSection<PublicQuizPage> = twelve,
        username: String = "flora_montana",
    ): UserProfileTexts {
        val texts = UserProfileTexts()
        setContent {
            PlantaludumTheme {
                texts.Read()
                UserProfileScreen(UserProfileState(username, figures, quizzes), onAction = { profileActions += it })
            }
        }
        return texts
    }

    private fun ComposeUiTest.list(state: PublicQuizzesState): UserProfileTexts {
        val texts = UserProfileTexts()
        setContent {
            PlantaludumTheme {
                texts.Read()
                PublicQuizzesScreen(state, onAction = { listActions += it })
            }
        }
        return texts
    }

    @Test
    fun theProfileShowsTheNameTheMemberSinceLineTheWeekTheFinishedGamesAndTheQuizzes() = runComposeUiTest {
        // The week card shows the first letter of each day in the language of the device. "Q" starts
        // no day in English or in French, so the avatar is the only node that holds it.
        val texts = profile(username = "quercus_robur")

        onNodeWithText("quercus_robur").assertIsDisplayed()
        // The avatar is decorative: a screen reader skips it.
        onNodeWithText("Q", useUnmergedTree = true).assertExists()
        onAllNodesWithText("Q").assertCountEquals(0)
        onNodeWithText(texts.memberTwoYears).assertIsDisplayed()
        assertTrue(onNodeWithText(texts.week).performScrollTo().isHeading())
        // The figure and its label are one element.
        assertEquals(listOf("318", texts.finishedGames), onNodeWithTag(PROFILE_FINISHED_GAMES_TAG).performScrollTo().spoken())
        onNodeWithTag(USER_PROFILE_QUIZZES_TITLE_TAG).performScrollTo()
        onNodeWithText(texts.twelveQuizzes).assertIsDisplayed()
    }

    @Test
    fun nothingPrivateIsOffered() = runComposeUiTest {
        val texts = profile()

        onNodeWithContentDescription(texts.back).assertIsDisplayed()
        onAllNodesWithContentDescription(texts.settings).assertCountEquals(0)
        onAllNodesWithText(texts.edit).assertCountEquals(0)
        onAllNodesWithText(texts.gameHistory).assertCountEquals(0)
        onAllNodesWithText(texts.create).assertCountEquals(0)
    }

    @Test
    fun theTitleOfTheSectionIsAHeadingAndAButtonThatOpensThePublicQuizzes() = runComposeUiTest {
        profile()

        val title = onNodeWithTag(USER_PROFILE_QUIZZES_TITLE_TAG).performScrollTo()
        assertTrue(title.isHeading())
        assertEquals(Role.Button, title.role())
        title.performClick()

        assertEquals(listOf<UserProfileAction>(UserProfileAction.OnPublicQuizzesClick), profileActions)
    }

    @Test
    fun aQuizOfTheCarouselIsOneButtonWithItsNameAndItsPlantsAndOpensTheQuiz() = runComposeUiTest {
        val texts = profile()

        val quiz = onNodeWithTag(profileQuizTag("a")).performScrollTo()
        assertEquals(Role.Button, quiz.role())
        // No visibility: every quiz listed is public.
        assertEquals(listOf("Quiz a", texts.twelvePlants), quiz.spoken())
        quiz.performClick()

        assertEquals(listOf<UserProfileAction>(UserProfileAction.OnQuizClick("a")), profileActions)
    }

    @Test
    fun anAuthorWithoutAPublicQuizHasATitleThatIsNotAButtonAndAText() = runComposeUiTest {
        val texts = profile(quizzes = none)

        assertFalse(onNodeWithTag(USER_PROFILE_QUIZZES_TITLE_TAG).performScrollTo().isClickable())
        assertTrue(onNodeWithText(texts.noQuizzes).isHeading())
        onNodeWithText(texts.noQuiz).assertIsDisplayed()
        onAllNodesWithTag(PHOTO_CREDITS_BUTTON_TAG).assertCountEquals(0)
    }

    @Test
    fun whileTheFiguresLoadTheNameIsShownAndTheTitleOpensNothing() = runComposeUiTest {
        profile(figures = UserFigures.Loading, quizzes = ProfileSection.Loading)

        onNodeWithText("flora_montana").assertIsDisplayed()
        onNodeWithTag(PROFILE_LOADING_TAG).assertExists()
        onNodeWithTag(USER_PROFILE_QUIZZES_LOADING_TAG).assertExists()
        assertFalse(onNodeWithTag(USER_PROFILE_QUIZZES_TITLE_TAG).isClickable())
        onAllNodesWithTag(PROFILE_FINISHED_GAMES_TAG).assertCountEquals(0)
    }

    @Test
    fun aMissingConnectionAndAnotherFailureHaveTheirOwnMessageWithRetry() = runComposeUiTest {
        val texts = profile(figures = UserFigures.Error(AccountErrorKind.NO_CONNECTION), quizzes = ProfileSection.Failed)

        onNodeWithText("flora_montana").assertIsDisplayed()
        onNodeWithText(texts.errorNetwork).assertExists()
        onAllNodesWithText(texts.error).assertCountEquals(0)
        onNodeWithTag(PROFILE_RETRY_TAG).performScrollTo().performClick()
        // The section says its own failure, without a number, with its own retry.
        onNodeWithText(texts.quizzes).assertExists()
        onNodeWithText(texts.quizzesError).assertExists()
        onNodeWithTag(USER_PROFILE_QUIZZES_RETRY_TAG).performScrollTo().performClick()

        assertEquals(listOf(UserProfileAction.OnRetryClick, UserProfileAction.OnRetryQuizzesClick), profileActions)
    }

    @Test
    fun aFailureOfTheServerAsksToTryAgain() = runComposeUiTest {
        val texts = profile(figures = UserFigures.Error(AccountErrorKind.OTHER))

        onNodeWithText(texts.error).assertExists()
        onAllNodesWithText(texts.errorNetwork).assertCountEquals(0)
    }

    @Test
    fun anAccountThatNoLongerExistsShowsOnlyTheMessageAndBack() = runComposeUiTest {
        val texts = profile(figures = UserFigures.NotFound)

        assertEquals(listOf(texts.gone), onNodeWithTag(USER_PROFILE_GONE_TAG).assertIsDisplayed().spoken())
        onAllNodesWithText("flora_montana").assertCountEquals(0)
        onAllNodesWithText("F").assertCountEquals(0)
        onAllNodesWithTag(USER_PROFILE_QUIZZES_TITLE_TAG).assertCountEquals(0)
        onAllNodesWithTag(profileQuizTag("a")).assertCountEquals(0)
        onAllNodesWithTag(PROFILE_RETRY_TAG).assertCountEquals(0)
        onAllNodesWithTag(PHOTO_CREDITS_BUTTON_TAG).assertCountEquals(0)

        onNodeWithText(texts.goneBack).assertIsDisplayed()
        onNodeWithTag(USER_PROFILE_GONE_BACK_TAG).performClick()
        assertEquals(listOf<UserProfileAction>(UserProfileAction.OnBackClick), profileActions)
    }

    @Test
    fun thePhotoCreditsOfTheProfileListTheQuizzesThatShowAPhoto() = runComposeUiTest {
        profile()

        onNodeWithTag(PHOTO_CREDITS_BUTTON_TAG).performScrollTo().performClick()
        waitForIdle()

        onNodeWithTag(PHOTO_CREDITS_SHEET_TAG).assertIsDisplayed()
        onAllNodesWithText("Quiz a").assertCountEquals(2)
        onAllNodesWithText("Quiz b").assertCountEquals(1)
    }

    @Test
    fun aOneLetterNameIsItsOwnAvatar() = runComposeUiTest {
        profile(username = "a")

        onNodeWithText("a").assertIsDisplayed()
        onNodeWithText("A", useUnmergedTree = true).assertExists()
    }

    private val listed = PublicQuizzesState("flora_montana", quizzes = listOf(publicQuiz("a"), publicQuiz("b", photo = false)), isLoading = false)

    @Test
    fun theListHasTheTitleTheNameAndRowsThatAreOneButtonEach() = runComposeUiTest {
        val texts = list(listed)

        onNodeWithText(texts.quizzes).assertIsDisplayed()
        assertEquals(listOf("flora_montana"), onNodeWithTag(PUBLIC_QUIZZES_USERNAME_TAG, useUnmergedTree = true).spoken())
        onNodeWithContentDescription(texts.back).assertIsDisplayed()

        val row = onNodeWithTag(publicQuizTag("a"))
        assertEquals(Role.Button, row.role())
        assertEquals(listOf("Quiz a", texts.twelvePlants), row.spoken())
        row.performClick()

        assertEquals(listOf<PublicQuizzesAction>(PublicQuizzesAction.OnQuizClick("a")), listActions.filterIsInstance<PublicQuizzesAction.OnQuizClick>())
    }

    @Test
    fun theListOffersNoCreationAndItsCreditsListTheQuizzesThatShowAPhoto() = runComposeUiTest {
        val texts = list(listed)

        onAllNodesWithText(texts.create).assertCountEquals(0)
        onAllNodesWithContentDescription(texts.create).assertCountEquals(0)

        onNodeWithTag(PUBLIC_QUIZZES_LIST_TAG).performScrollToNode(hasTestTag(PHOTO_CREDITS_BUTTON_TAG))
        onNodeWithTag(PHOTO_CREDITS_BUTTON_TAG).performClick()
        waitForIdle()

        onNodeWithTag(PHOTO_CREDITS_SHEET_TAG).assertIsDisplayed()
        onAllNodesWithText("Quiz a").assertCountEquals(2)
        onAllNodesWithText("Quiz b").assertCountEquals(1)
    }

    @Test
    fun theListHasALoadingStateAndAMessagePerKindOfFailureWithRetry() = runComposeUiTest {
        val state = androidx.compose.runtime.mutableStateOf(PublicQuizzesState("flora_montana"))
        val texts = UserProfileTexts()
        setContent {
            PlantaludumTheme {
                texts.Read()
                PublicQuizzesScreen(state.value, onAction = { listActions += it })
            }
        }
        onNodeWithTag(LIST_LOADING_TAG).assertExists()

        state.value = PublicQuizzesState("flora_montana", isLoading = false, failure = LoadFailure.NO_CONNECTION)
        waitForIdle()
        onNodeWithText(texts.errorNetwork).assertIsDisplayed()

        state.value = PublicQuizzesState("flora_montana", isLoading = false, failure = LoadFailure.OTHER)
        waitForIdle()
        onNodeWithText(texts.listError).assertIsDisplayed()
        onNodeWithTag(LIST_RETRY_TAG).performClick()

        assertTrue(PublicQuizzesAction.OnRetryClick in listActions)
    }

    @Test
    fun aFailedNextPageKeepsTheRowsWithRetryAtTheEnd() = runComposeUiTest {
        list(listed.copy(hasNextPageFailed = true))

        onNodeWithTag(publicQuizTag("a")).assertIsDisplayed()
        onNodeWithTag(PUBLIC_QUIZZES_LIST_TAG).performScrollToNode(hasTestTag(LIST_NEXT_PAGE_RETRY_TAG))
        onNodeWithTag(LIST_NEXT_PAGE_RETRY_TAG).performClick()

        assertTrue(PublicQuizzesAction.OnRetryNextPageClick in listActions)
    }
}
