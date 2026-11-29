# App shell & bottom navigation — design

**Date:** 2026-07-13
**Status:** approved, pending implementation

## Problem

The bottom navigation bar (`FeedNavigationBar`) and its tab model (`FeedTab`, with
tabs Explore / Ranking / Search / Species / Profile) live inside the **explore**
feature at `features/explore/presentation/feed/`. Two issues:

1. **Wrong owner.** These five tabs are top-level app destinations — each is (or will
   become) its own feature. The explore feature should not own the navigation surface
   for four sibling features.
2. **Not real navigation.** Tapping a tab only mutates `FeedState.selectedTab` in the
   explore ViewModel; it routes nowhere. Only the Explore tab has real content today.

## Approach

Extract an **app-level shell** (standard Now-in-Android pattern): a `Scaffold` that
owns the `NavigationBar` and hosts a **nested `NavHost`** for the top-level
destinations. Each tab becomes a real route. The explore feature keeps only its own
screen content.

Navigation is two-tiered:

- **Outer NavHost** (`App.kt`) — auth-driven: `OnboardingGraph`, `Main` (the shell),
  `DebugProfile`. Unchanged except `Route.Feed` → `Route.Main`.
- **Nested NavHost** (inside the shell) — the five top-level tabs. Isolated from auth
  navigation, so tab state is contained and the auth `LaunchedEffect` targets the shell
  as a whole.

## Target structure

```
app/
  App.kt          # outer NavHost: OnboardingGraph, Main→AppShell, DebugProfile
  Route.kt        # + Route.Main (authenticated shell)
  shell/
    AppShell.kt             # Scaffold(bottomBar) + nested NavHost (5 tabs)
    TopLevelDestination.kt  # enum: route (@Serializable object) + icon + label
    AppNavigationBar.kt     # ex-FeedNavigationBar, drives the nested nav
    PlaceholderScreen.kt    # centered title for the not-yet-built tabs
```

## Components

### `TopLevelDestination` (replaces `FeedTab`)

An enum whose entries each carry:

- `route` — a `@Serializable data object` route used by the nested NavHost for
  type-safe navigation,
- `icon` — the Lucide `ImageVector`,
- `labelRes` — the existing `feed_tab_*` `StringResource`.

Entries: `Explore`, `Ranking`, `Search`, `Species`, `Profile`. The `icon()` / `labelRes()`
`when`-mappings currently in `FeedNavigationBar` move onto this enum. String resources
(`feed_tab_*`) stay in shared `composeResources` — they are already common.

### `AppNavigationBar` (replaces `FeedNavigationBar`)

Stateless-ish bottom bar. Iterates `TopLevelDestination.entries`, renders a
`NavigationBarItem` per entry. Reads the nested controller's
`currentBackStackEntryAsState()` to determine the selected tab. On tap:

```kotlin
nestedNav.navigate(destination.route) {
    popUpTo(nestedNav.graph.findStartDestination().id) { saveState = true }
    launchSingleTop = true
    restoreState = true
}
```

This is the standard bottom-nav idiom: it preserves each tab's back stack and state
across switches, and avoids stacking duplicate destinations.

### `AppShell`

```kotlin
@Composable
fun AppShell() {
    val nestedNav = rememberNavController()
    Scaffold(
        bottomBar = { AppNavigationBar(navController = nestedNav) },
    ) { innerPadding ->
        NavHost(
            navController = nestedNav,
            startDestination = TopLevelDestination.Explore.route,
        ) {
            composable<ExploreRoute> { FeedScreenRoot(contentPadding = innerPadding) }
            composable<RankingRoute> { PlaceholderScreen(title = ..., padding = innerPadding) }
            composable<SearchRoute>  { ... }
            composable<SpeciesRoute> { ... }
            composable<ProfileRoute> { ... }
        }
    }
}
```

The shell owns **only** the `bottomBar`. It passes `innerPadding` (bottom-bar height)
down to each tab screen.

### `PlaceholderScreen`

Small composable: centered title text. Used by the four not-yet-built tabs.

## Explore feature changes

- **Delete** `features/explore/presentation/feed/FeedTab.kt`.
- **Delete** `features/explore/presentation/feed/components/FeedNavigationBar.kt`.
- `FeedState`: remove `selectedTab`.
- `FeedAction`: remove `OnTabSelect`.
- `FeedViewModel`: remove the `OnTabSelect` branch.
- `FeedScreen`: remove the `bottomBar` slot. Keep the **FAB, search bar, and content**.
  Accept the shell's `innerPadding` (or a `contentPadding` param) and apply it. The FAB
  stays here — it is contextual to explore (create / play a quiz), not app-level.

## Decisions

- **FAB stays in explore**, not hoisted to the shell. The shell provides only the
  bottom bar. (ponytail: don't hoist a contextual action speculatively.)
- **The four empty tabs are real `PlaceholderScreen` destinations**, not fake features.
  Each grows into its own feature later, replacing the placeholder in the shell's NavHost.
- **Nested NavHost** (not a single flat NavHost with route-conditional bottom bar): keeps
  auth navigation and tab navigation cleanly separated, matching the existing outer graph.

## Verification

- Build: `:androidApp:assembleDebug` + `:shared:iosSimulatorArm64Test`.
- Manual: login → lands on Explore tab with content; tabs switch and highlight
  correctly; each tab preserves its state across switches; logout returns to onboarding.
- No stale references to `FeedTab` / `FeedNavigationBar` / `selectedTab` / `OnTabSelect`.
```
