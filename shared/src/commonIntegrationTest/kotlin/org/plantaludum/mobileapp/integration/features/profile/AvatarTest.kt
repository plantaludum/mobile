package org.plantaludum.mobileapp.integration.features.profile

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.plantaludum.mobileapp.app.shell.AppShell
import org.plantaludum.mobileapp.app.shell.drawer.DRAWER_HEADER_TAG
import org.plantaludum.mobileapp.core.data.AccountAvatarSource
import org.plantaludum.mobileapp.core.database.PlantaludumDatabase
import org.plantaludum.mobileapp.core.database.tablesWithRows
import org.plantaludum.mobileapp.features.explore.presentation.feed.FEED_MENU_TAG
import org.plantaludum.mobileapp.features.explore.presentation.feed.components.QUIZ_CARD_AUTHOR_TAG
import org.plantaludum.mobileapp.features.profile.presentation.components.PROFILE_FINISHED_GAMES_TAG
import org.plantaludum.mobileapp.integration.harness.FEED_PATH
import org.plantaludum.mobileapp.integration.harness.IntegrationTestScope
import org.plantaludum.mobileapp.integration.harness.OWN_PROFILE_PATH
import org.plantaludum.mobileapp.integration.harness.Reply
import org.plantaludum.mobileapp.integration.harness.accountProfileReplies
import org.plantaludum.mobileapp.integration.harness.avatarPath
import org.plantaludum.mobileapp.integration.harness.avatarUrl
import org.plantaludum.mobileapp.integration.harness.integrationTest
import org.plantaludum.mobileapp.integration.harness.pageJson
import org.plantaludum.mobileapp.integration.harness.shellSyncReplies
import org.plantaludum.mobileapp.integration.harness.userProfileReplies
import plantaludum.shared.generated.resources.Res
import plantaludum.shared.generated.resources.profile_cd_open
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
    fun aUserWhoSignsInSeesTheInitialsThenTheAvatarInTheTopBarWithoutOpeningTheProfile() {
        val answer = CompletableDeferred<Unit>()
        val address = avatarUrl(avatarPath(USER, revision = 3))
        val (profile, statistics) = accountProfileReplies(USER, "alex", avatarPath = avatarPath(USER, revision = 3))
        integrationTest(
            Reply(FEED_PATH, pageJson(emptyList())),
            profile.copy(gate = answer),
            statistics,
            ambient = shellSyncReplies(USER),
        ) {
            app.signIn(USER, username = "alex")
            setScreen { AppShell() }

            // The session started and the profile was asked, by the shell alone.
            awaitTag(FEED_MENU_TAG)
            waitUntil { api.calls.any { it.endsWith(OWN_PROFILE_PATH) } }
            val openProfile = label(Res.string.profile_cd_open)
            onNodeWithContentDescription(openProfile).assertIsDisplayed()
            // No address yet: the top bar shows the initials and asks no image.
            assertNull(keptAddress())
            assertEquals(emptyList(), avatarRequests())

            answer.complete(Unit)

            waitUntil { avatarRequests().isNotEmpty() }
            assertEquals(address, keptAddress())
            assertEquals(setOf(address), avatarRequests().map { it.url }.toSet())
            // The image is public: its request carries no token of the session.
            assertTrue(avatarRequests().all { request -> request.headers.none { it.equals("Authorization", ignoreCase = true) } })
            onNodeWithContentDescription(openProfile).assertIsDisplayed()

            // The drawer shows the same avatar, still without a request of the profile screen.
            onNodeWithTag(FEED_MENU_TAG).performClick()
            awaitTag(DRAWER_HEADER_TAG)
            assertEquals(1, api.calls.count { it.endsWith(OWN_PROFILE_PATH) })
            assertEquals(setOf(address), avatarRequests().map { it.url }.toSet())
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

        awaitTag(FEED_MENU_TAG)
        onNodeWithContentDescription(label(Res.string.profile_cd_open)).assertIsDisplayed()
        onNodeWithTag(FEED_MENU_TAG).performClick()
        awaitTag(DRAWER_HEADER_TAG)

        awaitCalls(1)
        assertNull(keptAddress())
        assertEquals(emptyList(), avatarRequests())
    }
}
