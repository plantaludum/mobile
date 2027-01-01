package org.plantaludum.mobileapp.app

import org.plantaludum.mobileapp.app.shell.AccountRoute
import org.plantaludum.mobileapp.app.shell.AcknowledgementsRoute
import org.plantaludum.mobileapp.app.shell.CreditsRoute
import org.plantaludum.mobileapp.app.shell.LibrariesRoute
import org.plantaludum.mobileapp.app.shell.LibraryRoute
import org.plantaludum.mobileapp.app.shell.PhotoCreditsRoute
import org.plantaludum.mobileapp.app.shell.FeedbackRoute
import org.plantaludum.mobileapp.app.shell.CreateQuizRoute
import org.plantaludum.mobileapp.app.shell.EditQuizRoute
import org.plantaludum.mobileapp.app.shell.ExploreRoute
import org.plantaludum.mobileapp.app.shell.FavoritesRoute
import org.plantaludum.mobileapp.app.shell.GameHistoryRoute
import org.plantaludum.mobileapp.app.shell.GameRoute
import org.plantaludum.mobileapp.app.shell.GamesRoute
import org.plantaludum.mobileapp.app.shell.MyQuizzesRoute
import org.plantaludum.mobileapp.app.shell.PublicQuizzesRoute
import org.plantaludum.mobileapp.app.shell.UserProfileRoute
import org.plantaludum.mobileapp.app.shell.ProfileRoute
import org.plantaludum.mobileapp.app.shell.QuizDetailRoute
import org.plantaludum.mobileapp.app.shell.SearchRoute
import org.plantaludum.mobileapp.app.shell.SettingsRoute
import org.plantaludum.mobileapp.app.shell.ShellRoute
import org.plantaludum.mobileapp.app.shell.SpeciesDetailRoute
import org.plantaludum.mobileapp.app.shell.SpeciesGalleryRoute
import org.plantaludum.mobileapp.app.shell.SpeciesSelectRoute
import org.plantaludum.mobileapp.core.analytics.AnalyticsCall
import org.plantaludum.mobileapp.core.analytics.RecordingAnalytics
import org.plantaludum.mobileapp.features.`quiz-play`.domain.NameDisplay
import kotlin.reflect.KClass
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ScreenNamesTest {

    // One route of each type of the two hosts. `screenName` is exhaustive over both sealed
    // types, so a new route does not compile without a name; it must then be added here, and
    // the first test fails until `SCREEN_NAMES` lists its class too.
    private val shellRoutes: List<ShellRoute> = listOf(
        ExploreRoute,
        SearchRoute,
        GamesRoute,
        ProfileRoute,
        SettingsRoute,
        AccountRoute,
        FeedbackRoute,
        CreditsRoute,
        PhotoCreditsRoute,
        LibrariesRoute,
        LibraryRoute("io.ktor:ktor-client-core"),
        AcknowledgementsRoute,
        MyQuizzesRoute,
        GameHistoryRoute,
        UserProfileRoute("user-1", "flora_montana"),
        PublicQuizzesRoute("user-1", "flora_montana"),
        FavoritesRoute,
        QuizDetailRoute("quiz-1"),
        CreateQuizRoute(),
        EditQuizRoute("quiz-1"),
        SpeciesSelectRoute(emptyList(), 4),
        GameRoute("quiz-1", null, 5, 3, NameDisplay.BOTH, false),
        SpeciesDetailRoute("4QHKG"),
        SpeciesGalleryRoute("4QHKG"),
    )
    private val appRoutes: List<Route> = listOf(Route.OnboardingGraph, Route.Welcome, Route.Main())

    @Test
    fun theListByClassNamesEveryRouteAsTheRoutesNameThemselves() {
        val named: List<Pair<KClass<*>, String>> =
            appRoutes.mapNotNull { route -> route.screenName?.let { route::class to it } } +
                shellRoutes.map { it::class to it.screenName }

        assertEquals(named.toSet(), SCREEN_NAMES.toSet())
        assertEquals(SCREEN_NAMES.size, SCREEN_NAMES.map { it.first }.toSet().size)
    }

    @Test
    fun theNamesAreThoseOfTheDesign() {
        assertEquals(
            listOf(
                "explore", "search", "games", "profile", "settings", "account", "feedback",
                "credits", "photo_credits", "libraries", "library", "acknowledgements",
                "my_quizzes", "game_history", "user_profile", "public_quizzes", "favorites", "quiz_detail", "quiz_create", "quiz_edit",
                "species_select", "game", "species_detail", "species_gallery",
            ),
            shellRoutes.map { it.screenName },
        )
        assertEquals("welcome", Route.Welcome.screenName)
    }

    @Test
    fun theMainRouteAndTheOnboardingGraphAreNotScreens() {
        assertNull(Route.Main().screenName)
        assertNull(Route.OnboardingGraph.screenName)
        assertNull(screenNameOf { it == Route.Main::class })
    }

    @Test
    fun aDestinationIsNamedByItsRoute() {
        assertEquals("quiz_detail", screenNameOf { it == QuizDetailRoute::class })
        assertEquals("welcome", screenNameOf { it == Route.Welcome::class })
        assertNull(screenNameOf { false })
    }

    @Test
    fun aSpeciesDetailAndItsGalleryAreNamedWithoutTheirSpecies() {
        assertEquals("species_detail", screenNameOf { it == SpeciesDetailRoute::class })
        assertEquals("species_gallery", screenNameOf { it == SpeciesGalleryRoute::class })
        assertEquals("species_detail", SpeciesDetailRoute("4QHKG").screenName)
        assertEquals("species_gallery", SpeciesGalleryRoute("4QHKG").screenName)
    }

    @Test
    fun openingTheGalleryThenGoingBackSendsTheGalleryThenTheDetail() {
        analytics.setEnabled(true)

        screenViews.shown(screenNameOf { it == SpeciesDetailRoute::class })
        screenViews.shown(screenNameOf { it == SpeciesGalleryRoute::class })
        screenViews.shown(screenNameOf { it == SpeciesDetailRoute::class })

        assertEquals(listOf("species_detail", "species_gallery", "species_detail"), analytics.screens)
        assertTrue(analytics.events.isEmpty())
    }

    private val analytics = RecordingAnalytics()
    private var consented = true
    private val screenViews = ScreenViews(analytics, { analytics.enabled }, { consented })

    @Test
    fun aScreenShownWhileTheAnalyticsSendIsReportedOnce() {
        analytics.setEnabled(true)

        screenViews.shown("quiz_detail")
        screenViews.shown("explore")
        screenViews.sendingStarted()

        assertEquals(listOf("quiz_detail", "explore"), analytics.screens)
    }

    @Test
    fun theScreenOfAConsentingUserShownBeforeTheAnalyticsSendIsReportedWhenTheyDo() {
        screenViews.shown("explore")
        assertTrue(analytics.calls.isEmpty())

        analytics.setEnabled(true)
        screenViews.sendingStarted()
        screenViews.sendingStarted()

        assertEquals(listOf("explore"), analytics.screens)
    }

    @Test
    fun aScreenShownBeforeTheConsentIsNeverReported() {
        consented = false
        screenViews.shown("settings")

        consented = true
        analytics.setEnabled(true)
        screenViews.sendingStarted()

        assertTrue(analytics.calls.none { it is AnalyticsCall.Screen })
    }

    @Test
    fun aScreenThatWasLeftIsNotReportedLater() {
        screenViews.shown("explore")
        // The main route is not a screen, and it replaces the one that waited.
        screenViews.shown(null)

        analytics.setEnabled(true)
        screenViews.sendingStarted()

        assertTrue(analytics.calls.none { it is AnalyticsCall.Screen })
    }
}
