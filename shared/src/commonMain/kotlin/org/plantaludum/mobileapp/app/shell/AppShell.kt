package org.plantaludum.mobileapp.app.shell

import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.material3.DrawerState
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import androidx.navigation.compose.NavHost
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import org.plantaludum.mobileapp.app.ReportScreenViews
import org.plantaludum.mobileapp.app.shell.drawer.NavigationDrawerAction
import org.plantaludum.mobileapp.app.shell.drawer.NavigationDrawerContent
import org.plantaludum.mobileapp.app.shell.drawer.NavigationDrawerEvent
import org.plantaludum.mobileapp.app.shell.drawer.NavigationDrawerViewModel
import org.plantaludum.mobileapp.core.ui.SystemBackHandler
import org.plantaludum.mobileapp.core.network.ConnectionMonitor
import org.plantaludum.mobileapp.features.`quiz-create`.domain.DraftSpecies
import org.plantaludum.mobileapp.features.`quiz-create`.presentation.CreateQuizScreenRoot
import org.plantaludum.mobileapp.features.`my-quizzes`.presentation.MyQuizzesScreenRoot
import org.plantaludum.mobileapp.features.`quiz-create`.presentation.CreateQuizViewModel
import org.plantaludum.mobileapp.features.`quiz-create`.presentation.QuizzesChangedResult
import org.plantaludum.mobileapp.features.`quiz-create`.presentation.SpeciesSelectionResult
import org.plantaludum.mobileapp.features.`quiz-play`.presentation.history.GameHistoryScreenRoot
import org.plantaludum.mobileapp.features.`species-select`.domain.SpeciesCandidate
import org.plantaludum.mobileapp.features.`species-select`.presentation.SpeciesSelectScreenRoot
import org.plantaludum.mobileapp.features.`quiz-detail`.presentation.QuizDetailScreenRoot
import org.plantaludum.mobileapp.features.profile.data.AccountProfileSessionRefresh
import org.plantaludum.mobileapp.features.profile.presentation.ProfileScreenRoot
import org.plantaludum.mobileapp.features.profile.presentation.publicquizzes.PublicQuizzesScreenRoot
import org.plantaludum.mobileapp.features.profile.presentation.user.UserProfileScreenRoot
import org.plantaludum.mobileapp.features.settings.presentation.account.AccountScreenRoot
import org.plantaludum.mobileapp.features.settings.presentation.settings.SettingsScreenRoot
import org.plantaludum.mobileapp.features.explore.presentation.feed.FeedScreenRoot
import org.plantaludum.mobileapp.features.favorites.data.FavoriteSessionSync
import org.plantaludum.mobileapp.features.favorites.domain.FavoriteRepository
import org.plantaludum.mobileapp.features.favorites.presentation.FavoritesScreenRoot
import org.plantaludum.mobileapp.features.feedback.presentation.feedback.FeedbackScreenRoot
import org.plantaludum.mobileapp.features.search.presentation.search.SearchScreenRoot
import kotlin.reflect.KClass
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import org.plantaludum.mobileapp.features.`quiz-detail`.domain.QuizDetail
import org.plantaludum.mobileapp.features.`quiz-detail`.presentation.QuizDetailState
import org.plantaludum.mobileapp.features.`quiz-detail`.presentation.QuizDetailViewModel
import org.plantaludum.mobileapp.features.`quiz-play`.data.GameSyncTriggers
import org.plantaludum.mobileapp.features.`quiz-play`.domain.GameSync
import org.plantaludum.mobileapp.features.`quiz-play`.domain.toPlayableQuiz
import org.plantaludum.mobileapp.features.`quiz-play`.presentation.game.GameScreenRoot
import org.plantaludum.mobileapp.features.`quiz-play`.presentation.games.GamesAction
import org.plantaludum.mobileapp.features.`quiz-play`.presentation.games.GamesScreenRoot
import org.plantaludum.mobileapp.features.`quiz-play`.presentation.games.GamesViewModel
import org.plantaludum.mobileapp.features.`quiz-play`.presentation.settings.GameSettingsSheet
import plantaludum.shared.generated.resources.Res
import plantaludum.shared.generated.resources.feed_tab_biodex
import plantaludum.shared.generated.resources.feed_tab_ranking

/** Screens with their own action bar, where the navigation bar would take room and invite leaving. */
private val HIDDEN_NAV_ROUTES = listOf(
    CreateQuizRoute::class, EditQuizRoute::class, SpeciesSelectRoute::class, GameRoute::class, SettingsRoute::class, AccountRoute::class,
    FeedbackRoute::class, CreditsRoute::class, PhotoCreditsRoute::class, LibrariesRoute::class, LibraryRoute::class, AcknowledgementsRoute::class,
)

/** [isCurrent] tells whether the screen shown belongs to the given route. */
internal fun showsNavigationBar(isCurrent: (KClass<*>) -> Boolean): Boolean = HIDDEN_NAV_ROUTES.none(isCurrent)

/** The first screen of the tabs whose top bar has the menu button. Search has a text field, and the other tabs have no top bar. */
private val DRAWER_ROUTES = listOf(ExploreRoute::class, GamesRoute::class)

/**
 * Whether the navigation drawer opens on the screen shown, by its button or by a swipe.
 * [isCurrent] tells whether the screen shown belongs to the given route.
 */
internal fun opensDrawer(isCurrent: (KClass<*>) -> Boolean): Boolean = DRAWER_ROUTES.any(isCurrent)

/**
 * App shell: owns the navigation drawer, the bottom navigation bar and a nested NavHost for the
 * top-level tabs. Reached signed in or as a guest. Explore, Search and Games have real
 * content; the rest are placeholders until their features land.
 *
 * [profileOrigin] opens the profile over this tab at the start. [onSignedInFromProfile] is
 * called with the tab to show the profile over once a sign-in succeeded: the tab of the guest
 * profile or of the settings that started it, or the tab shown under the drawer.
 */
@Composable
fun AppShell(
    profileOrigin: TopLevelDestination? = null,
    onSignedInFromProfile: (origin: TopLevelDestination) -> Unit = {},
) {
    val nestedNav = rememberNavController()
    ReportScreenViews(nestedNav)
    // A shell rebuilt after a sign-in from the guest profile shows that profile again, over the
    // tab it was opened from. Saved, so that a rotation does not push it a second time.
    var profileOpened by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(profileOrigin) {
        if (profileOrigin == null || profileOpened) return@LaunchedEffect
        profileOpened = true
        if (profileOrigin != TopLevelDestination.Explore) nestedNav.navigateToTab(profileOrigin.route)
        nestedNav.navigate(ProfileRoute(profileOrigin)) { launchSingleTop = true }
    }
    val favoriteRepository = koinInject<FavoriteRepository>()
    koinInject<FavoriteSessionSync>()
    val gameSync = koinInject<GameSync>()
    koinInject<GameSyncTriggers>()
    koinInject<AccountProfileSessionRefresh>()
    val scope = rememberCoroutineScope()
    val connectionMonitor = koinInject<ConnectionMonitor>()
    // Coming back to the foreground is one of the triggers that sends the favorites and the games that wait.
    LifecycleResumeEffect(favoriteRepository, gameSync, connectionMonitor) {
        connectionMonitor.setVisible(true)
        scope.launch { favoriteRepository.sync() }
        gameSync.requestSync()
        onPauseOrDispose { connectionMonitor.setVisible(false) }
    }
    val entry by nestedNav.currentBackStackEntryAsState()
    val isCurrent: (KClass<*>) -> Boolean = { route -> entry?.destination?.hasRoute(route) == true }
    // Not saved: after a rotation or a process death the drawer is closed.
    val drawerState = remember { DrawerState(DrawerValue.Closed) }
    val drawerShown = drawerState.isOpen || drawerState.targetValue == DrawerValue.Open
    val drawerViewModel = koinViewModel<NavigationDrawerViewModel>()
    val drawer by drawerViewModel.state.collectAsStateWithLifecycle()

    // The drawer opens only on the first screen of Explore or of Games, so the tab under it is the
    // origin of every screen that it opens.
    fun tabUnderDrawer() =
        if (nestedNav.currentDestination?.hasRoute(GamesRoute::class) == true) TopLevelDestination.Games else TopLevelDestination.Explore

    fun openFromDrawer(navigate: (origin: TopLevelDestination) -> Unit) {
        // A second tap that arrives before the first screen is shown would push a second screen.
        if (!opensDrawer { route -> nestedNav.currentDestination?.hasRoute(route) == true }) return
        val origin = tabUnderDrawer()
        scope.launch {
            // Snapped, not animated: the tab shown again on the way back has its drawer closed,
            // and no closing animation plays over the screen that opens.
            drawerState.snapTo(DrawerValue.Closed)
            navigate(origin)
        }
    }

    val currentOnSignedIn by rememberUpdatedState(onSignedInFromProfile)
    LaunchedEffect(drawerViewModel) {
        drawerViewModel.events.collect { event ->
            when (event) {
                // The rebuilt shell shows the profile of the account, as after a sign-in from the guest profile.
                NavigationDrawerEvent.SignedIn -> currentOnSignedIn(tabUnderDrawer())
            }
        }
    }

    // Without replay: a request sent while the screen of the tab is not composed must be lost,
    // otherwise its list would jump to the top when the user returns to the tab.
    val reselectedTabs = remember { MutableSharedFlow<TopLevelDestination>(extraBufferCapacity = 1) }
    val scrollToTopRequests: @Composable (TopLevelDestination) -> Flow<Unit> = { tab ->
        remember(tab) { reselectedTabs.filter { it == tab }.map { } }
    }

    // The system back closes the drawer first. Composed inside the two destinations that open the
    // drawer, after their screen: a handler composed in the shell beside the NavHost loses to the
    // back of the navigation, which would return from Games to Explore under the open drawer.
    val drawerBackHandler: @Composable () -> Unit = {
        SystemBackHandler(enabled = drawerShown) { scope.launch { drawerState.close() } }
    }

    // Back from the first screen of a tab saves the tab, as a tap on Explore does. The default back
    // of the navigation would drop its state. Composed first in the destination of each tab other
    // than Explore, so that a handler of its screen or of the drawer wins.
    val tabBackHandler: @Composable () -> Unit = {
        SystemBackHandler(enabled = true) { nestedNav.navigateToTab(ExploreRoute) }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        // The swipe opens the drawer where its button is, and always closes it once it is open.
        gesturesEnabled = drawerShown || opensDrawer(isCurrent),
        drawerContent = {
            NavigationDrawerContent(
                state = drawer,
                onAction = { action ->
                    when (action) {
                        NavigationDrawerAction.OnHeaderClick ->
                            openFromDrawer { nestedNav.navigate(ProfileRoute(it)) { launchSingleTop = true } }
                        NavigationDrawerAction.OnFavoritesClick -> openFromDrawer { nestedNav.navigate(FavoritesRoute(it)) }
                        NavigationDrawerAction.OnMyQuizzesClick -> openFromDrawer { nestedNav.navigate(MyQuizzesRoute(it)) }
                        NavigationDrawerAction.OnGameHistoryClick -> openFromDrawer { nestedNav.navigate(GameHistoryRoute(it)) }
                        NavigationDrawerAction.OnCreateQuizClick -> openFromDrawer { nestedNav.navigate(CreateQuizRoute(it)) }
                        is NavigationDrawerAction.OnRecentQuizClick ->
                            openFromDrawer { nestedNav.navigate(QuizDetailRoute(action.quizId, it)) }
                        NavigationDrawerAction.OnFeedbackClick -> openFromDrawer { nestedNav.navigate(FeedbackRoute(it)) }
                        NavigationDrawerAction.OnSettingsClick -> openFromDrawer { nestedNav.navigate(SettingsRoute(it)) }
                        NavigationDrawerAction.OnLogInClick -> drawerViewModel.onAction(action)
                    }
                },
                // The closed sheet stays composed off screen: without this, a screen reader could reach its entries.
                modifier = if (drawerShown) Modifier else Modifier.clearAndSetSemantics { },
            )
        },
    ) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.surface,
            // Screens own their top inset (their top bar draws behind the status bar);
            // the shell only reserves room for the bottom bar, or for the system inset when it is hidden.
            contentWindowInsets = ScaffoldDefaults.contentWindowInsets.only(WindowInsetsSides.Bottom),
            bottomBar = {
                if (showsNavigationBar(isCurrent)) {
                    AppNavigationBar(navController = nestedNav, onScrollToTop = { reselectedTabs.tryEmit(it) })
                }
            },
        ) { innerPadding ->
            NavHost(
                navController = nestedNav,
                startDestination = ExploreRoute,
            ) {
                composable<ExploreRoute>(typeMap = RouteArgumentTypes) {
                    FeedScreenRoot(
                        contentPadding = innerPadding,
                        onMenuClick = { scope.launch { drawerState.open() } },
                        onProfileClick = { nestedNav.navigate(ProfileRoute(TopLevelDestination.Explore)) { launchSingleTop = true } },
                        onFavoritesClick = { nestedNav.navigate(FavoritesRoute(TopLevelDestination.Explore)) },
                        onQuizClick = { nestedNav.navigate(QuizDetailRoute(it, TopLevelDestination.Explore)) },
                        onAuthorClick = { id, name -> nestedNav.navigate(UserProfileRoute(id, name, TopLevelDestination.Explore)) },
                        onCreateQuizClick = { nestedNav.navigate(CreateQuizRoute(TopLevelDestination.Explore)) },
                        scrollToTopRequests = scrollToTopRequests(TopLevelDestination.Explore),
                    )
                    drawerBackHandler()
                }
                composable<CreateQuizRoute>(typeMap = RouteArgumentTypes) { entry ->
                    val origin = entry.toRoute<CreateQuizRoute>().origin
                    CreateQuizScreenRoot(
                        contentPadding = innerPadding,
                        onBack = { nestedNav.popBackStack() },
                        onAddSpecies = { excluded, remaining -> nestedNav.navigate(SpeciesSelectRoute(excluded, remaining)) },
                        speciesResult = entry.savedStateHandle,
                        // The form leaves the stack, so going back from the new quiz returns to the screen before it.
                        onCreated = { quizId ->
                            nestedNav.reportQuizzesChanged()
                            nestedNav.navigate(QuizDetailRoute(quizId, origin)) {
                                popUpTo<CreateQuizRoute> { inclusive = true }
                            }
                        },
                    )
                }
                composable<EditQuizRoute>(typeMap = RouteArgumentTypes) { entry ->
                    val route = entry.toRoute<EditQuizRoute>()
                    CreateQuizScreenRoot(
                        contentPadding = innerPadding,
                        onBack = { nestedNav.popBackStack() },
                        onAddSpecies = { excluded, remaining -> nestedNav.navigate(SpeciesSelectRoute(excluded, remaining)) },
                        speciesResult = entry.savedStateHandle,
                        onSaved = {
                            nestedNav.reportQuizzesChanged()
                            nestedNav.popBackStack()
                        },
                        viewModel = koinViewModel<CreateQuizViewModel>(parameters = { parametersOf(route.quizId) }),
                    )
                }
                composable<SpeciesSelectRoute>(typeMap = RouteArgumentTypes) { entry ->
                    val route = entry.toRoute<SpeciesSelectRoute>()
                    SpeciesSelectScreenRoot(
                        excludedTaxonIds = route.excludedTaxonIds,
                        remainingSlots = route.remainingSlots,
                        contentPadding = innerPadding,
                        // The form reads the selection from its own entry once this screen is popped.
                        onConfirmed = { species ->
                            nestedNav.previousBackStackEntry?.savedStateHandle?.set(
                                SpeciesSelectionResult.KEY,
                                SpeciesSelectionResult.encode(species.map { it.toDraftSpecies() }),
                            )
                            nestedNav.popBackStack()
                        },
                        onCancel = { nestedNav.popBackStack() },
                    )
                }
                composable<FavoritesRoute>(typeMap = RouteArgumentTypes) { entry ->
                    val origin = entry.toRoute<FavoritesRoute>().origin
                    FavoritesScreenRoot(
                        contentPadding = innerPadding,
                        onBack = { nestedNav.popBackStack() },
                        onProfileClick = { nestedNav.navigate(ProfileRoute(origin)) { launchSingleTop = true } },
                        onQuizClick = { nestedNav.navigate(QuizDetailRoute(it, origin)) },
                        onAuthorClick = { id, name -> nestedNav.navigate(UserProfileRoute(id, name, origin)) },
                    )
                }
                composable<QuizDetailRoute>(typeMap = RouteArgumentTypes) { entry ->
                    val route = entry.toRoute<QuizDetailRoute>()
                    // The shell shares the view model of the detail, so that the settings sheet follows
                    // the photos that arrive while it is open.
                    val detailViewModel = koinViewModel<QuizDetailViewModel>(
                        key = "quiz-detail-${route.quizId}",
                        parameters = { parametersOf(route.quizId) },
                    )
                    val detailState by detailViewModel.state.collectAsStateWithLifecycle()
                    var showGameSettings by rememberSaveable { mutableStateOf(false) }
                    QuizDetailScreenRoot(
                        quizId = route.quizId,
                        contentPadding = innerPadding,
                        onBack = { nestedNav.popBackStack() },
                        onPlay = { showGameSettings = true },
                        onAuthorClick = { id, name -> nestedNav.navigate(UserProfileRoute(id, name, route.origin)) },
                        onEdit = { nestedNav.navigate(EditQuizRoute(route.quizId, route.origin)) { launchSingleTop = true } },
                        onDeleted = { quizName ->
                            nestedNav.reportQuizzesChanged()
                            nestedNav.previousBackStackEntry?.savedStateHandle?.set(QuizzesChangedResult.DELETED_NAME, quizName)
                            nestedNav.popBackStack()
                        },
                        changedResult = entry.savedStateHandle,
                        viewModel = detailViewModel,
                    )
                    val detail = (detailState as? QuizDetailState.Content)?.detail
                    if (showGameSettings && detail != null) {
                        GameSettingsSheet(
                            photoCounts = remember(detail) { detail.photoCounts() },
                            onStart = { settings, announcedPlants ->
                                showGameSettings = false
                                nestedNav.navigate(settings.toGameRoute(route.quizId, announcedPlants = announcedPlants))
                            },
                            onDismiss = { showGameSettings = false },
                        )
                    }
                }
                composable<GameRoute>(typeMap = RouteArgumentTypes) { entry ->
                    val route = entry.toRoute<GameRoute>()
                    GameScreenRoot(
                        quizId = route.quizId,
                        settings = route.settings(),
                        resumedGameId = route.resumedGameId,
                        announcedPlants = route.announcedPlants,
                        contentPadding = innerPadding,
                        // The game and its result are one entry, so one pop returns to the detail or to Games, whatever the replays.
                        onLeave = { nestedNav.popBackStack<GameRoute>(inclusive = true) },
                    )
                }
                composable<RankingRoute>(typeMap = RouteArgumentTypes) {
                    tabBackHandler()
                    PlaceholderScreen(Res.string.feed_tab_ranking, innerPadding)
                }
                composable<SearchRoute>(typeMap = RouteArgumentTypes) {
                    tabBackHandler()
                    SearchScreenRoot(
                        contentPadding = innerPadding,
                        onShowAllQuizzes = { nestedNav.navigateToExploreList() },
                        onQuizClick = { nestedNav.navigate(QuizDetailRoute(it, TopLevelDestination.Search)) },
                        onAuthorClick = { id, name -> nestedNav.navigate(UserProfileRoute(id, name, TopLevelDestination.Search)) },
                        scrollToTopRequests = scrollToTopRequests(TopLevelDestination.Search),
                    )
                }
                composable<GamesRoute>(typeMap = RouteArgumentTypes) {
                    tabBackHandler()
                    val gamesViewModel = koinViewModel<GamesViewModel>()
                    val gamesState by gamesViewModel.state.collectAsStateWithLifecycle()
                    val origin = TopLevelDestination.Games
                    // The Games screen starts the game after its own checks, and only knows the settings.
                    var announcedPlants by rememberSaveable { mutableIntStateOf(0) }
                    GamesScreenRoot(
                        contentPadding = innerPadding,
                        onMenuClick = { scope.launch { drawerState.open() } },
                        onProfileClick = { nestedNav.navigate(ProfileRoute(origin)) { launchSingleTop = true } },
                        onFavoritesClick = { nestedNav.navigate(FavoritesRoute(origin)) },
                        onQuizClick = { nestedNav.navigate(QuizDetailRoute(it, origin)) },
                        onCreateQuizClick = { nestedNav.navigate(CreateQuizRoute(origin)) },
                        onExploreClick = { nestedNav.navigateToExploreList() },
                        onResumeGame = { quizId, settings, gameId -> nestedNav.navigate(settings.toGameRoute(quizId, gameId)) },
                        onStartGame = { quizId, settings ->
                            nestedNav.navigate(settings.toGameRoute(quizId, announcedPlants = announcedPlants))
                        },
                        scrollToTopRequests = scrollToTopRequests(origin),
                        viewModel = gamesViewModel,
                    )
                    gamesState.settings?.let { request ->
                        GameSettingsSheet(
                            photoCounts = request.photoCounts,
                            proposed = request.proposed,
                            onStart = { settings, plants ->
                                announcedPlants = plants
                                gamesViewModel.onAction(GamesAction.OnGameStart(settings))
                            },
                            onDismiss = { gamesViewModel.onAction(GamesAction.OnSettingsDismiss) },
                        )
                    }
                    drawerBackHandler()
                }
                composable<BiodexRoute>(typeMap = RouteArgumentTypes) {
                    tabBackHandler()
                    PlaceholderScreen(Res.string.feed_tab_biodex, innerPadding)
                }
                composable<ProfileRoute>(typeMap = RouteArgumentTypes) { entry ->
                    val origin = entry.toRoute<ProfileRoute>().origin
                    ProfileScreenRoot(
                        contentPadding = innerPadding,
                        onBack = { nestedNav.popBackStack() },
                        onSignedIn = { onSignedInFromProfile(origin) },
                        onOpenSettings = { nestedNav.navigate(SettingsRoute(origin)) { launchSingleTop = true } },
                        onOpenAccount = { nestedNav.navigate(AccountRoute(origin)) { launchSingleTop = true } },
                        onOpenMyQuizzes = { nestedNav.navigate(MyQuizzesRoute(origin)) { launchSingleTop = true } },
                        onOpenGameHistory = { nestedNav.navigate(GameHistoryRoute(origin)) { launchSingleTop = true } },
                        onQuizClick = { nestedNav.navigate(QuizDetailRoute(it, origin)) },
                        onCreateQuizClick = { nestedNav.navigate(CreateQuizRoute(origin)) },
                        onExploreClick = { nestedNav.navigateToExploreList() },
                    )
                }
                composable<MyQuizzesRoute>(typeMap = RouteArgumentTypes) { entry ->
                    val origin = entry.toRoute<MyQuizzesRoute>().origin
                    MyQuizzesScreenRoot(
                        contentPadding = innerPadding,
                        onBack = { nestedNav.popBackStack() },
                        onQuizClick = { nestedNav.navigate(QuizDetailRoute(it, origin)) },
                        onCreateQuizClick = { nestedNav.navigate(CreateQuizRoute(origin)) },
                        onEditQuiz = { nestedNav.navigate(EditQuizRoute(it, origin)) { launchSingleTop = true } },
                        changedResult = entry.savedStateHandle,
                    )
                }
                // Pushed without launchSingleTop: a profile opened from a quiz of another profile is a new
                // entry, and back unwinds one screen at a time.
                composable<UserProfileRoute>(typeMap = RouteArgumentTypes) { entry ->
                    val route = entry.toRoute<UserProfileRoute>()
                    UserProfileScreenRoot(
                        userId = route.userId,
                        username = route.username,
                        contentPadding = innerPadding,
                        onBack = { nestedNav.popBackStack() },
                        onOpenPublicQuizzes = { username ->
                            nestedNav.navigate(PublicQuizzesRoute(route.userId, username, route.origin)) { launchSingleTop = true }
                        },
                        onQuizClick = { nestedNav.navigate(QuizDetailRoute(it, route.origin)) },
                    )
                }
                composable<PublicQuizzesRoute>(typeMap = RouteArgumentTypes) { entry ->
                    val route = entry.toRoute<PublicQuizzesRoute>()
                    PublicQuizzesScreenRoot(
                        userId = route.userId,
                        username = route.username,
                        contentPadding = innerPadding,
                        onBack = { nestedNav.popBackStack() },
                        onQuizClick = { nestedNav.navigate(QuizDetailRoute(it, route.origin)) },
                    )
                }
                composable<GameHistoryRoute>(typeMap = RouteArgumentTypes) { entry ->
                    val origin = entry.toRoute<GameHistoryRoute>().origin
                    GameHistoryScreenRoot(
                        contentPadding = innerPadding,
                        onBack = { nestedNav.popBackStack() },
                        onQuizClick = { nestedNav.navigate(QuizDetailRoute(it, origin)) },
                        onExploreClick = { nestedNav.navigateToExploreList() },
                    )
                }
                composable<SettingsRoute>(typeMap = RouteArgumentTypes) { entry ->
                    val origin = entry.toRoute<SettingsRoute>().origin
                    SettingsScreenRoot(
                        contentPadding = innerPadding,
                        onClose = { nestedNav.popBackStack() },
                        onOpenAccount = { nestedNav.navigate(AccountRoute(origin)) { launchSingleTop = true } },
                        onOpenFeedback = { nestedNav.navigate(FeedbackRoute(origin)) { launchSingleTop = true } },
                        onOpenCredits = { nestedNav.navigate(CreditsRoute(origin)) { launchSingleTop = true } },
                        // The rebuilt shell shows the profile of the account, as after a sign-in from the guest profile.
                        onSignedIn = { onSignedInFromProfile(origin) },
                    )
                }
                composable<AccountRoute>(typeMap = RouteArgumentTypes) {
                    AccountScreenRoot(contentPadding = innerPadding, onBack = { nestedNav.popBackStack() })
                }
                composable<FeedbackRoute>(typeMap = RouteArgumentTypes) {
                    FeedbackScreenRoot(contentPadding = innerPadding, onClose = { nestedNav.popBackStack() })
                }
                creditsDestinations(nestedNav, innerPadding)
            }
        }
    }
}

/**
 * Tells the screen under the current one, and the My quizzes screen when it is further down the
 * stack, that they must load their quizzes again. Each reads it once it is shown again.
 */
private fun NavController.reportQuizzesChanged() {
    val myQuizzes = try {
        getBackStackEntry<MyQuizzesRoute>()
    } catch (e: IllegalArgumentException) {
        // The stack holds no My quizzes screen.
        null
    }
    setOfNotNull(previousBackStackEntry, myQuizzes).forEach { it.savedStateHandle[QuizzesChangedResult.CHANGED] = true }
}

// The shell maps between the two features, so that neither depends on the other.
private fun QuizDetail.photoCounts(): List<Int> = toPlayableQuiz().plants.map { it.photos.size }

private fun SpeciesCandidate.toDraftSpecies() = DraftSpecies(taxonId, vernacularName, scientificNameFull)
