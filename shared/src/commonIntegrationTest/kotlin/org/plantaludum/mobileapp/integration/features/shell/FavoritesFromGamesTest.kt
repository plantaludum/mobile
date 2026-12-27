package org.plantaludum.mobileapp.integration.features.shell

import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import org.plantaludum.mobileapp.app.shell.AppShell
import org.plantaludum.mobileapp.app.shell.TopLevelDestination
import org.plantaludum.mobileapp.features.explore.presentation.feed.FEED_LIST_TAG
import org.plantaludum.mobileapp.features.`quiz-play`.presentation.games.GAMES_LIST_TAG
import org.plantaludum.mobileapp.features.`quiz-play`.presentation.games.components.GAMES_FAVORITES_TITLE_TAG
import org.plantaludum.mobileapp.integration.harness.awaitSelectedTab
import org.plantaludum.mobileapp.integration.harness.integrationTest
import org.plantaludum.mobileapp.integration.harness.tapTab
import plantaludum.shared.generated.resources.Res
import plantaludum.shared.generated.resources.favorites_cd_back
import plantaludum.shared.generated.resources.favorites_title
import kotlin.test.Test

class FavoritesFromGamesTest {

    @Test
    fun aGuestOpensTheFavoritesFromGamesAndComesBackToGames() =
        integrationTest(longFeedReply()) {
            storeFavorite()
            setScreen { AppShell() }
            awaitTag(FEED_LIST_TAG)
            awaitNoText(label(Res.string.favorites_title))
            tapTab(TopLevelDestination.Games)
            awaitTag(GAMES_FAVORITES_TITLE_TAG)

            onNodeWithTag(GAMES_FAVORITES_TITLE_TAG).performClick()

            awaitNoTag(GAMES_LIST_TAG)
            awaitText(Res.string.favorites_title)
            awaitText("Prairie")
            awaitSelectedTab(TopLevelDestination.Games)

            onNodeWithContentDescription(label(Res.string.favorites_cd_back)).performClick()

            awaitTag(GAMES_FAVORITES_TITLE_TAG)
            awaitSelectedTab(TopLevelDestination.Games)
        }
}
