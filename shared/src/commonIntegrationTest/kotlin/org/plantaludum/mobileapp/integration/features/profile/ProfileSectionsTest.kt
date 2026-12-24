package org.plantaludum.mobileapp.integration.features.profile

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import org.koin.compose.viewmodel.koinViewModel
import org.plantaludum.mobileapp.features.`my-quizzes`.domain.MyQuizzesFilter
import org.plantaludum.mobileapp.features.`my-quizzes`.presentation.MY_QUIZZES_LIST_TAG
import org.plantaludum.mobileapp.features.`my-quizzes`.presentation.MyQuizzesScreenRoot
import org.plantaludum.mobileapp.features.`my-quizzes`.presentation.components.myQuizTag
import org.plantaludum.mobileapp.features.`my-quizzes`.presentation.myQuizzesFilterTag
import org.plantaludum.mobileapp.features.profile.presentation.ProfileScreenRoot
import org.plantaludum.mobileapp.features.profile.presentation.components.PROFILE_FINISHED_GAMES_TAG
import org.plantaludum.mobileapp.features.profile.presentation.components.PROFILE_GAME_HISTORY_TITLE_TAG
import org.plantaludum.mobileapp.features.profile.presentation.components.PROFILE_MY_QUIZZES_TITLE_TAG
import org.plantaludum.mobileapp.features.profile.presentation.components.profileQuizTag
import org.plantaludum.mobileapp.features.`quiz-play`.presentation.history.GameHistoryScreenRoot
import org.plantaludum.mobileapp.features.`quiz-play`.presentation.history.HISTORY_LIST_TAG
import org.plantaludum.mobileapp.features.`quiz-play`.presentation.history.components.pastGameTag
import org.plantaludum.mobileapp.integration.harness.IntegrationTestScope
import org.plantaludum.mobileapp.integration.harness.Reply
import org.plantaludum.mobileapp.integration.harness.accountProfileOffline
import org.plantaludum.mobileapp.integration.harness.accountProfileReplies
import org.plantaludum.mobileapp.integration.harness.authorQuizzesPath
import org.plantaludum.mobileapp.integration.harness.finishedGamesPath
import org.plantaludum.mobileapp.integration.harness.gameJson
import org.plantaludum.mobileapp.integration.harness.integrationTest
import org.plantaludum.mobileapp.integration.harness.pageJson
import org.plantaludum.mobileapp.integration.harness.profileSectionReplies
import org.plantaludum.mobileapp.integration.harness.profileSectionsOffline
import org.plantaludum.mobileapp.integration.harness.quizJson
import plantaludum.shared.generated.resources.Res
import plantaludum.shared.generated.resources.history_quiz_unavailable
import plantaludum.shared.generated.resources.profile_cd_back
import plantaludum.shared.generated.resources.profile_my_quizzes_count
import plantaludum.shared.generated.resources.profile_stale
import kotlin.test.Test

private const val USER = "user-a"

private enum class Shown { PROFILE, MY_QUIZZES, GAME_HISTORY }

@OptIn(ExperimentalTestApi::class)
class ProfileSectionsTest {

    private val meadow = quizJson("q1", "Fleurs des prés")
    private val orchids = quizJson("q2", "Orchidées", visibility = "PRIVATE")
    private val ferns = quizJson("q3", "Fougères", visibility = "UNLISTED")
    private val played = gameJson("g1", quizName = "Arbres du parc")
    private val gone = gameJson("g2", quizName = null)

    private val profile = accountProfileReplies(USER, "alex", completedGameCount = 2) +
        profileSectionReplies(USER, quizzes = listOf(meadow, orchids, ferns), games = listOf(played, gone))

    @Test
    fun aSignedInUserSeesBothSectionsOpensTheirScreensThenKeepsThemWithoutNetwork() {
        var shown by mutableStateOf(Shown.PROFILE)
        var opening by mutableIntStateOf(0)
        integrationTest(
            *(
                profile +
                    Reply(authorQuizzesPath(USER, size = 20), pageJson(listOf(meadow, orchids, ferns))) +
                    Reply(authorQuizzesPath(USER, size = 20, visibility = "PRIVATE"), pageJson(listOf(orchids))) +
                    // Coming back to the profile asks for everything again.
                    profile +
                    Reply(finishedGamesPath(size = 20), pageJson(listOf(played, gone))) +
                    accountProfileOffline() + profileSectionsOffline(USER)
                ).toTypedArray(),
        ) {
            app.signIn(USER, username = "alex")
            setScreen {
                when (shown) {
                    // A new key gives a new ViewModel, as after a relaunch of the app.
                    Shown.PROFILE -> ProfileScreenRoot(
                        onOpenMyQuizzes = { shown = Shown.MY_QUIZZES },
                        onOpenGameHistory = { shown = Shown.GAME_HISTORY },
                        viewModel = koinViewModel(key = "profile-$opening"),
                    )
                    Shown.MY_QUIZZES -> MyQuizzesScreenRoot(onBack = { shown = Shown.PROFILE })
                    Shown.GAME_HISTORY -> GameHistoryScreenRoot(onBack = { shown = Shown.PROFILE })
                }
            }

            awaitText("alex")
            awaitBothSections()
            awaitCalls(4)

            onNodeWithTag(PROFILE_MY_QUIZZES_TITLE_TAG).performScrollTo().performClick()
            awaitQuiz("q1")
            awaitQuiz("q2")
            awaitQuiz("q3")
            onNodeWithTag(myQuizzesFilterTag(MyQuizzesFilter.PRIVATE)).performClick()
            waitUntil { onAllNodesWithTag(myQuizTag("q1")).fetchSemanticsNodes().isEmpty() }
            awaitQuiz("q2")
            waitUntil { onAllNodesWithTag(myQuizTag("q3")).fetchSemanticsNodes().isEmpty() }
            awaitCalls(6)

            onNodeWithContentDescription(label(Res.string.profile_cd_back)).performClick()
            awaitBothSections()
            awaitCalls(10)

            onNodeWithTag(PROFILE_GAME_HISTORY_TITLE_TAG).performScrollTo().performClick()
            waitUntil { onAllNodesWithTag(HISTORY_LIST_TAG).fetchSemanticsNodes().isNotEmpty() }
            awaitGame("g1")
            awaitGame("g2")
            awaitText("Arbres du parc")
            awaitText(Res.string.history_quiz_unavailable)
            awaitCalls(11)

            // The network is lost and the app is opened again: both sections stay.
            opening++
            onNodeWithContentDescription(label(Res.string.profile_cd_back)).performClick()
            awaitText(Res.string.profile_stale)
            awaitBothSections()
            awaitCalls(15)
        }
    }

    private fun IntegrationTestScope.awaitBothSections() {
        awaitFigure(PROFILE_FINISHED_GAMES_TAG, "2")
        awaitTag(PROFILE_MY_QUIZZES_TITLE_TAG)
        onNodeWithTag(PROFILE_MY_QUIZZES_TITLE_TAG).performScrollTo()
        awaitText(label(Res.string.profile_my_quizzes_count).replace("%1\$d", "3"))
        awaitTag(profileQuizTag("q1"))
        awaitTag(pastGameTag("g2"))
        // The carousel scrolls sideways: scrolling to a card would not bring it into the screen.
        // Its section sits just above the games, so the last game brings both into view.
        onNodeWithTag(pastGameTag("g2")).performScrollTo().assertIsDisplayed()
        onNodeWithTag(pastGameTag("g1")).assertIsDisplayed()
        onNodeWithTag(profileQuizTag("q1")).assertIsDisplayed()
    }

    private fun IntegrationTestScope.awaitTag(tag: String) = waitUntil { onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty() }

    private fun IntegrationTestScope.awaitQuiz(id: String) {
        waitUntil { onAllNodesWithTag(MY_QUIZZES_LIST_TAG).fetchSemanticsNodes().isNotEmpty() }
        waitUntil {
            runCatching { onNodeWithTag(MY_QUIZZES_LIST_TAG).performScrollToNode(hasTestTag(myQuizTag(id))) }.isSuccess
        }
        onNodeWithTag(myQuizTag(id)).assertIsDisplayed()
    }

    private fun IntegrationTestScope.awaitGame(id: String) {
        waitUntil {
            runCatching { onNodeWithTag(HISTORY_LIST_TAG).performScrollToNode(hasTestTag(pastGameTag(id))) }.isSuccess
        }
        onNodeWithTag(pastGameTag(id)).assertIsDisplayed()
    }
}
