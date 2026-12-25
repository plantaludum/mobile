package org.plantaludum.mobileapp.features.credits

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.runComposeUiTest
import org.jetbrains.compose.resources.stringResource
import org.plantaludum.mobileapp.core.domain.DataError
import org.plantaludum.mobileapp.core.domain.LoadFailure
import org.plantaludum.mobileapp.core.ui.components.LIST_LOADING_TAG
import org.plantaludum.mobileapp.core.ui.components.LIST_NEXT_PAGE_RETRY_TAG
import org.plantaludum.mobileapp.core.ui.components.LIST_RETRY_TAG
import org.plantaludum.mobileapp.core.ui.theme.PlantaludumTheme
import org.plantaludum.mobileapp.features.credits.presentation.`photo-credits`.GBIF_URL
import org.plantaludum.mobileapp.features.credits.presentation.`photo-credits`.PHOTO_CREDITS_EMPTY_TAG
import org.plantaludum.mobileapp.features.credits.presentation.`photo-credits`.PHOTO_CREDITS_ERROR_TAG
import org.plantaludum.mobileapp.features.credits.presentation.`photo-credits`.PHOTO_CREDITS_EXPLANATION_TAG
import org.plantaludum.mobileapp.features.credits.presentation.`photo-credits`.PHOTO_CREDITS_GBIF_TAG
import org.plantaludum.mobileapp.features.credits.presentation.`photo-credits`.PHOTO_CREDITS_LIST_TAG
import org.plantaludum.mobileapp.features.credits.presentation.`photo-credits`.PhotoCreditsAction
import org.plantaludum.mobileapp.features.credits.presentation.`photo-credits`.PhotoCreditsScreen
import org.plantaludum.mobileapp.features.credits.presentation.`photo-credits`.PhotoCreditsScreenRoot
import org.plantaludum.mobileapp.features.credits.presentation.`photo-credits`.PhotoCreditsState
import org.plantaludum.mobileapp.features.credits.presentation.`photo-credits`.PhotoCreditsViewModel
import org.plantaludum.mobileapp.features.credits.presentation.`photo-credits`.photoSourceTag
import plantaludum.shared.generated.resources.Res
import plantaludum.shared.generated.resources.credits_cd_back
import plantaludum.shared.generated.resources.credits_photos
import plantaludum.shared.generated.resources.photo_credits_empty
import plantaludum.shared.generated.resources.photo_credits_error_connection
import plantaludum.shared.generated.resources.photo_credits_error_other
import plantaludum.shared.generated.resources.photo_credits_error_title
import plantaludum.shared.generated.resources.photo_credits_explanation_attribution
import plantaludum.shared.generated.resources.photo_credits_explanation_gbif
import plantaludum.shared.generated.resources.photo_credits_explanation_licences
import plantaludum.shared.generated.resources.photo_credits_gbif_line
import plantaludum.shared.generated.resources.photo_credits_loading
import plantaludum.shared.generated.resources.photo_credits_sources
import plantaludum.shared.generated.resources.photo_credits_untitled_source
import plantaludum.shared.generated.resources.profile_retry
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

private class PhotoCreditsTexts {
    var title = ""
    var back = ""
    var explanation = emptyList<String>()
    var gbifLine = ""
    var sources = ""
    var loading = ""
    var errorTitle = ""
    var errorConnection = ""
    var errorOther = ""
    var empty = ""
    var retry = ""
    var untitled = ""

    @Composable
    fun Read() {
        title = stringResource(Res.string.credits_photos)
        back = stringResource(Res.string.credits_cd_back)
        explanation = listOf(
            stringResource(Res.string.photo_credits_explanation_gbif),
            stringResource(Res.string.photo_credits_explanation_licences),
            stringResource(Res.string.photo_credits_explanation_attribution),
        )
        gbifLine = stringResource(Res.string.photo_credits_gbif_line)
        sources = stringResource(Res.string.photo_credits_sources)
        loading = stringResource(Res.string.photo_credits_loading)
        errorTitle = stringResource(Res.string.photo_credits_error_title)
        errorConnection = stringResource(Res.string.photo_credits_error_connection)
        errorOther = stringResource(Res.string.photo_credits_error_other)
        empty = stringResource(Res.string.photo_credits_empty)
        retry = stringResource(Res.string.profile_retry)
        untitled = stringResource(Res.string.photo_credits_untitled_source, UNREAD_KEY)
    }
}

private const val UNREAD_KEY = "0096dfc0-9925-47ef-9700-9b77814295f1"

@OptIn(ExperimentalTestApi::class)
class PhotoCreditsScreenUiTest {

    private val unread = unreadSource(UNREAD_KEY)

    private fun shown(vararg sources: org.plantaludum.mobileapp.features.credits.domain.PhotoSource) =
        PhotoCreditsState(isLoading = false, sources = sources.toList())

    private fun pageTest(
        state: PhotoCreditsState,
        check: ComposeUiTest.(texts: PhotoCreditsTexts, actions: List<PhotoCreditsAction>) -> Unit,
    ) = runComposeUiTest {
        val texts = PhotoCreditsTexts()
        val actions = mutableListOf<PhotoCreditsAction>()
        setContent {
            texts.Read()
            // A short list is at its end as soon as it is shown: that signal is not a tap.
            PlantaludumTheme { PhotoCreditsScreen(state, onAction = { if (it != PhotoCreditsAction.OnNearEnd) actions += it }) }
        }
        check(texts, actions)
    }

    /** The page over its view model and [repository], with [browser] in place of the browser. */
    private fun rootTest(
        repository: FakePhotoSourcesRepository,
        browser: RecordingUriHandler = RecordingUriHandler(),
        check: ComposeUiTest.(texts: PhotoCreditsTexts) -> Unit,
    ) = runComposeUiTest {
        val texts = PhotoCreditsTexts()
        val viewModel = PhotoCreditsViewModel(repository)
        setContent {
            texts.Read()
            CompositionLocalProvider(LocalUriHandler provides browser) {
                PlantaludumTheme { PhotoCreditsScreenRoot(viewModel = viewModel) }
            }
        }
        waitForIdle()
        check(texts)
    }

    @Test
    fun thePageIsTitledAndItsBackControlIsLabelled() = pageTest(shown(inaturalist)) { texts, actions ->
        onNodeWithText(texts.title).assertIsDisplayed()

        onNodeWithContentDescription(texts.back).assertHasClickAction().performClick()
        assertEquals(listOf<PhotoCreditsAction>(PhotoCreditsAction.OnBackClick), actions)
    }

    @Test
    fun theExplanationNamesTheGbifNetworkTheFiveLicencesAndWhereTheAuthorIsShown() = pageTest(shown(inaturalist)) { texts, _ ->
        texts.explanation.forEach { onNodeWithText(it).assertIsDisplayed() }

        assertTrue("GBIF" in texts.explanation[0])
        assertTrue(Regex("CC0, CC BY, CC BY-NC, CC BY-SA (or|ou) CC BY-NC-SA").containsMatchIn(texts.explanation[1]), texts.explanation[1])
        assertFalse(SemanticsActions.OnClick in onNodeWithTag(PHOTO_CREDITS_EXPLANATION_TAG).fetchSemanticsNode().config)
    }

    @Test
    fun theTitleAndThePublisherOfASourceAreShownAsTheServerGivesThem() = pageTest(shown(inaturalist)) { texts, _ ->
        onNodeWithText(texts.sources).assertIsDisplayed()
        onNodeWithText("iNaturalist Research-grade Observations").assertIsDisplayed()
        onNodeWithText("iNaturalist.org · CC BY-NC").assertIsDisplayed()
    }

    @Test
    fun theGbifEntryIsAnEntryThatOpensGbif() = pageTest(shown(inaturalist)) { texts, actions ->
        val entry = onNodeWithTag(PHOTO_CREDITS_GBIF_TAG).assertIsDisplayed().assertHasClickAction()
        assertEquals(listOf("GBIF.org", texts.gbifLine), entry.spoken())

        entry.performClick()
        assertEquals(listOf<PhotoCreditsAction>(PhotoCreditsAction.OnGbifClick), actions)
    }

    @Test
    fun aScreenReaderReadsTheTitleThePublisherAndTheLicenceOfASourceAsAnEntryThatCanBeUsed() = pageTest(shown(inaturalist)) { _, actions ->
        val entry = onNodeWithTag(photoSourceTag(INATURALIST_KEY)).assertIsDisplayed().assertHasClickAction()
        assertEquals(listOf("iNaturalist Research-grade Observations", "iNaturalist.org · CC BY-NC"), entry.spoken())
        assertEquals(Role.Button, entry.fetchSemanticsNode().config.getOrNull(SemanticsProperties.Role))

        entry.performClick()
        assertEquals(listOf<PhotoCreditsAction>(PhotoCreditsAction.OnSourceClick(INATURALIST_URL)), actions)
    }

    @Test
    fun aSourceWithoutATitleIsShownAsAGbifDatasetWithItsKeyOnly() = pageTest(shown(inaturalist, unread)) { texts, actions ->
        assertTrue(texts.untitled.endsWith(UNREAD_KEY) && texts.untitled.startsWith("G") || texts.untitled.startsWith("Jeu"), texts.untitled)
        val entry = onNodeWithTag(photoSourceTag(UNREAD_KEY)).assertIsDisplayed()
        assertEquals(listOf(texts.untitled), entry.spoken())

        entry.performClick()
        assertEquals(listOf<PhotoCreditsAction>(PhotoCreditsAction.OnSourceClick("https://www.gbif.org/dataset/$UNREAD_KEY")), actions)
    }

    @Test
    fun theLoadingIsAnnouncedUnderTheExplanation() = pageTest(PhotoCreditsState(isLoading = true)) { texts, _ ->
        onNodeWithTag(PHOTO_CREDITS_EXPLANATION_TAG).assertIsDisplayed()
        onNodeWithTag(PHOTO_CREDITS_GBIF_TAG).assertIsDisplayed()
        assertEquals(listOf(texts.loading), onNodeWithTag(LIST_LOADING_TAG).spoken())
        assertTrue(onNodeWithTag(PHOTO_CREDITS_EXPLANATION_TAG).top() < onNodeWithTag(LIST_LOADING_TAG).top())
    }

    @Test
    fun withoutNetworkTheExplanationStaysAndTheListIsReplacedByAnErrorWithRetry() =
        pageTest(PhotoCreditsState(isLoading = false, failure = LoadFailure.NO_CONNECTION)) { texts, actions ->
            texts.explanation.forEach { onNodeWithText(it).assertIsDisplayed() }
            onNodeWithTag(PHOTO_CREDITS_GBIF_TAG).assertIsDisplayed()
            onNodeWithTag(PHOTO_CREDITS_ERROR_TAG).assertIsDisplayed()
            onNodeWithText(texts.errorTitle).assertIsDisplayed()
            onNodeWithText(texts.errorConnection).assertIsDisplayed()

            onNodeWithTag(LIST_RETRY_TAG).assertHasClickAction().performClick()
            assertEquals(listOf<PhotoCreditsAction>(PhotoCreditsAction.OnRetryClick), actions)
        }

    @Test
    fun anAnswerThatIsAnErrorShowsTheMessageAndRetryWithoutBlamingTheConnection() =
        pageTest(PhotoCreditsState(isLoading = false, failure = LoadFailure.OTHER)) { texts, _ ->
            onNodeWithText(texts.errorTitle).assertIsDisplayed()
            onNodeWithText(texts.errorOther).assertIsDisplayed()
            onNodeWithText(texts.errorConnection).assertDoesNotExist()
            onNodeWithTag(LIST_RETRY_TAG).assertHasClickAction()
        }

    @Test
    fun noSourceSaysThatNoneIsAvailableYetWithoutAnError() = pageTest(shown()) { texts, _ ->
        assertEquals(listOf(texts.empty), onNodeWithTag(PHOTO_CREDITS_EMPTY_TAG).assertIsDisplayed().spoken())
        onNodeWithTag(PHOTO_CREDITS_ERROR_TAG).assertDoesNotExist()
        onNodeWithTag(LIST_RETRY_TAG).assertDoesNotExist()
    }

    @Test
    fun aFailedNextPageKeepsTheSourcesWithARetryUnderThem() =
        pageTest(shown(inaturalist, unread).copy(hasNextPageFailed = true)) { _, actions ->
            onNodeWithTag(photoSourceTag(INATURALIST_KEY)).assertIsDisplayed()

            onNodeWithTag(LIST_NEXT_PAGE_RETRY_TAG).assertHasClickAction().performClick()
            assertTrue(PhotoCreditsAction.OnRetryNextPageClick in actions)
        }

    @Test
    fun aTapOnASourceOpensItsAddressInTheBrowserAndTheGbifEntryOpensGbif() {
        val browser = RecordingUriHandler()
        rootTest(FakePhotoSourcesRepository(listOf(inaturalist, unread)), browser) {
            onNodeWithTag(photoSourceTag(INATURALIST_KEY)).performClick()
            onNodeWithTag(photoSourceTag(UNREAD_KEY)).performClick()
            onNodeWithTag(PHOTO_CREDITS_GBIF_TAG).performClick()

            assertEquals(listOf(INATURALIST_URL, "https://www.gbif.org/dataset/$UNREAD_KEY", GBIF_URL), browser.opened)
            // The app stays on the page.
            onNodeWithTag(photoSourceTag(INATURALIST_KEY)).assertIsDisplayed()
        }
    }

    @Test
    fun theEndOfTheListAddsTheNextSources() {
        val repository = FakePhotoSourcesRepository(numberedSources(120))
        rootTest(repository) {
            assertEquals(listOf(0), repository.askedPages)

            // 3 fixed items precede the sources.
            onNodeWithTag(PHOTO_CREDITS_LIST_TAG).performScrollToIndex(3 + 49)
            waitForIdle()

            assertEquals(listOf(0, 1), repository.askedPages)
            onNodeWithTag(PHOTO_CREDITS_LIST_TAG).performScrollToIndex(3 + 60)
            onNodeWithTag(photoSourceTag("key-61")).assertIsDisplayed()
        }
    }

    @Test
    fun retryAfterAMissingConnectionListsTheSources() {
        val repository = FakePhotoSourcesRepository(listOf(inaturalist)).apply { failingPages[0] = DataError.Remote.NO_INTERNET }
        rootTest(repository) {
            onNodeWithTag(PHOTO_CREDITS_ERROR_TAG).assertIsDisplayed()
            onNodeWithTag(photoSourceTag(INATURALIST_KEY)).assertDoesNotExist()

            repository.failingPages.clear()
            onNodeWithTag(LIST_RETRY_TAG).performClick()
            waitForIdle()

            onNodeWithTag(photoSourceTag(INATURALIST_KEY)).assertIsDisplayed()
            onNodeWithTag(PHOTO_CREDITS_ERROR_TAG).assertDoesNotExist()
        }
    }
}
