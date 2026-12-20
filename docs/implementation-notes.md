# Implementation notes

Technical rules and pitfalls that the code does not make obvious, grouped by OpenSpec
capability after the general ones. The behavior itself is in the specs of the `plantaludum` store. Update or remove
a note when the code it describes changes.

## General

- AppAuth is `compileOnly` in `:shared` and `implementation` in `:androidApp`, which owns the manifest. Otherwise the manifest merge of the `:shared` host tests fails on the missing `appAuthRedirectScheme`.
- Room migration tests live in `iosTest`, because the bundled SQLite driver does not load in Android host tests. Migrations on Android are only proven on a device.
- No foreign key cascade may cross from a cache table to a durable table. Each Room entity states its cache or durable policy in its KDoc, and `CacheMaintenanceDao.clearCache()` is the only place that lists the disposable tables.
- Room entities and DAOs stay in `core/database`, which never imports a feature domain model. Features reach it through a local data source that speaks in domain models.
- The Android locale formatters use `java.text`, created per call because they are not thread-safe, and not `java.time`, because minSdk is 24 and core library desugaring is off.
- The iOS side of `SystemBackHandler` uses a deprecated Compose `BackHandler`. Migrate it to `NavigationEventHandler` once `navigationevent-compose` is on the iOS classpath.

## quiz-feed

- Writing the feed cache needs a cached plant row for every species of a quiz because of the foreign key, while quiz creation does not check that taxon ids exist, so test any cache change with an unregistered taxon.
- A plant first cached without a preview image stays fresh for 30 days without one: the image is shown online from the response but is missing offline until the entry expires.
- iNaturalist original photo URLs are rewritten to the large rendition at display time only, so that the cache and the API keep the original URL.

## quiz-search

- In the app, Relevance is expressed by sending no sort parameter; giving sort a default in the API or SDK would silently disable relevance ranking.
- The Search list scrolls to the top through a one-shot event, not an effect keyed on the term, otherwise returning from a quiz detail loses the scroll position.
- The app offers My quizzes only when the profile has a subject: a missing author would make the API return every community quiz.
- The app keeps a custom `QuizSearchBar` because the Material 3 `SearchBar` opens a full-screen container that would break the persistent field.

## quiz-detail

- Combine the screen state with the favorites store at every emission; copying the favorite state when the detail loads keeps a stale heart if the store emits during the request.
- The shared safeCall helper folds 404 into UNKNOWN, so a screen that must tell "gone" from "failed" has to read the HTTP status itself.
- Parse and format date-only API values in UTC, otherwise a negative device offset moves the day.
- The shell has one NavHost for every tab, so a pushed route must carry its origin for the bottom bar to keep the right tab selected.

## quiz-favorites

- Favorites and their send queue live in their own local tables, outside CacheMaintenanceDao.clearCache(), because sign-out clears the cache; the isFavorite column of the cached quiz table is inert and must not be used as a source of state.
- Every server write for a favorite goes through the pending-operation queue, including online toggles and the push at sign-in; never call the likes API directly from a screen.
- An operation is closed only if the stored one still has the same account and wanted state as the one sent, so that a newer toggle made during the request is not lost.
- The HTTP client caches the bearer token: clearAuthTokens() must run on an account change before any favorite request, otherwise a like can be written to the previous account.
- Like times are stored as fixed-width UTC text with milliseconds because the local store sorts them as strings; Instant.toString() drops a zero fraction and breaks the order.

## quiz-creation

- The mobile MIN_SPECIES and MAX_SPECIES constants mirror the API domain by hand: no test compares them across the two repositories, unlike the API contract constants, so change them together.
- `safeCall` turns 400, 401 and 403 into one `UNKNOWN` error. A feature that needs a distinct message must read the HTTP status itself, as `DefaultQuizCreateRepository` does.

## species-search

- The app always sends includePreview explicitly, so that the default of the Photo toggle and the default of the API can change independently.

## vernacular-names

- iOS: read the device language from NSLocale.preferredLanguages, never from NSLocale.currentLocale, which is limited to the languages the app is translated into and would report English on a German device.
- App cache: the language marker of a cached plant is the language requested, not the language of the served name, because the API can answer in English; marking the served language would make every English fallback stale forever.
- App repositories read the device language before sending the request, so that the cache marker matches the Accept-Language header that was sent.

## media-licensing

- The app matches licence codes longest first because CC_BY_NC_SA contains CC_BY_NC, which contains CC_BY; a new API licence code needs a label in ImageAttribution.kt, otherwise only its underscores are replaced.

## user-session

- The bearer token cached by the API client is cleared only by the favorites sync when the profile subject changes (FavoritesModule.kt, DefaultFavoriteRepository.currentSubject); any other request sent just after an account switch can still carry the old token, so a new feature that writes account data must wait for this purge or trigger it.
- Only AuthException.Rejected (400 or 401 from the token endpoint) may end a session; any new failure type of the refresh must stay out of it, otherwise an offline relaunch signs the user out.

## app-navigation

- Switch to a top-level tab only with navigateToTab; a plain navigate stacks a copy of the tab and loses its saved state.
- All tabs share one flat nested NavHost, so a pushed screen belongs to no tab. `QuizDetailRoute`, `FavoritesRoute`, `ProfileRoute` and `CreateQuizRoute` carry an `origin`, the tab the user started from, and a screen passes its own origin to the screens it opens. Give an origin to a new pushed route and add it to `originOf`, otherwise no tab is selected. An origin has a default value, so that a route saved by an earlier version can still be read.
- The profile is a pushed screen, not a tab: open it with a plain navigate and launchSingleTop. navigateToTab would pop the screen under it, so going back would not return there.
- AppShell shares the view model of the Games screen, as it does for the detail, to place the settings sheet over it. Games opens the favorites, the profile, the creation form and a detail with the origin `Games`.
- A full-screen flow without the bottom bar must be added to HIDDEN_NAV_ROUTES in AppShell; contentPadding then carries only the system bottom inset, and the screen handles the top inset and the keyboard itself.
- A pushed screen returns its result through the savedStateHandle of the previous back stack entry, and AppShell maps the types between the two features so that neither depends on the other.

## quiz-play

- The rules live in `features/quiz-play/domain` as pure functions (generator, reducer, clock); the view model only connects them. Add a rule there with a seeded test, not in the view model.
- Photo sharing: a plant with one photo gives one question; otherwise two questions take `min(k, ceil(p / 2))` then `min(k, floor(p / 2))` photos after a shuffle, and no photo is repeated in a game. The generator accepts any number of photos per plant.
- The clock reads a monotonic `TimeSource` on demand; the ticker only refreshes the display and notices the end of the limit. The ticker job is tracked apart from the clock, because the clock is paused before the state changes when an answer is shown.
- The time runs only while a question waits for an answer, no confirmation is open and the screen is resumed. `GameScreenRoot` reports resume and pause; a new game starts paused until the first resume.
- `runTest` runs the pending tasks of the scheduler before it returns, so a view model test that ends with the time running never finishes. `GameViewModelTest.gameTest` puts every game in the background at the end.
- `GameRoute` carries the settings as flat values, because a route holds only simple types. The game and its result are one back stack entry, so leaving is one `popBackStack<GameRoute>(inclusive = true)`.
- The quiz detail view model is created in `AppShell` with an explicit key and passed to the screen, so that the settings sheet reads the same state as the detail.
- The last settings are an opaque string for `UserPreferences`; `GameSettingsCodec` owns the format, and an unreadable value gives Intermediate.
- Durations use a non-breaking space before the unit (`20\u00A0s`), otherwise the unit wraps alone on a line.
- The offline snapshot of a favorite has one photo per plant at most: the detail shows a connection message instead of the settings, and the game treats it as a connection error.
- A game is saved at its start, each time an answer is shown, on each "Continue", on pause and on leave, and it is completed when the result appears. An answer that is only selected is never saved. The id of the game goes to the `SavedStateHandle`, which wins over `resumedGameId` of the route: the system then restores the same game, finished or not.
- The writes of a game run one after the other in the application scope, not in `viewModelScope`, so that closing the screen does not cancel the last one. Leaving and "Replay" wait for the last write before they go on. A write that fails does not stop the game, which goes on in memory.
- Only one game can be resumed, so "Start the game" and "Replay" ask before a new game replaces it, with the same `AbandonGameDialog`. The view model that starts the game asks `QuizGameRepository.hasGameInProgress()`; nothing is abandoned before the new game is ready, in `QuizGameRepository.start`.
- The comparison of a mistake is a field of `GameUiState.Playing` and `Finished`, not a route, so the game stays one back stack entry. `GameScreen` owns the scroll state of the result, because the result leaves the composition while a mistake is compared.
- `comparison(questionIndex, plants)` in the domain chooses the photos from the questions alone, never from the progress of the game: the result must show the same photos as the game did.
- The system back goes through `GameAction.OnBack`, which closes a comparison first. The cross keeps `OnLeaveClick`.
- Compose UI tests (`runComposeUiTest`) live in `iosTest`, because the Android host tests have no Robolectric. They read the texts with `stringResource` inside the composition, since the language of the simulator is not fixed.
- Interim rules, each removed by its issue:
  - At most three photos per plant come from the API, so "3 photos" shows 2 at most and a replay can show the same photos (PLANT-79).
  - The limit starts with the question, even if the photo is not loaded yet, and photos are not preloaded (PLANT-76).

## quiz-game-history

- `quiz_game` is a durable table: it stays out of `CacheMaintenanceDao.clearCache()`, so sign-out keeps the games, and it has no foreign key to the cache tables `quiz` and `taxon`. A row carries every plant, photo and question of its game.
- Only `DefaultQuizGameRepository` reads the account. Every query of `QuizGameDao` takes the subject and keeps the rows of this account and those without an account; add a query the same way, never a filter in a screen.
- The owner of a game is the account signed in when it starts. Nothing attaches a guest game to an account (PLANT-78).
- The content of a game is JSON written by the classes of `features/quiz-play/data/local/SavedGameJson.kt`, not by the domain models. Never rename one of their properties, and give a default value to a new one, otherwise the games already saved become unreadable. A row that cannot be read is logged and treated as absent.
- `QuizGameDao.updateProgress` only touches a game in progress, so a late save cannot bring back a game that was abandoned or completed.
- The repository of the games is tested in `iosTest` on a real Room database, for the same reason as the migrations. `RoomMigration6To7Test` opens a v6 file with Room itself, which compares the migrated schema with the entities.
- The Games screen is `features/quiz-play/presentation/games`. Its three sections come from independent flows of the device (games, favorites through `FavoriteRepository`, profile), so no section waits for another, and nothing is requested when the tab opens.
- The network is used at a tap only. The resume card waits `ACCESS_CHECK_TIMEOUT` (3 s) for `QuizDetailRepository.load`: only `NotFound` abandons the game, every other outcome resumes it from the device, and the loaded quiz is never used, so the questions cannot change.
- The API answers the same 404 for a private quiz when the request has no token. `GamesViewModel.isGone` therefore asks `AccessTokenSource` first: a signed-in user without a valid token learns nothing from a 404, and the game resumes.
- The line of a recent quiz opens the detail of the quiz, and only navigates. Its replay button loads the quiz, because the settings need the photos of each plant. `GameSettingsSheet` takes `proposed`, the settings of the last finished game, instead of the last settings of the device. One `GameSettingsViewModel` serves every quiz of the Games entry, so `OnOpen` resets it.
- The day of a recent game comes from `LocaleFormatter.relativeDay`, which counts calendar days in the time zone of the device. The screen reads the time again at each resume, so that "Today" does not outlive midnight.
- The resume card shows a photo of the question reached: nothing on it may name the plant, on screen or in the semantics. Its credit is over the photo; the smaller photos are credited in "Photo credits".
- Build a screen from Material 3 components (`Card`, `ListItem`, `IconButton`) and from `core/ui` (`SectionTitle`) before drawing anything by hand, so that the app looks the same everywhere.
