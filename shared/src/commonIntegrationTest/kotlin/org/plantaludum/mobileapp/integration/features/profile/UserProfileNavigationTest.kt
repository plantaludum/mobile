package org.plantaludum.mobileapp.integration.features.profile

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import org.plantaludum.mobileapp.app.shell.AppShell
import org.plantaludum.mobileapp.features.explore.presentation.feed.components.QUIZ_CARD_AUTHOR_TAG
import org.plantaludum.mobileapp.features.profile.presentation.components.PROFILE_FINISHED_GAMES_TAG
import org.plantaludum.mobileapp.features.profile.presentation.components.profileQuizTag
import org.plantaludum.mobileapp.features.profile.presentation.publicquizzes.PUBLIC_QUIZZES_USERNAME_TAG
import org.plantaludum.mobileapp.features.profile.presentation.publicquizzes.publicQuizTag
import org.plantaludum.mobileapp.features.profile.presentation.user.USER_PROFILE_GONE_BACK_TAG
import org.plantaludum.mobileapp.features.profile.presentation.user.USER_PROFILE_GONE_TAG
import org.plantaludum.mobileapp.features.profile.presentation.user.USER_PROFILE_QUIZZES_TITLE_TAG
import org.plantaludum.mobileapp.features.`quiz-detail`.presentation.QUIZ_DETAIL_AUTHOR_TAG
import org.plantaludum.mobileapp.integration.harness.IntegrationTestScope
import org.plantaludum.mobileapp.integration.harness.PUBLIC_QUIZZES_SIZE
import org.plantaludum.mobileapp.integration.harness.Reply
import org.plantaludum.mobileapp.integration.harness.integrationTest
import org.plantaludum.mobileapp.integration.harness.pageJson
import org.plantaludum.mobileapp.integration.harness.publicQuizzesPath
import org.plantaludum.mobileapp.integration.harness.quizJson
import org.plantaludum.mobileapp.integration.harness.userProfileGoneReplies
import org.plantaludum.mobileapp.integration.harness.userProfileReplies
import plantaludum.shared.generated.resources.Res
import plantaludum.shared.generated.resources.favorites_cd_back
import plantaludum.shared.generated.resources.profile_account_gone
import plantaludum.shared.generated.resources.profile_cd_back
import plantaludum.shared.generated.resources.profile_public_quizzes_count
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

private const val AUTHOR = "author-1"

// The name on the card is the one the quiz was listed with; the account has been renamed since.
private const val NAME_ON_CARD = "flora_montana"
private const val NAME = "flora_alpina"

private const val FEED_PATH = "/api/v1/feed?page=0&size=20&includeTaxon=true&includeTaxonPreview=true&includeAuthor=true"

// Without species: the feed caches each species with its taxon, which this scenario is not about.
private const val FEED_JSON = """{"items":[{"type":"QUIZ","quiz":{
  "id":"q1","name":"Fleurs des Alpes","type":"USER_REGISTERED","visibility":"GLOBAL",
  "createdAt":"1969-12-01T10:00:00","updatedAt":"1969-12-31T10:00:00",
  "author":"$AUTHOR","authorName":"$NAME_ON_CARD",
  "species":[]
}}],"page":0,"size":20,"totalElements":1,"totalPages":1}"""

private const val DETAIL_PATH = "/api/v1/quizzes/q2/detail"

private const val DETAIL_JSON = """{
  "id":"q2", "name":"Arbres des parcs", "type":"USER_REGISTERED", "visibility":"GLOBAL",
  "createdAt":"1969-12-01T10:00:00", "authorId":"$AUTHOR", "authorName":"$NAME",
  "species":[
    {"taxonId":"1","observationsStatus":"UNAVAILABLE","observations":[]},
    {"taxonId":"2","observationsStatus":"UNAVAILABLE","observations":[]},
    {"taxonId":"3","observationsStatus":"UNAVAILABLE","observations":[]},
    {"taxonId":"4","observationsStatus":"UNAVAILABLE","observations":[]}
  ]
}"""

@OptIn(ExperimentalTestApi::class)
class UserProfileNavigationTest {

    private val alps = quizJson("q1", "Fleurs des Alpes")
    private val parks = quizJson("q2", "Arbres des parcs")
    private val profile = userProfileReplies(AUTHOR, NAME, completedGameCount = 318, quizzes = listOf(alps, parks), quizTotal = 2)

    @Test
    fun aGuestOpensTheProfileOfAnAuthorItsPublicQuizzesAQuizThenTheProfileAgainAndGoesBack() = integrationTest(
        *(
            listOf(Reply(FEED_PATH, FEED_JSON)) +
                profile +
                Reply(publicQuizzesPath(AUTHOR, PUBLIC_QUIZZES_SIZE), pageJson(listOf(alps, parks))) +
                Reply(DETAIL_PATH, DETAIL_JSON) +
                // The profile opened from the detail is a new screen, which asks everything again.
                profile
            ).toTypedArray(),
    ) {
        app.storeConsent(true)
        setScreen { AppShell() }

        awaitTag(QUIZ_CARD_AUTHOR_TAG)
        onNodeWithTag(QUIZ_CARD_AUTHOR_TAG).performClick()

        awaitText(NAME)
        awaitFigure(PROFILE_FINISHED_GAMES_TAG, "318")
        awaitTag(profileQuizTag("q2"))
        onNodeWithTag(USER_PROFILE_QUIZZES_TITLE_TAG).performScrollTo()
        awaitText(label(Res.string.profile_public_quizzes_count).replace("%1\$d", "2"))
        awaitCalls(4)

        onNodeWithTag(USER_PROFILE_QUIZZES_TITLE_TAG).performClick()
        awaitTag(publicQuizTag("q1"))
        onNodeWithTag(PUBLIC_QUIZZES_USERNAME_TAG, useUnmergedTree = true).assertIsDisplayed()
        awaitText(NAME)
        awaitCalls(5)

        onNodeWithTag(publicQuizTag("q2")).performClick()
        awaitTag(QUIZ_DETAIL_AUTHOR_TAG)
        awaitCalls(6)

        onNodeWithTag(QUIZ_DETAIL_AUTHOR_TAG).performClick()
        awaitFigure(PROFILE_FINISHED_GAMES_TAG, "318")
        awaitCalls(9)

        // Back unwinds one screen at a time, and a screen shown again asks nothing: it kept its content.
        val profileBack = label(Res.string.profile_cd_back)
        onNodeWithContentDescription(profileBack).performClick()
        awaitNoTag(PROFILE_FINISHED_GAMES_TAG)
        awaitTag(QUIZ_DETAIL_AUTHOR_TAG)
        onNodeWithContentDescription(label(Res.string.favorites_cd_back)).performClick()
        awaitNoTag(QUIZ_DETAIL_AUTHOR_TAG)
        awaitTag(publicQuizTag("q2"))
        onNodeWithContentDescription(profileBack).performClick()
        awaitNoTag(publicQuizTag("q2"))
        awaitFigure(PROFILE_FINISHED_GAMES_TAG, "318")
        onNodeWithContentDescription(profileBack).performClick()
        awaitNoTag(PROFILE_FINISHED_GAMES_TAG)
        awaitTag(QUIZ_CARD_AUTHOR_TAG)
        awaitCalls(9)

        val screens = listOf(
            "explore", "user_profile", "public_quizzes", "quiz_detail", "user_profile",
            "quiz_detail", "public_quizzes", "user_profile", "explore",
        )
        waitUntil { app.analytics.screens.size >= screens.size }
        assertEquals(screens, app.analytics.screens)
        // Neither the id nor a name of the author leaves the device.
        val sent = app.analytics.calls.toString()
        listOf(AUTHOR, NAME, NAME_ON_CARD).forEach { assertFalse(it in sent, "$it in $sent") }
    }

    @Test
    fun anAuthorWhoseAccountNoLongerExistsShowsTheMessageAndBackReturnsToTheFeed() = integrationTest(
        *(listOf(Reply(FEED_PATH, FEED_JSON)) + userProfileGoneReplies(AUTHOR)).toTypedArray(),
    ) {
        setScreen { AppShell() }

        awaitTag(QUIZ_CARD_AUTHOR_TAG)
        onNodeWithTag(QUIZ_CARD_AUTHOR_TAG).performClick()

        awaitText(Res.string.profile_account_gone)
        onNodeWithTag(USER_PROFILE_GONE_TAG).assertIsDisplayed()
        // Nothing of the account is shown, not even the name that was tapped.
        waitUntil { onAllNodesWithText(NAME_ON_CARD).fetchSemanticsNodes().isEmpty() }
        awaitCalls(4)

        onNodeWithTag(USER_PROFILE_GONE_BACK_TAG).performClick()

        awaitTag(QUIZ_CARD_AUTHOR_TAG)
        awaitText("Fleurs des Alpes")
        waitUntil { onAllNodesWithTag(USER_PROFILE_GONE_TAG).fetchSemanticsNodes().isEmpty() }
        awaitCalls(4)
    }

    private fun IntegrationTestScope.awaitNoTag(tag: String) = waitUntil { onAllNodesWithTag(tag).fetchSemanticsNodes().isEmpty() }

    private fun IntegrationTestScope.awaitTag(tag: String) = waitUntil { onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty() }
}
