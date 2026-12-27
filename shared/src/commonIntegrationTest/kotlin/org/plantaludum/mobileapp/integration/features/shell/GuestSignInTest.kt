package org.plantaludum.mobileapp.integration.features.shell

import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import org.plantaludum.mobileapp.app.AppNavHost
import org.plantaludum.mobileapp.app.Route
import org.plantaludum.mobileapp.app.shell.TopLevelDestination
import org.plantaludum.mobileapp.features.explore.presentation.feed.FEED_LIST_TAG
import org.plantaludum.mobileapp.features.profile.presentation.components.PROFILE_LOG_IN_TAG
import org.plantaludum.mobileapp.features.`quiz-play`.presentation.games.GAMES_LIST_TAG
import org.plantaludum.mobileapp.features.`quiz-play`.presentation.games.components.GAMES_FAVORITES_TITLE_TAG
import org.plantaludum.mobileapp.integration.harness.Reply
import org.plantaludum.mobileapp.integration.harness.integrationTest
import org.plantaludum.mobileapp.integration.harness.pageJson
import org.plantaludum.mobileapp.integration.harness.tapTab
import plantaludum.shared.generated.resources.Res
import plantaludum.shared.generated.resources.profile_guest_name
import kotlin.test.Test
import kotlin.test.assertTrue

private const val LIKED_QUIZZES_PATH =
    "/api/v1/quizzes/search?sort=LIKED_AT&direction=DESC&page=0&size=20&includeTaxonPreview=true&includeTaxon=true&includeAuthor=true&liked=true"

private const val LIKE_JSON = """{"id":"like-1","userId":"$NEW_ACCOUNT","quizId":"favorite","likedAt":"1970-01-01T00:00:00Z"}"""

/** A sign-in made inside the main area, over the production navigation that builds the shell again. */
class GuestSignInTest {

    @Test
    fun aGuestWhoLogsInFromTheProfileSeesTheProfileOfTheAccountAndEveryTabStartsAgain() =
        integrationTest(
            // The feed is asked once for the guest and once for the account.
            longFeedReply(),
            longFeedReply(),
            acceptedConsentReply(),
            Reply("/api/v1/quiz-likes", LIKE_JSON, status = HttpStatusCode.Created, method = HttpMethod.Post),
            // The favorites screen left open asks for the favorites of the account when it sees the
            // sign-in before the new shell replaces it, which depends on the device.
            ambient = signedInReplies(NEW_ACCOUNT) + Reply(LIKED_QUIZZES_PATH, pageJson(emptyList())),
        ) {
            app.storeConsent(true)
            storeFavorite()
            setScreen { AppNavHost(startDestination = Route.Main()) }
            awaitTag(FEED_LIST_TAG)
            // An inner screen left open in Games, which the new shell must not show again.
            tapTab(TopLevelDestination.Games)
            awaitTag(GAMES_FAVORITES_TITLE_TAG)
            onNodeWithTag(GAMES_FAVORITES_TITLE_TAG).performClick()
            awaitNoTag(GAMES_LIST_TAG)
            tapTab(TopLevelDestination.Profile)
            awaitText(Res.string.profile_guest_name)

            acceptSignIn()
            onNodeWithTag(PROFILE_LOG_IN_TAG).performScrollTo().performClick()

            awaitProfileOfTheNewAccount()
            tapTab(TopLevelDestination.Games)
            awaitTag(GAMES_LIST_TAG)
            tapTab(TopLevelDestination.Explore)
            awaitTag(FEED_LIST_TAG)
            awaitCalls(4)
            // The favorite of the guest joined the account.
            assertTrue("\"favorite\"" in api.bodies[api.calls.indexOfFirst { it.startsWith("POST") && it.endsWith("/quiz-likes") }])
        }

    @Test
    fun aGuestWhoLogsInFromTheSettingsSeesTheProfileOfTheAccount() =
        integrationTest(longFeedReply(), longFeedReply(), acceptedConsentReply(), ambient = signedInReplies(NEW_ACCOUNT)) {
            app.storeConsent(true)
            setScreen { AppNavHost(startDestination = Route.Main()) }
            awaitTag(FEED_LIST_TAG)

            logInFromTheSettings()

            awaitProfileOfTheNewAccount()
            tapTab(TopLevelDestination.Explore)
            awaitTag(FEED_LIST_TAG)
            awaitCalls(3)
        }
}
