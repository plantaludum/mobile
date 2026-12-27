package org.plantaludum.mobileapp.integration.features.shell

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import org.plantaludum.mobileapp.app.shell.AppShell
import org.plantaludum.mobileapp.app.shell.TopLevelDestination
import org.plantaludum.mobileapp.features.explore.presentation.feed.FEED_LIST_TAG
import org.plantaludum.mobileapp.features.profile.presentation.components.PROFILE_CREATE_ACCOUNT_TAG
import org.plantaludum.mobileapp.features.profile.presentation.components.PROFILE_CREATE_QUIZ_TAG
import org.plantaludum.mobileapp.features.profile.presentation.components.PROFILE_EDIT_TAG
import org.plantaludum.mobileapp.features.profile.presentation.components.PROFILE_GAME_HISTORY_TITLE_TAG
import org.plantaludum.mobileapp.features.profile.presentation.components.PROFILE_LOG_IN_TAG
import org.plantaludum.mobileapp.features.`quiz-detail`.presentation.QUIZ_DETAIL_AUTHOR_TAG
import org.plantaludum.mobileapp.features.`quiz-play`.presentation.history.HISTORY_LIST_TAG
import org.plantaludum.mobileapp.features.`quiz-play`.presentation.history.components.pastGameTag
import org.plantaludum.mobileapp.integration.harness.IntegrationTestScope
import org.plantaludum.mobileapp.integration.harness.Reply
import org.plantaludum.mobileapp.integration.harness.awaitNoNavigationBar
import org.plantaludum.mobileapp.integration.harness.awaitSelectedTab
import org.plantaludum.mobileapp.integration.harness.finishedGamesPath
import org.plantaludum.mobileapp.integration.harness.gameJson
import org.plantaludum.mobileapp.integration.harness.integrationTest
import org.plantaludum.mobileapp.integration.harness.pageJson
import org.plantaludum.mobileapp.integration.harness.tapTab
import plantaludum.shared.generated.resources.Res
import plantaludum.shared.generated.resources.create_action_publish
import plantaludum.shared.generated.resources.create_species_add
import plantaludum.shared.generated.resources.favorites_cd_back
import plantaludum.shared.generated.resources.profile_cd_back
import plantaludum.shared.generated.resources.profile_guest_name
import plantaludum.shared.generated.resources.select_add_action
import kotlin.test.Test
import kotlin.test.assertEquals

private const val USER = "u1"
private const val NEW_QUIZ_NAME = "Fougères"

/** Four species, the fewest that a quiz may have. */
private val SPECIES_PAGE = """{"items":[""" + (1..4).joinToString(",") {
    """{"id":"$it","scientificName":"Polystichum $it","scientificNameFull":"Polystichum $it","classification":{},"previewStatus":"UNAVAILABLE"}"""
} + """],"page":0,"size":5,"totalElements":4,"totalPages":1}"""

private val CREATED_QUIZ = """{"id":"q30","name":"$NEW_QUIZ_NAME","type":"USER_REGISTERED","visibility":"PRIVATE","author":"$USER",""" +
    """"createdAt":"1970-01-01T00:00:00","updatedAt":"1970-01-01T00:00:00","species":[]}"""

private val CREATED_DETAIL = """{"id":"q30","name":"$NEW_QUIZ_NAME","type":"USER_REGISTERED","visibility":"PRIVATE","authorId":"$USER",""" +
    """"authorName":"alex","createdAt":"1970-01-01T00:00:00","species":[""" +
    (1..4).joinToString(",") { """{"taxonId":"$it","observationsStatus":"UNAVAILABLE","observations":[]}""" } + "]}"

class ProfileTabTest {

    private fun IntegrationTestScope.assertNoBackControl() =
        assertEquals(0, onAllNodesWithContentDescription(label(Res.string.profile_cd_back)).fetchSemanticsNodes().size)

    @Test
    fun aSignedInUserOpensTheProfileOfTheAccountFromTheBar() =
        integrationTest(longFeedReply(), ambient = signedInReplies(USER)) {
            app.signIn(USER, username = "alex")
            setScreen { AppShell() }
            awaitTag(FEED_LIST_TAG)

            tapTab(TopLevelDestination.Profile)

            awaitTag(PROFILE_EDIT_TAG)
            awaitNoTag(FEED_LIST_TAG)
            awaitSelectedTab(TopLevelDestination.Profile)
            awaitNoTag(PROFILE_LOG_IN_TAG)
            assertNoBackControl()
        }

    @Test
    fun aGuestOpensTheGuestProfileFromTheBar() =
        integrationTest(longFeedReply()) {
            app.storeConsent(true)
            setScreen { AppShell() }
            awaitTag(FEED_LIST_TAG)

            tapTab(TopLevelDestination.Profile)

            awaitText(Res.string.profile_guest_name)
            awaitTag(PROFILE_CREATE_ACCOUNT_TAG)
            awaitTag(PROFILE_LOG_IN_TAG)
            awaitNoTag(FEED_LIST_TAG)
            awaitSelectedTab(TopLevelDestination.Profile)
            assertNoBackControl()
            assertEquals(listOf("explore", "profile"), app.analytics.screens)
        }

    @Test
    fun theGameHistoryAndAQuizOpenedFromItKeepProfileSelectedAndBackReturnsToTheProfile() =
        integrationTest(
            longFeedReply(),
            Reply(finishedGamesPath(size = 20), pageJson(listOf(gameJson("g1", quizName = "Prairie")))),
            Reply("/api/v1/quizzes/quiz-g1/detail", CREATED_DETAIL.replace("q30", "quiz-g1")),
            ambient = signedInReplies(USER),
        ) {
            app.signIn(USER, username = "alex")
            setScreen { AppShell() }
            awaitTag(FEED_LIST_TAG)
            tapTab(TopLevelDestination.Profile)
            awaitTag(PROFILE_GAME_HISTORY_TITLE_TAG)
            onNodeWithTag(PROFILE_GAME_HISTORY_TITLE_TAG).performScrollTo().performClick()
            awaitTag(pastGameTag("g1"))
            awaitNoTag(PROFILE_GAME_HISTORY_TITLE_TAG)
            awaitSelectedTab(TopLevelDestination.Profile)

            onNodeWithTag(pastGameTag("g1")).performClick()
            awaitDetailOf(HISTORY_LIST_TAG)
            awaitSelectedTab(TopLevelDestination.Profile)

            onNodeWithContentDescription(label(Res.string.favorites_cd_back)).performClick()
            awaitTag(HISTORY_LIST_TAG)
            awaitNoText(NEW_QUIZ_NAME)
            onNodeWithContentDescription(label(Res.string.profile_cd_back)).performClick()
            awaitTag(PROFILE_GAME_HISTORY_TITLE_TAG)
            awaitNoTag(HISTORY_LIST_TAG)
            awaitSelectedTab(TopLevelDestination.Profile)
        }

    @Test
    fun aQuizCreatedFromTheProfileShowsItsDetailWithProfileSelected() =
        integrationTest(
            longFeedReply(),
            Reply("/api/v1/taxons/search?q=poly&page=0&size=5&includePreview=true", SPECIES_PAGE),
            Reply("/api/v1/quizzes", CREATED_QUIZ, status = HttpStatusCode.Created, method = HttpMethod.Post),
            Reply("/api/v1/quizzes/q30/detail", CREATED_DETAIL),
            ambient = signedInReplies(USER),
        ) {
            app.signIn(USER, username = "alex")
            setScreen { AppShell() }
            awaitTag(FEED_LIST_TAG)
            tapTab(TopLevelDestination.Profile)
            awaitTag(PROFILE_CREATE_QUIZ_TAG)
            onNodeWithTag(PROFILE_CREATE_QUIZ_TAG).performScrollTo().performClick()

            val publish = label(Res.string.create_action_publish)
            awaitText(publish)
            awaitNoNavigationBar()
            onNode(hasSetTextAction()).performTextInput(NEW_QUIZ_NAME)
            onNodeWithText(label(Res.string.create_species_add)).performScrollTo().performClick()
            awaitNoText(publish)
            awaitNoNavigationBar()
            onNode(hasSetTextAction()).performTextInput("poly")
            (1..4).forEach { number ->
                awaitText("Polystichum $number")
                // The keyboard or the action bar may cover the card, so it is not touched.
                onNodeWithText("Polystichum $number").performSemanticsAction(SemanticsActions.OnClick)
            }
            onNodeWithText(label(Res.plurals.select_add_action, 4)).performClick()
            awaitText(publish)
            onNodeWithText(publish).performClick()

            awaitDetailOf(PROFILE_CREATE_QUIZ_TAG)
            awaitSelectedTab(TopLevelDestination.Profile)
            onNodeWithContentDescription(label(Res.string.favorites_cd_back)).performClick()
            awaitTag(PROFILE_EDIT_TAG)
            awaitNoTag(QUIZ_DETAIL_AUTHOR_TAG)
            awaitSelectedTab(TopLevelDestination.Profile)
        }

    /** Waits until the detail of the quiz [NEW_QUIZ_NAME] is shown and the screen [tag] left for it is gone. */
    private fun IntegrationTestScope.awaitDetailOf(tag: String) {
        awaitText(NEW_QUIZ_NAME)
        awaitNoTag(tag)
    }
}
