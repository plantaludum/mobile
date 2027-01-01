package org.plantaludum.mobileapp.app.shell

import org.plantaludum.mobileapp.app.Route
import org.plantaludum.mobileapp.app.SCREEN_NAMES
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class TopLevelDestinationTest {

    @Test
    fun theBarShowsExploreGamesAndProfileInThisOrder() {
        assertEquals(listOf<Any>(ExploreRoute, GamesRoute, ProfileRoute), TopLevelDestination.entries.map { it.route })
    }

    @Test
    fun eachTabSelectsItself() {
        TopLevelDestination.entries.forEach { tab ->
            assertEquals(tab, selectedTab(origin = null) { it == tab.route::class })
        }
    }

    /** The screens that a single tab opens. */
    private val fixedTabs: Map<Any, TopLevelDestination> = mapOf(
        SearchRoute to TopLevelDestination.Explore,
        FavoritesRoute to TopLevelDestination.Games,
        MyQuizzesRoute to TopLevelDestination.Profile,
        GameHistoryRoute to TopLevelDestination.Profile,
        SettingsRoute to TopLevelDestination.Profile,
        AccountRoute to TopLevelDestination.Profile,
        FeedbackRoute to TopLevelDestination.Profile,
        CreditsRoute to TopLevelDestination.Profile,
    )

    /** The screens that several tabs open. */
    private fun routesWithOrigin(origin: TopLevelDestination): List<Any> = listOf(
        QuizDetailRoute("q1", origin), UserProfileRoute("user-1", "flora_montana", origin),
        PublicQuizzesRoute("user-1", "flora_montana", origin), CreateQuizRoute(origin), EditQuizRoute("q1", origin),
        SpeciesDetailRoute("4QHKG", origin), SpeciesGalleryRoute("4QHKG", origin),
    )

    private val innerScreens: List<Pair<Any, TopLevelDestination>> =
        fixedTabs.toList() + TopLevelDestination.entries.flatMap { origin -> routesWithOrigin(origin).map { it to origin } }

    @Test
    fun aScreenThatASingleTabOpensSelectsThisTab() {
        fixedTabs.forEach { (route, tab) ->
            assertEquals(tab, selectedTab(originOf(route)) { it == route::class }, "$route")
        }
    }

    @Test
    fun aScreenThatSeveralTabsOpenKeepsTheTabItWasOpenedFrom() {
        TopLevelDestination.entries.forEach { origin ->
            routesWithOrigin(origin).forEach { route ->
                assertEquals(origin, selectedTab(originOf(route)) { it == route::class }, "$route")
            }
        }
    }

    @Test
    fun aRouteSavedWithoutItsOriginBelongsToExplore() {
        listOf(
            QuizDetailRoute("q1"), UserProfileRoute("user-1", "flora_montana"), PublicQuizzesRoute("user-1", "flora_montana"),
            CreateQuizRoute(), EditQuizRoute("q1"), SpeciesDetailRoute("4QHKG"), SpeciesGalleryRoute("4QHKG"),
        ).forEach { route -> assertEquals(TopLevelDestination.Explore, originOf(route), "$route") }
    }

    @Test
    fun theSpeciesSelectionKeepsExploreAndCarriesNoOrigin() {
        val route = SpeciesSelectRoute(emptyList(), remainingSlots = 3)
        assertNull(originOf(route))
        assertEquals(TopLevelDestination.Explore, selectedTab(originOf(route)) { it == route::class })
    }

    @Test
    fun aTabCarriesNoOrigin() {
        TopLevelDestination.entries.forEach { assertNull(originOf(it.route)) }
    }

    @Test
    fun everyRouteOfTheShellIsATabOrAPushedRoute() {
        // ScreenNamesTest checks that SCREEN_NAMES lists every route.
        val shellRoutes = SCREEN_NAMES.map { (route, _) -> route } - Route.Welcome::class
        val tabs = TopLevelDestination.entries.map { it.route::class }
        assertEquals(shellRoutes.toSet(), tabs.toSet() + PUSHED_ROUTES)
        assertTrue(tabs.none { it in PUSHED_ROUTES })
    }

    @Test
    fun aScreenOutsideEveryTabSelectsNone() {
        assertNull(selectedTab(origin = null) { false })
    }

    private fun tapOn(tab: TopLevelDestination, shown: Any): TabTapAction =
        tabTapAction(
            tapped = tab,
            selected = selectedTab(originOf(shown)) { it == shown::class },
            isFirstScreen = shown::class == tab.route::class,
        )

    @Test
    fun aTapOnAnotherTabSwitchesToIt() {
        TopLevelDestination.entries.forEach { shown ->
            (TopLevelDestination.entries - shown).forEach { tapped ->
                assertEquals(TabTapAction.SwitchToTab, tapOn(tapped, shown.route), "$tapped from $shown")
            }
        }
    }

    @Test
    fun aTapOnAnotherTabFromAnInnerScreenSwitchesToIt() {
        assertEquals(TabTapAction.SwitchToTab, tapOn(TopLevelDestination.Explore, QuizDetailRoute("q1", TopLevelDestination.Games)))
    }

    @Test
    fun aTapOnTheSelectedTabFromItsFirstScreenScrollsItToTheTop() {
        TopLevelDestination.entries.forEach { assertEquals(TabTapAction.ScrollToTop, tapOn(it, it.route), "$it") }
    }

    @Test
    fun aTapOnTheTabOfAnInnerScreenReturnsToItsFirstScreen() {
        innerScreens.forEach { (route, tab) ->
            assertEquals(TabTapAction.ReturnToFirstScreen, tapOn(tab, route), "$route")
        }
    }

    @Test
    fun aTapWhileNoTabIsSelectedOpensTheTab() {
        assertEquals(TabTapAction.SwitchToTab, tabTapAction(TopLevelDestination.Games, selected = null, isFirstScreen = false))
    }
}
