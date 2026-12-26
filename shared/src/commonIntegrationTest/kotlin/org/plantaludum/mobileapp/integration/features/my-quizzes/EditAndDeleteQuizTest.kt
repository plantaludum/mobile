package org.plantaludum.mobileapp.integration.features.`my-quizzes`

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import kotlinx.serialization.json.Json
import org.plantaludum.mobileapp.app.shell.AppShell
import org.plantaludum.mobileapp.app.shell.drawer.DRAWER_MY_QUIZZES_TAG
import org.plantaludum.mobileapp.config.BuildKonfig
import org.plantaludum.mobileapp.core.ui.components.DELETE_QUIZ_CONFIRM_TAG
import org.plantaludum.mobileapp.features.explore.presentation.feed.FEED_MENU_TAG
import org.plantaludum.mobileapp.features.`my-quizzes`.presentation.components.myQuizTag
import org.plantaludum.mobileapp.features.`quiz-detail`.presentation.QUIZ_DETAIL_EDIT_TAG
import org.plantaludum.mobileapp.features.`quiz-detail`.presentation.QUIZ_DETAIL_MENU_TAG
import org.plantaludum.mobileapp.integration.harness.FEED_PATH
import org.plantaludum.mobileapp.integration.harness.IntegrationTestScope
import org.plantaludum.mobileapp.integration.harness.OwnQuiz
import org.plantaludum.mobileapp.integration.harness.PROFILE_QUIZZES_SIZE
import org.plantaludum.mobileapp.integration.harness.Reply
import org.plantaludum.mobileapp.integration.harness.authorQuizzesPath
import org.plantaludum.mobileapp.integration.harness.integrationTest
import org.plantaludum.mobileapp.integration.harness.pageJson
import org.plantaludum.mobileapp.integration.harness.quizJson
import org.plantaludum.mobileapp.integration.harness.quizPath
import org.plantaludum.mobileapp.integration.harness.shellSyncReplies
import plantaludum.shared.generated.resources.Res
import plantaludum.shared.generated.resources.delete_quiz_done
import plantaludum.shared.generated.resources.edit_action_save
import plantaludum.shared.generated.resources.favorites_cd_back
import kotlin.test.Test
import kotlin.test.assertEquals

private const val USER = "u1"

class EditAndDeleteQuizTest {

    private val before = OwnQuiz("q1", "Alpine flowers", USER)
    private val after = OwnQuiz("q1", "Meadow flowers", USER)
    private val other = quizJson("q2", "Ferns")

    private fun listReply(vararg quizzes: String) = Reply(authorQuizzesPath(USER, size = 20), pageJson(quizzes.toList()))

    /** The section of the profile, read again after each change. */
    private fun previewReply(vararg quizzes: String) =
        Reply(authorQuizzesPath(USER, PROFILE_QUIZZES_SIZE), pageJson(quizzes.toList(), size = PROFILE_QUIZZES_SIZE))

    @Test
    fun theAuthorRenamesAQuizFromItsDetailThenDeletesItByASwipe() {
        val renamed = quizJson("q1", "Meadow flowers")
        integrationTest(
            Reply(FEED_PATH, pageJson(emptyList())),
            listReply(quizJson("q1", "Alpine flowers"), other),
            before.detailReply(),
            *before.editFormReplies().toTypedArray(),
            after.savedReply(),
            previewReply(renamed, other),
            after.detailReply(),
            listReply(renamed, other),
            after.deletedReply(),
            previewReply(other),
            ambient = shellSyncReplies(USER),
        ) {
            app.signIn(USER, username = "alex")
            setScreen { AppShell() }
            awaitTag(FEED_MENU_TAG)
            onNodeWithTag(FEED_MENU_TAG).performClick()
            awaitTag(DRAWER_MY_QUIZZES_TAG)
            onNodeWithTag(DRAWER_MY_QUIZZES_TAG).performClick()

            awaitTag(myQuizTag("q1"))
            onNodeWithTag(myQuizTag("q1")).performClick()
            awaitTag(QUIZ_DETAIL_MENU_TAG)
            onNodeWithTag(QUIZ_DETAIL_MENU_TAG).performClick()
            awaitTag(QUIZ_DETAIL_EDIT_TAG)
            onNodeWithTag(QUIZ_DETAIL_EDIT_TAG).performClick()

            waitUntil { onAllNodes(hasSetTextAction()).fetchSemanticsNodes().isNotEmpty() }
            onNode(hasSetTextAction()).performTextReplacement("Meadow flowers")
            onNodeWithText(label(Res.string.edit_action_save)).performClick()

            awaitTag(QUIZ_DETAIL_MENU_TAG)
            awaitText("Meadow flowers")
            assertEquals(
                Json.parseToJsonElement(
                    """{"name":"Meadow flowers","visibility":"PRIVATE","species":[{"taxonId":"1","observationIds":[71]},""" +
                        """{"taxonId":"2","observationIds":[]},{"taxonId":"3","observationIds":[]},{"taxonId":"4","observationIds":[]}]}""",
                ),
                Json.parseToJsonElement(api.bodies[api.calls.indexOf(route("PUT"))]),
            )

            // The form left the stack: one step back shows the list, with the new name.
            onNodeWithContentDescription(label(Res.string.favorites_cd_back)).performClick()
            awaitTag(myQuizTag("q1"))
            awaitText("Meadow flowers")

            onNodeWithTag(myQuizTag("q1")).performTouchInput { swipeLeft() }
            awaitTag(DELETE_QUIZ_CONFIRM_TAG)
            assertEquals(0, api.calls.count { it == route("DELETE") })
            onNodeWithTag(DELETE_QUIZ_CONFIRM_TAG).performClick()

            waitUntil { onAllNodesWithTag(myQuizTag("q1")).fetchSemanticsNodes().isEmpty() }
            onNodeWithTag(myQuizTag("q2")).assertIsDisplayed()
            awaitText(label(Res.string.delete_quiz_done).replace("%1\$s", "Meadow flowers"))
            awaitCalls(11)
            assertEquals(1, api.calls.count { it == route("DELETE") })
        }
    }

    private fun route(method: String) = "$method ${BuildKonfig.API_BASE_URL.trimEnd('/')}${quizPath("q1")}"

    private fun IntegrationTestScope.awaitTag(tag: String) {
        waitUntil { onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty() }
        onNodeWithTag(tag).assertIsDisplayed()
    }
}
