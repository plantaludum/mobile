package org.plantaludum.mobileapp.features.`my-quizzes`

import androidx.compose.runtime.Composable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import androidx.compose.ui.semantics.SemanticsActions
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.plantaludum.mobileapp.core.domain.LoadFailure
import org.plantaludum.mobileapp.core.i18n.LocaleFormatter
import org.plantaludum.mobileapp.core.i18n.RelativeDay
import org.plantaludum.mobileapp.core.ui.components.LIST_LOADING_TAG
import org.plantaludum.mobileapp.core.ui.components.LIST_NEXT_PAGE_RETRY_TAG
import org.plantaludum.mobileapp.core.ui.components.LIST_RETRY_TAG
import org.plantaludum.mobileapp.core.ui.components.PHOTO_CREDITS_BUTTON_TAG
import org.plantaludum.mobileapp.core.ui.components.PHOTO_CREDITS_SHEET_TAG
import org.plantaludum.mobileapp.core.ui.theme.PlantaludumTheme
import org.plantaludum.mobileapp.features.`my-quizzes`.domain.MyQuiz
import org.plantaludum.mobileapp.features.`my-quizzes`.domain.MyQuizPhoto
import org.plantaludum.mobileapp.features.`my-quizzes`.domain.MyQuizzesFilter
import org.plantaludum.mobileapp.features.`my-quizzes`.domain.QuizVisibility
import org.plantaludum.mobileapp.features.`my-quizzes`.presentation.MY_QUIZZES_CREATE_TAG
import org.plantaludum.mobileapp.features.`my-quizzes`.presentation.MY_QUIZZES_EMPTY_CREATE_TAG
import org.plantaludum.mobileapp.features.`my-quizzes`.presentation.MY_QUIZZES_LIST_TAG
import org.plantaludum.mobileapp.features.`my-quizzes`.presentation.MyQuizzesAction
import org.plantaludum.mobileapp.features.`my-quizzes`.presentation.MyQuizzesScreen
import org.plantaludum.mobileapp.features.`my-quizzes`.presentation.MyQuizzesState
import org.plantaludum.mobileapp.features.`my-quizzes`.presentation.components.myQuizTag
import org.plantaludum.mobileapp.features.`my-quizzes`.presentation.myQuizzesFilterTag
import plantaludum.shared.generated.resources.Res
import plantaludum.shared.generated.resources.create_menu_quiz
import plantaludum.shared.generated.resources.my_quizzes_edited_date
import plantaludum.shared.generated.resources.my_quizzes_edited_today
import plantaludum.shared.generated.resources.my_quizzes_edited_weekday
import plantaludum.shared.generated.resources.my_quizzes_edited_yesterday
import plantaludum.shared.generated.resources.my_quizzes_error
import plantaludum.shared.generated.resources.my_quizzes_filter_all
import plantaludum.shared.generated.resources.my_quizzes_filter_all_count
import plantaludum.shared.generated.resources.my_quizzes_filter_private
import plantaludum.shared.generated.resources.my_quizzes_filter_public
import plantaludum.shared.generated.resources.my_quizzes_filter_unlisted
import plantaludum.shared.generated.resources.my_quizzes_none_public
import plantaludum.shared.generated.resources.my_quizzes_visibility_friends
import plantaludum.shared.generated.resources.my_quizzes_visibility_private
import plantaludum.shared.generated.resources.my_quizzes_visibility_public
import plantaludum.shared.generated.resources.my_quizzes_visibility_unlisted
import plantaludum.shared.generated.resources.play_summary_plants
import plantaludum.shared.generated.resources.profile_cd_back
import plantaludum.shared.generated.resources.quiz_action_delete
import plantaludum.shared.generated.resources.quiz_action_edit
import plantaludum.shared.generated.resources.profile_error_network
import plantaludum.shared.generated.resources.profile_my_quizzes
import plantaludum.shared.generated.resources.profile_my_quizzes_empty
import plantaludum.shared.generated.resources.profile_my_quizzes_loading
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Instant

/** The texts of the screen in the language of the simulator, read in the composition under test. */
private class MyQuizzesTexts {
    var title = ""
    var back = ""
    var all = ""
    var allFour = ""
    var filterPublic = ""
    var filterPrivate = ""
    var filterUnlisted = ""
    var public = ""
    var private = ""
    var unlisted = ""
    var friends = ""
    var sevenPlants = ""
    var editedToday = ""
    var editedYesterday = ""
    var editedMonday = ""
    var editedDate = ""
    var create = ""
    var empty = ""
    var nonePublic = ""
    var loading = ""
    var errorNetwork = ""
    var error = ""
    var edit = ""
    var delete = ""

    @Composable
    fun Read() {
        title = stringResource(Res.string.profile_my_quizzes)
        back = stringResource(Res.string.profile_cd_back)
        all = stringResource(Res.string.my_quizzes_filter_all)
        allFour = stringResource(Res.string.my_quizzes_filter_all_count, 4)
        filterPublic = stringResource(Res.string.my_quizzes_filter_public)
        filterPrivate = stringResource(Res.string.my_quizzes_filter_private)
        filterUnlisted = stringResource(Res.string.my_quizzes_filter_unlisted)
        public = stringResource(Res.string.my_quizzes_visibility_public)
        private = stringResource(Res.string.my_quizzes_visibility_private)
        unlisted = stringResource(Res.string.my_quizzes_visibility_unlisted)
        friends = stringResource(Res.string.my_quizzes_visibility_friends)
        sevenPlants = pluralStringResource(Res.plurals.play_summary_plants, 7, 7)
        editedToday = stringResource(Res.string.my_quizzes_edited_today)
        editedYesterday = stringResource(Res.string.my_quizzes_edited_yesterday)
        editedMonday = stringResource(Res.string.my_quizzes_edited_weekday, "lundi")
        editedDate = stringResource(Res.string.my_quizzes_edited_date, "3 mars 2026")
        create = stringResource(Res.string.create_menu_quiz)
        empty = stringResource(Res.string.profile_my_quizzes_empty)
        nonePublic = stringResource(Res.string.my_quizzes_none_public)
        loading = stringResource(Res.string.profile_my_quizzes_loading)
        errorNetwork = stringResource(Res.string.profile_error_network)
        error = stringResource(Res.string.my_quizzes_error)
        edit = stringResource(Res.string.quiz_action_edit)
        delete = stringResource(Res.string.quiz_action_delete)
    }
}

/** Days chosen by the test through the edit instant: 0 today, 1 yesterday, 2 a day of the week, else a date. Months are in French. */
private object ScriptedDays : LocaleFormatter {
    override fun countryName(isoCode: String): String? = null
    override fun formatDate(isoDate: String): String = isoDate
    override fun formatTime(isoTime: String): String? = null
    override fun monthYear(epochMillis: Long): String = ""
    override fun monthName(month: Int): String = "janvier"
    override fun languageName(code: String): String? = null
    override fun relativeDay(epochMillis: Long, nowEpochMillis: Long): RelativeDay = when (epochMillis) {
        0L -> RelativeDay.Today
        1L -> RelativeDay.Yesterday
        2L -> RelativeDay.Weekday("Lundi")
        else -> RelativeDay.Date("3 mars 2026")
    }
}

private fun SemanticsNodeInteraction.spoken(): List<String> = fetchSemanticsNode().config.let { config ->
    config.getOrNull(SemanticsProperties.Text).orEmpty().map { it.text } + config.getOrNull(SemanticsProperties.ContentDescription).orEmpty()
}

private fun SemanticsNodeInteraction.role() = fetchSemanticsNode().config.getOrNull(SemanticsProperties.Role)

@OptIn(ExperimentalTestApi::class)
class MyQuizzesScreenUiTest {

    private fun quiz(id: String, visibility: QuizVisibility, day: Long?, hasPhoto: Boolean = true) = MyQuiz(
        id = id,
        name = "Quiz $id",
        plantCount = 7,
        photo = if (hasPhoto) MyQuizPhoto("https://example.org/$id.jpg", "Alex — CC_BY", "CC_BY") else null,
        visibility = visibility,
        updatedAt = day?.let(Instant::fromEpochMilliseconds),
    )

    private val listed = MyQuizzesState(
        total = 4,
        isLoading = false,
        quizzes = listOf(
            quiz("a", QuizVisibility.PUBLIC, 1),
            quiz("b", QuizVisibility.PRIVATE, 0, hasPhoto = false),
            quiz("c", QuizVisibility.UNLISTED, 2),
            quiz("d", QuizVisibility.FRIENDS, 3),
            quiz("e", QuizVisibility.PRIVATE, null),
        ),
    )

    private fun screenTest(state: MyQuizzesState, check: ComposeUiTest.(texts: MyQuizzesTexts, actions: List<MyQuizzesAction>) -> Unit) = runComposeUiTest {
        val texts = MyQuizzesTexts()
        val actions = mutableListOf<MyQuizzesAction>()
        setContent {
            texts.Read()
            // The end of a short list is in view at once: that request is not what these tests look at.
            PlantaludumTheme {
                MyQuizzesScreen(state, onAction = { if (it != MyQuizzesAction.OnNearEnd) actions += it }, nowEpochMillis = 0, formatter = ScriptedDays)
            }
        }
        check(texts, actions)
    }

    private fun ComposeUiTest.scrollTo(tag: String): SemanticsNodeInteraction {
        onNodeWithTag(MY_QUIZZES_LIST_TAG).performScrollToNode(hasTestTag(tag))
        return onNodeWithTag(tag)
    }

    private fun SemanticsNodeInteraction.isSelected() = fetchSemanticsNode().config.getOrNull(SemanticsProperties.Selected)

    @Test
    fun theScreenHasItsTitleAndABackControl() = screenTest(listed) { texts, actions ->
        onNodeWithText(texts.title).assertIsDisplayed()

        onNodeWithContentDescription(texts.back).assertHasClickAction().performClick()
        assertEquals(listOf<MyQuizzesAction>(MyQuizzesAction.OnBackClick), actions)
    }

    @Test
    fun theFiltersAreASingleChoiceWithAllSelectedAndItsNumber() = screenTest(listed) { texts, actions ->
        val expected = listOf(
            MyQuizzesFilter.ALL to texts.allFour,
            MyQuizzesFilter.PUBLIC to texts.filterPublic,
            MyQuizzesFilter.PRIVATE to texts.filterPrivate,
            MyQuizzesFilter.UNLISTED to texts.filterUnlisted,
        )
        assertEquals(MyQuizzesFilter.entries, expected.map { it.first })
        expected.forEach { (filter, label) ->
            val chip = onNodeWithTag(myQuizzesFilterTag(filter)).assertHasClickAction()
            assertEquals(listOf(label), chip.spoken())
            assertEquals(Role.RadioButton, chip.role())
            assertEquals(filter == MyQuizzesFilter.ALL, chip.isSelected())
        }
        // There is no filter for the quizzes shared with friends.
        onAllNodesWithText(texts.friends).assertCountEquals(1)

        onNodeWithTag(myQuizzesFilterTag(MyQuizzesFilter.PRIVATE)).performClick()
        assertEquals(listOf<MyQuizzesAction>(MyQuizzesAction.OnFilterSelect(MyQuizzesFilter.PRIVATE)), actions)
    }

    @Test
    fun theSelectedFilterIsTheOnlyOneSelectedAndAllHasNoNumberUntilItIsKnown() =
        screenTest(listed.copy(filter = MyQuizzesFilter.PRIVATE, total = null)) { texts, _ ->
            assertEquals(listOf(texts.all), onNodeWithTag(myQuizzesFilterTag(MyQuizzesFilter.ALL)).spoken())
            MyQuizzesFilter.entries.forEach { filter ->
                assertEquals(filter == MyQuizzesFilter.PRIVATE, onNodeWithTag(myQuizzesFilterTag(filter)).isSelected(), filter.name)
            }
        }

    @Test
    fun aQuizIsOneButtonReadWithItsPlantsItsEditDayAndItsVisibilityInWords() = screenTest(listed) { texts, actions ->
        val expected = listOf(
            "a" to listOf("Quiz a", texts.sevenPlants + " · " + texts.editedYesterday, texts.public),
            "b" to listOf("Quiz b", texts.sevenPlants + " · " + texts.editedToday, texts.private),
            // A day of the week is written inside the line as the language writes it there.
            "c" to listOf("Quiz c", texts.sevenPlants + " · " + texts.editedMonday, texts.unlisted),
            "d" to listOf("Quiz d", texts.sevenPlants + " · " + texts.editedDate, texts.friends),
            // A date that cannot be read is left out.
            "e" to listOf("Quiz e", texts.sevenPlants, texts.private),
        )
        expected.forEach { (id, spoken) ->
            val row = scrollTo(myQuizTag(id)).assertHasClickAction()
            assertEquals(Role.Button, row.role(), id)
            assertEquals(spoken, row.spoken(), id)
        }

        scrollTo(myQuizTag("a")).performClick()
        assertEquals(listOf<MyQuizzesAction>(MyQuizzesAction.OnQuizClick("a")), actions)
    }

    @Test
    fun theCreationButtonIsUnderTheListAndDoesNotCoverItsLastItem() = screenTest(listed) { texts, actions ->
        val create = onNodeWithTag(MY_QUIZZES_CREATE_TAG).assertIsDisplayed().assertHasClickAction()
        assertEquals(listOf(texts.create), create.spoken())

        val credits = scrollTo(PHOTO_CREDITS_BUTTON_TAG).getUnclippedBoundsInRoot()
        assertTrue(credits.bottom <= create.getUnclippedBoundsInRoot().top)

        create.performClick()
        assertEquals(listOf<MyQuizzesAction>(MyQuizzesAction.OnCreateClick), actions)
    }

    @Test
    fun thePhotoCreditsListThePhotoOfEachQuizUnderItsName() = screenTest(listed) { _, _ ->
        scrollTo(PHOTO_CREDITS_BUTTON_TAG).performClick()
        waitForIdle()

        onNodeWithTag(PHOTO_CREDITS_SHEET_TAG).assertIsDisplayed()
        onAllNodesWithText("Alex — CC BY").assertCountEquals(4)
        // The quiz without a photo has no credit: its name is only in the list.
        onAllNodesWithText("Quiz b").assertCountEquals(1)
        onAllNodesWithText("Quiz a").assertCountEquals(2)
    }

    @Test
    fun withoutAnyQuizTheEmptyStateCarriesTheCreationItself() = screenTest(MyQuizzesState(total = 0, isLoading = false)) { texts, actions ->
        onNodeWithText(texts.empty).assertIsDisplayed()
        onNodeWithTag(MY_QUIZZES_CREATE_TAG).assertDoesNotExist()

        val create = onNodeWithTag(MY_QUIZZES_EMPTY_CREATE_TAG).assertHasClickAction()
        assertEquals(listOf(texts.create), create.spoken())
        create.performClick()
        assertEquals(listOf<MyQuizzesAction>(MyQuizzesAction.OnCreateClick), actions)
    }

    @Test
    fun aFilterWithoutAMatchSaysSoAndKeepsTheFiltersAndTheCreationButton() =
        screenTest(MyQuizzesState(filter = MyQuizzesFilter.PUBLIC, total = 4, isLoading = false)) { texts, _ ->
            onNodeWithText(texts.nonePublic).assertIsDisplayed()
            onNodeWithText(texts.empty).assertDoesNotExist()
            onNodeWithTag(myQuizzesFilterTag(MyQuizzesFilter.ALL)).assertIsDisplayed()
            onNodeWithTag(MY_QUIZZES_CREATE_TAG).assertIsDisplayed()
            onNodeWithTag(MY_QUIZZES_EMPTY_CREATE_TAG).assertDoesNotExist()
        }

    @Test
    fun theFirstPageShowsALoadingStateThatIsAnnouncedWithTheFilters() = screenTest(MyQuizzesState()) { texts, _ ->
        assertEquals(listOf(texts.loading), onNodeWithTag(LIST_LOADING_TAG).spoken())
        onNodeWithTag(myQuizzesFilterTag(MyQuizzesFilter.PRIVATE)).assertIsDisplayed()
        onNodeWithText(texts.empty).assertDoesNotExist()
    }

    @Test
    fun eachErrorHasItsMessageAndRetryAndKeepsTheFilters() {
        listOf(LoadFailure.NO_CONNECTION, LoadFailure.OTHER).forEach { failure ->
            screenTest(MyQuizzesState(filter = MyQuizzesFilter.PRIVATE, isLoading = false, failure = failure)) { texts, actions ->
                assertTrue(texts.errorNetwork != texts.error)
                val (shown, hidden) = if (failure == LoadFailure.NO_CONNECTION) texts.errorNetwork to texts.error else texts.error to texts.errorNetwork
                onNodeWithText(shown).assertIsDisplayed()
                onNodeWithText(hidden).assertDoesNotExist()
                onNodeWithText(texts.empty).assertDoesNotExist()
                assertEquals(true, onNodeWithTag(myQuizzesFilterTag(MyQuizzesFilter.PRIVATE)).isSelected())

                onNodeWithTag(LIST_RETRY_TAG).assertHasClickAction().performClick()
                assertEquals(listOf<MyQuizzesAction>(MyQuizzesAction.OnRetryClick), actions)
            }
        }
    }

    @Test
    fun aNextPageThatFailedKeepsTheQuizzesWithRetryUnderThem() = screenTest(listed.copy(hasNextPageFailed = true)) { _, actions ->
        scrollTo(myQuizTag("a")).assertIsDisplayed()

        scrollTo(LIST_NEXT_PAGE_RETRY_TAG).assertHasClickAction().performClick()
        assertEquals(listOf<MyQuizzesAction>(MyQuizzesAction.OnRetryNextPageClick), actions)
    }

    @Test
    fun theEndOfTheListAsksForTheNextPage() = runComposeUiTest {
        val actions = mutableListOf<MyQuizzesAction>()
        setContent {
            PlantaludumTheme { MyQuizzesScreen(listed, onAction = { actions += it }, nowEpochMillis = 0, formatter = ScriptedDays) }
        }
        waitForIdle()

        assertTrue(MyQuizzesAction.OnNearEnd in actions)
    }

    private val quizA = listed.quizzes.first()

    @Test
    fun aFullSwipeAsksForTheActionOfItsDirectionAndTheRowComesBack() = screenTest(listed) { _, actions ->
        val row = onNodeWithTag(myQuizTag("a"))
        val place = row.getUnclippedBoundsInRoot()

        row.performTouchInput { swipeLeft() }
        waitForIdle()
        assertEquals(listOf<MyQuizzesAction>(MyQuizzesAction.OnDeleteClick(quizA)), actions)
        assertEquals(place, row.getUnclippedBoundsInRoot())

        row.performTouchInput { swipeRight() }
        waitForIdle()
        assertEquals(MyQuizzesAction.OnEditClick("a"), actions.last())
        assertEquals(2, actions.size)
        assertEquals(place, row.getUnclippedBoundsInRoot())
    }

    @Test
    fun aShortSwipeDoesNothingEvenWhenItIsFast() = screenTest(listed) { _, actions ->
        val row = onNodeWithTag(myQuizTag("a"))
        val place = row.getUnclippedBoundsInRoot()

        row.performTouchInput { swipeLeft(startX = right, endX = right - width / 4f, durationMillis = 40) }
        row.performTouchInput { swipeRight(startX = left, endX = left + width / 4f, durationMillis = 40) }
        waitForIdle()

        assertEquals(emptyList(), actions)
        assertEquals(place, row.getUnclippedBoundsInRoot())
    }

    @Test
    fun theUncoveredSpaceNamesTheActionBeforeTheSwipeReachesIt() = screenTest(listed) { texts, _ ->
        val row = onNodeWithTag(myQuizTag("a"))

        row.performTouchInput {
            down(center)
            moveBy(Offset(-width * 0.4f, 0f))
        }
        waitForIdle()
        onNodeWithText(texts.delete).assertIsDisplayed()
        onNodeWithText(texts.edit).assertDoesNotExist()

        row.performTouchInput { moveBy(Offset(width * 0.8f, 0f)) }
        waitForIdle()
        onNodeWithText(texts.edit).assertIsDisplayed()
        onNodeWithText(texts.delete).assertDoesNotExist()
        row.performTouchInput { cancel() }
    }

    @Test
    fun aScreenReaderOffersTheTwoActionsOnTheRow() = screenTest(listed) { texts, actions ->
        val offered = onNodeWithTag(myQuizTag("a")).fetchSemanticsNode().config[SemanticsActions.CustomActions]
        assertEquals(listOf(texts.edit, texts.delete), offered.map { it.label })

        runOnUiThread { offered.forEach { it.action() } }
        assertEquals(listOf(MyQuizzesAction.OnEditClick("a"), MyQuizzesAction.OnDeleteClick(quizA)), actions)
    }
}
