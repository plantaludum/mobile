package org.plantaludum.mobileapp.app

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.navigation.NavController
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import org.koin.compose.koinInject
import org.plantaludum.mobileapp.app.shell.AccountRoute
import org.plantaludum.mobileapp.app.shell.AcknowledgementsRoute
import org.plantaludum.mobileapp.app.shell.CreateQuizRoute
import org.plantaludum.mobileapp.app.shell.CreditsRoute
import org.plantaludum.mobileapp.app.shell.EditQuizRoute
import org.plantaludum.mobileapp.app.shell.ExploreRoute
import org.plantaludum.mobileapp.app.shell.FavoritesRoute
import org.plantaludum.mobileapp.app.shell.GameHistoryRoute
import org.plantaludum.mobileapp.app.shell.GameRoute
import org.plantaludum.mobileapp.app.shell.GamesRoute
import org.plantaludum.mobileapp.app.shell.LibrariesRoute
import org.plantaludum.mobileapp.app.shell.LibraryRoute
import org.plantaludum.mobileapp.app.shell.MyQuizzesRoute
import org.plantaludum.mobileapp.app.shell.PhotoCreditsRoute
import org.plantaludum.mobileapp.app.shell.ProfileRoute
import org.plantaludum.mobileapp.app.shell.PublicQuizzesRoute
import org.plantaludum.mobileapp.app.shell.QuizDetailRoute
import org.plantaludum.mobileapp.app.shell.SearchRoute
import org.plantaludum.mobileapp.app.shell.FeedbackRoute
import org.plantaludum.mobileapp.app.shell.SettingsRoute
import org.plantaludum.mobileapp.app.shell.ShellRoute
import org.plantaludum.mobileapp.app.shell.SpeciesDetailRoute
import org.plantaludum.mobileapp.app.shell.SpeciesGalleryRoute
import org.plantaludum.mobileapp.app.shell.SpeciesSelectRoute
import org.plantaludum.mobileapp.app.shell.UserProfileRoute
import org.plantaludum.mobileapp.core.analytics.Analytics
import org.plantaludum.mobileapp.core.analytics.Consent
import org.plantaludum.mobileapp.core.analytics.ConsentController
import kotlin.reflect.KClass

/**
 * The name of each screen in the usage statistics: a fixed English identifier, the same in every
 * language, that carries no identifier of a quiz, of a species or of a user. The figures already
 * collected are read by these names, so renaming one splits its history in two.
 */
internal val ShellRoute.screenName: String
    get() = when (this) {
        ExploreRoute -> "explore"
        SearchRoute -> "search"
        GamesRoute -> "games"
        ProfileRoute -> "profile"
        SettingsRoute -> "settings"
        AccountRoute -> "account"
        // The thank-you state is a step of this one destination.
        FeedbackRoute -> "feedback"
        CreditsRoute -> "credits"
        PhotoCreditsRoute -> "photo_credits"
        LibrariesRoute -> "libraries"
        is LibraryRoute -> "library"
        AcknowledgementsRoute -> "acknowledgements"
        MyQuizzesRoute -> "my_quizzes"
        GameHistoryRoute -> "game_history"
        is UserProfileRoute -> "user_profile"
        is PublicQuizzesRoute -> "public_quizzes"
        FavoritesRoute -> "favorites"
        is QuizDetailRoute -> "quiz_detail"
        is CreateQuizRoute -> "quiz_create"
        is EditQuizRoute -> "quiz_edit"
        is SpeciesSelectRoute -> "species_select"
        // The question, the comparison and the result are steps of this one destination.
        is GameRoute -> "game"
        // The sources sheet is a step of this one destination.
        is SpeciesDetailRoute -> "species_detail"
        // The grid, the list and the full-screen photo are steps of this one destination.
        is SpeciesGalleryRoute -> "species_gallery"
    }

/**
 * `Route.Main` has no name: it only hosts the shell, which reports its own screens. The
 * onboarding graph is not a screen either.
 */
internal val Route.screenName: String?
    get() = when (this) {
        Route.Welcome -> "welcome"
        Route.OnboardingGraph, is Route.Main -> null
    }

/**
 * The navigation library gives a destination and not a route, so the names are also listed by
 * class. `ScreenNamesTest` checks this list against the two properties above.
 */
internal val SCREEN_NAMES: List<Pair<KClass<*>, String>> = listOf(
    Route.Welcome::class to "welcome",
    ExploreRoute::class to "explore",
    SearchRoute::class to "search",
    GamesRoute::class to "games",
    ProfileRoute::class to "profile",
    SettingsRoute::class to "settings",
    AccountRoute::class to "account",
    FeedbackRoute::class to "feedback",
    CreditsRoute::class to "credits",
    PhotoCreditsRoute::class to "photo_credits",
    LibrariesRoute::class to "libraries",
    LibraryRoute::class to "library",
    AcknowledgementsRoute::class to "acknowledgements",
    MyQuizzesRoute::class to "my_quizzes",
    GameHistoryRoute::class to "game_history",
    UserProfileRoute::class to "user_profile",
    PublicQuizzesRoute::class to "public_quizzes",
    FavoritesRoute::class to "favorites",
    QuizDetailRoute::class to "quiz_detail",
    CreateQuizRoute::class to "quiz_create",
    EditQuizRoute::class to "quiz_edit",
    SpeciesSelectRoute::class to "species_select",
    GameRoute::class to "game",
    SpeciesDetailRoute::class to "species_detail",
    SpeciesGalleryRoute::class to "species_gallery",
)

/** [isCurrent] tells whether the screen shown belongs to the given route. */
internal fun screenNameOf(isCurrent: (KClass<*>) -> Boolean): String? =
    SCREEN_NAMES.firstOrNull { (route, _) -> isCurrent(route) }?.second

/**
 * Reports each screen of one navigation host once.
 *
 * The analytics are enabled a moment after the main area opens, and for a signed-in user only
 * once the answer of the account is read. The screen shown meanwhile is reported when they are
 * enabled, but only if the person had already agreed when it was shown: a screen seen before
 * the consent is never sent.
 */
internal class ScreenViews(
    private val analytics: Analytics,
    private val isSending: () -> Boolean,
    private val hasConsent: () -> Boolean,
) {
    private var waiting: String? = null

    /** [name] is null for a destination that is not a screen. */
    fun shown(name: String?) {
        waiting = null
        if (name == null) return
        if (isSending()) analytics.screen(name) else if (hasConsent()) waiting = name
    }

    fun sendingStarted() {
        waiting?.let(analytics::screen)
        waiting = null
    }
}

/** Sends a screen view for each destination that [navController] shows. */
@Composable
internal fun ReportScreenViews(
    navController: NavController,
    analytics: Analytics = koinInject(),
    consent: ConsentController = koinInject(),
) {
    val screenViews = remember(analytics, consent) {
        ScreenViews(analytics, { consent.sending.value }, { consent.consent.value == Consent.Accepted })
    }
    DisposableEffect(navController, screenViews) {
        var shownEntryId: String? = null
        val listener = NavController.OnDestinationChangedListener { controller, destination: NavDestination, _ ->
            // Clearing the saved screens of a tab notifies the listeners although the screen stays the same.
            val entryId = controller.currentBackStackEntry?.id
            if (entryId != null && entryId == shownEntryId) return@OnDestinationChangedListener
            shownEntryId = entryId
            screenViews.shown(screenNameOf { route -> destination.hasRoute(route) })
        }
        navController.addOnDestinationChangedListener(listener)
        onDispose { navController.removeOnDestinationChangedListener(listener) }
    }
    LaunchedEffect(consent, screenViews) {
        consent.sending.collect { sending -> if (sending) screenViews.sendingStarted() }
    }
}
