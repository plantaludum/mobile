package org.plantaludum.mobileapp.integration.features.profile

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.plantaludum.mobileapp.app.shell.AppShell
import org.plantaludum.mobileapp.app.shell.TopLevelDestination
import org.plantaludum.mobileapp.core.data.AccountAvatarSource
import org.plantaludum.mobileapp.core.database.PlantaludumDatabase
import org.plantaludum.mobileapp.core.database.tablesWithRows
import org.plantaludum.mobileapp.features.explore.presentation.feed.FEED_SEARCH_TAG
import org.plantaludum.mobileapp.features.explore.presentation.feed.components.QUIZ_CARD_AUTHOR_TAG
import org.plantaludum.mobileapp.features.profile.presentation.components.PROFILE_EDIT_TAG
import org.plantaludum.mobileapp.features.profile.presentation.components.PROFILE_FINISHED_GAMES_TAG
import org.plantaludum.mobileapp.integration.features.shell.signedInReplies
import org.plantaludum.mobileapp.integration.harness.FEED_PATH
import org.plantaludum.mobileapp.integration.harness.IntegrationTestScope
import org.plantaludum.mobileapp.integration.harness.OWN_PROFILE_PATH
import org.plantaludum.mobileapp.integration.harness.Reply
import org.plantaludum.mobileapp.integration.harness.accountProfileReplies
import org.plantaludum.mobileapp.integration.harness.avatarPath
import org.plantaludum.mobileapp.integration.harness.avatarUrl
import org.plantaludum.mobileapp.integration.harness.integrationTest
import org.plantaludum.mobileapp.integration.harness.pageJson
import org.plantaludum.mobileapp.integration.harness.tapTab
import org.plantaludum.mobileapp.integration.harness.userProfileReplies
import plantaludum.shared.generated.resources.Res
import plantaludum.shared.generated.resources.profile_guest_name
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

private const val USER = "user-a"
private const val AUTHOR = "author-1"
private const val AUTHOR_NAME = "flora_alpina"

// Without species: the feed caches each species with its taxon, which these scenarios are not about.
private const val FEED_WITH_AUTHOR_JSON = """{"items":[{"type":"QUIZ","quiz":{
  "id":"q1","name":"Fleurs des Alpes","type":"USER_REGISTERED","visibility":"GLOBAL",
  "createdAt":"1969-12-01T10:00:00","updatedAt":"1969-12-31T10:00:00",
  "author":"$AUTHOR","authorName":"$AUTHOR_NAME",
  "species":[]
}}],"page":0,"size":20,"totalElements":1,"totalPages":1}"""

/** The avatar of an account, from the answer of the API to the image asked by the screens. */
@OptIn(ExperimentalTestApi::class)
class AvatarTest {

    private fun IntegrationTestScope.awaitTag(tag: String) = waitUntil { onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty() }

    private fun IntegrationTestScope.avatarRequests() = app.imageRequests.filter { "/avatar" in it.url }

    private fun IntegrationTestScope.keptAddress(): String? = runBlocking { app.get<AccountAvatarSource>().observe().first() }

    @Test
    fun theAvatarIsKnownFromTheSignInAndShownOnTheProfileTabThenOnTheProfile() {
        val answer = CompletableDeferred<Unit>()
        val address = avatarUrl(avatarPath(USER, revision = 3))
        val (profile, statistics) = accountProfileReplies(USER, "alex", avatarPath = avatarPath(USER, revision = 3))
        integrationTest(
            Reply(FEED_PATH, pageJson(emptyList())),
            profile.copy(gate = answer),
            statistics,
            // The profile screen asks for the account again when it opens.
            ambient = listOf(profile, statistics) + signedInReplies(USER),
        ) {
            app.signIn(USER, username = "alex")
            setScreen { AppShell() }

            // The session started and the profile was asked, by the shell alone.
            awaitTag(FEED_SEARCH_TAG)
            waitUntil { api.calls.any { it.endsWith(OWN_PROFILE_PATH) } }
            assertNull(keptAddress())
            assertEquals(emptyList(), avatarRequests())

            answer.complete(Unit)

            waitUntil { keptAddress() == address }
            // Still on Explore: the image is the one of the Profile tab.
            waitUntil { avatarRequests().isNotEmpty() }
            awaitTag(FEED_SEARCH_TAG)

            tapTab(TopLevelDestination.Profile)
            awaitTag(PROFILE_EDIT_TAG)
            ui.waitForIdle()
            assertEquals(setOf(address), avatarRequests().map { it.url }.toSet())
            // The image is public: its request carries no token of the session.
            assertTrue(avatarRequests().all { request -> request.headers.none { it.equals("Authorization", ignoreCase = true) } })
        }
    }

    @Test
    fun theProfileOfAnotherUserShowsItsAvatarAndKeepsNothingOfItInTheDatabase() = integrationTest(
        *(
            listOf(Reply(FEED_PATH, FEED_WITH_AUTHOR_JSON)) +
                userProfileReplies(AUTHOR, AUTHOR_NAME, completedGameCount = 318, avatarPath = avatarPath(AUTHOR, revision = 2))
            ).toTypedArray(),
    ) {
        setScreen { AppShell() }
        awaitTag(QUIZ_CARD_AUTHOR_TAG)
        // Read after the feed was kept, so that only the profile could add a table.
        val before = runBlocking { app.get<PlantaludumDatabase>().tablesWithRows() }

        onNodeWithTag(QUIZ_CARD_AUTHOR_TAG).performClick()

        awaitText(AUTHOR_NAME)
        awaitFigure(PROFILE_FINISHED_GAMES_TAG, "318")
        waitUntil { avatarRequests().isNotEmpty() }
        assertEquals(listOf(avatarUrl(avatarPath(AUTHOR, revision = 2))), avatarRequests().map { it.url }.distinct())
        assertTrue(avatarRequests().all { request -> request.headers.none { it.equals("Authorization", ignoreCase = true) } })
        assertEquals(before, runBlocking { app.get<PlantaludumDatabase>().tablesWithRows() })
        assertNull(keptAddress())
    }

    @Test
    fun aProfileWithoutAnAvatarAddressShowsTheFallbackAndAsksNoImage() = integrationTest(
        *(listOf(Reply(FEED_PATH, FEED_WITH_AUTHOR_JSON)) + userProfileReplies(AUTHOR, AUTHOR_NAME, completedGameCount = 318)).toTypedArray(),
    ) {
        setScreen { AppShell() }
        awaitTag(QUIZ_CARD_AUTHOR_TAG)
        onNodeWithTag(QUIZ_CARD_AUTHOR_TAG).performClick()

        awaitText(AUTHOR_NAME)
        awaitFigure(PROFILE_FINISHED_GAMES_TAG, "318")
        awaitCalls(4)

        assertEquals(emptyList(), avatarRequests())
    }

    @Test
    fun anAvatarThatCannotBeLoadedLeavesTheProfileShown() = integrationTest(
        *(
            listOf(Reply(FEED_PATH, FEED_WITH_AUTHOR_JSON)) +
                userProfileReplies(AUTHOR, AUTHOR_NAME, completedGameCount = 318, avatarPath = avatarPath(AUTHOR))
            ).toTypedArray(),
        failingImages = setOf(avatarUrl(avatarPath(AUTHOR))),
    ) {
        setScreen { AppShell() }
        awaitTag(QUIZ_CARD_AUTHOR_TAG)
        onNodeWithTag(QUIZ_CARD_AUTHOR_TAG).performClick()

        waitUntil { avatarRequests().isNotEmpty() }
        awaitText(AUTHOR_NAME)
        awaitFigure(PROFILE_FINISHED_GAMES_TAG, "318")
    }

    @Test
    fun aGuestAsksNeitherTheProfileNorAnAvatar() = integrationTest(Reply(FEED_PATH, pageJson(emptyList()))) {
        setScreen { AppShell() }

        awaitTag(FEED_SEARCH_TAG)
        tapTab(TopLevelDestination.Profile)
        awaitText(Res.string.profile_guest_name)

        awaitCalls(1)
        assertNull(keptAddress())
        assertEquals(emptyList(), avatarRequests())
    }
}
