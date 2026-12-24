# Implementation notes

Technical rules and pitfalls that the code does not make obvious, grouped by OpenSpec
capability after the general ones. The behavior itself is in the specs of the `plantaludum` store. Update or remove
a note when the code it describes changes.

## General

- Follow the [shared integration test guide](integration-tests.md) for cross-layer scenarios. Android device and iOS simulator tests share Compose and in-memory Room through `commonIntegrationTest`. The host suite stays independent of devices.
- AppAuth is `compileOnly` in `:shared` and `implementation` in `:androidApp`, which owns the manifest. Otherwise the manifest merge of the `:shared` host tests fails on the missing `appAuthRedirectScheme`.
- Room migration tests live in `iosTest`, because the bundled SQLite driver does not load in Android host tests. Migrations on Android are only proven on a device.
- No foreign key cascade may cross from a cache table to a durable table. Each Room entity states its cache or durable policy in its KDoc, and `CacheMaintenanceDao.clearCache()` is the only place that lists the disposable tables.
- Room entities and DAOs stay in `core/database`, which never imports a feature domain model. Features reach it through a local data source that speaks in domain models.
- The Android locale formatters use `java.text`, created per call because they are not thread-safe, and not `java.time`, because minSdk is 24 and core library desugaring is off.
- The iOS side of `SystemBackHandler` uses a deprecated Compose `BackHandler`. Migrate it to `NavigationEventHandler` once `navigationevent-compose` is on the iOS classpath.

## quiz-feed

- Writing the feed cache needs a cached plant row for every species of a quiz because of the foreign key, while quiz creation does not check that taxon ids exist, so test any cache change with an unregistered taxon.
- A plant first cached without a preview image stays fresh for 30 days without one: the image is shown online from the response but is missing offline until the entry expires.
- iNaturalist original photo URLs are rewritten to the large rendition at display time only, so that the cache and the API keep the original URL. The rendition keeps the extension of the original, case included: `large.jpg` of an `original.jpeg` is a 404, which a game shows as a photo that does not load.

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
- The HTTP client caches the bearer token: the favorites ask `AccountGate.currentSubject()` before any request, which drops it on an account change, otherwise a like can be written to the previous account.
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
- The welcome photos come from `GET /api/v1/observations/random-images`, no longer from GBIF. The last draw is kept for 24 hours as JSON in the preferences DataStore (`DataStoreWelcomePhotoCache`), not in Room. An expired draw is still shown when the call fails. A draw dated in the future, after the clock was set back, counts as expired. DataStore accepts one active instance per file, so the preferences file has a single Koin `single<DataStore<Preferences>>`, shared by `DataStoreUserPreferences` and the cache. Never create a second instance on the same file.
- `ImageAttribution` and `attributionLabel` live in `core/ui/components`, shared by explore, quiz-play and onboarding.

## user-session

- The bearer token cached by the API client is cleared only by `AccountGate` (`core/auth`), when a caller asks `currentSubject()` and the profile subject is not the one of the previous call. The favorites sync and the games sync are its callers, and they share one instance. Any other request sent just after an account switch can still carry the old token: a new feature that writes account data must ask the same gate before it sends, never detect the change itself.
- Only AuthException.Rejected (400 or 401 from the token endpoint) may end a session; any new failure type of the refresh must stay out of it, otherwise an offline relaunch signs the user out.
- The guest choice is one boolean of the preferences DataStore, behind `GuestChoiceStore` (`core/auth`), and only `SessionRepository` writes it. It is not in the secure storage: it is not a secret, and the iOS Keychain survives a reinstall, after which the Welcome screen must come back. Clearing the app data removes it with the file.
- The choice is cleared in `SessionRepository.authenticate`, awaited before the state becomes `Authenticated`, and never at sign-out. A session that ends later, by a sign-out or a rejected refresh, at launch or not, therefore finds no choice and leads to the Welcome screen without a rule of its own. Do not clear it from a collector of the state: the process could be killed between the sign-in and the write.
- A failed write of the choice is logged in `SessionRepository` and never blocks the guest or the sign-in.
- `AppEntry` (`core/auth`) decides where the app opens from the session state and the choice: `Loading` until both are known, `Main` for a session or a remembered guest, `Welcome` otherwise. `App.kt` keeps the first decided value only and shows an empty themed surface before it, so neither the Welcome screen nor the main area flashes.
- `AuthenticationAttempt` is the shared wrapper of a sign-in or sign-up started from a screen (Welcome, profile): one attempt at a time, nothing shown on a cancellation or a failure. Use one instance per view model.
- An account action (edit the profile, change the password, delete the account) is the usual authorization request with one more parameter, `kc_action`, whose values are in `AccountAction` (`core/auth/model`). `AuthRequest.additionalParameters` carries it to AppAuth on both platforms, and `AuthResult.responseParameters` brings back `kc_action_status`. Do not open the account console of the server instead: it gives no signal when the user is done.
- `AuthService.accountAction` returns the tokens of the code without storing them, unlike `login` and `register`. `SessionRepository.accountAction` is the only caller and the only place that decides what to do with them. The server sends a code after a success and after a cancellation alike, and the tokens of that code replace the stored ones: this is how a new username reaches `ProfileSource.profile`, with no refresh.
- The subject check lives in `SessionRepository.accept`: the tokens of an account action are stored only when their `sub` is the one of the stored tokens. The user can sign in with other credentials in the browser, and that must never switch the account of the app. The other tokens are dropped and nothing is shown.
- The server never returns to the app after a confirmed deletion: the user closes the browser, which AppAuth reports as a cancellation. `SessionRepository.checkDeletion` therefore refreshes after a deletion page that brought no code, whatever the age of the access token and without the 30-second brake. Refused means deleted. Unreachable means unknown, and the session stays.
- The "deletion started" flag is one boolean of the preferences DataStore, behind `AccountDeletionStore` (`core/auth`), written by `SessionRepository` only. It is set before the browser opens, because the process can be killed while the page is shown. It is cleared by a code, by any successful refresh, by a sign-in and by a sign-out. While it is set, `SessionRepository.refresh` treats a refused session as a deletion. It is in the preferences file and not in the secure storage for the same reason as the guest choice.
- A refused session has two outcomes, both in `SessionRepository.refresh`: without the flag, `authService.logout()` and the cache is kept; with the flag or after the deletion page, `DeviceWipe.wipe()` and no server logout, because the account no longer exists. Do not add a third place that ends a session.
- `DefaultDeviceWipe` (`core/auth/service`) erases the stored tokens, every Room table (`DeviceMaintenanceDao.clearEverything`, one transaction), the whole preferences file and the image caches (`ImageCache`, `core/ui`). Each store is erased even when another one fails. A new store of the device must be added to it. A new Room table needs its `DELETE` in `DeviceMaintenanceDao`: `DeviceWipeStoreTest` (`iosTest`) reads the tables from the database and fails for one that the wipe leaves with a row.
- `CacheMaintenanceDao` stays the sign-out purge and lists the cache tables only. `DeviceMaintenanceDao` is not a superset to reuse at sign-out: the games and the favorites must survive it.

## app-navigation

- Switch to a top-level tab only with navigateToTab; a plain navigate stacks a copy of the tab and loses its saved state.
- All tabs share one flat nested NavHost, so a pushed screen belongs to no tab. `QuizDetailRoute`, `FavoritesRoute`, `ProfileRoute`, `MyQuizzesRoute`, `GameHistoryRoute`, `SettingsRoute`, `AccountRoute` and `CreateQuizRoute` carry an `origin`, the tab the user started from, and a screen passes its own origin to the screens it opens. Give an origin to a new pushed route and add it to `originOf` and to `pushedRoute` (`AppNavigationBar`), otherwise no tab is selected. An origin has a default value, so that a route saved by an earlier version can still be read.
- An enum argument of a route works by itself on Android only. On iOS the graph fails when it is built, at the first composition of the shell. The enum must be `@Serializable`, be listed in `RouteArgumentTypes` (`app/shell/RouteArguments.kt`), and every `composable<...>` of the shell passes `typeMap = RouteArgumentTypes`. `RouteArgumentsTest` (`iosTest`) builds a graph with these routes; add a new route with an enum to it.
- The profile is a pushed screen, not a tab: open it with a plain navigate and launchSingleTop. navigateToTab would pop the screen under it, so going back would not return there.
- The root `NavHost` is composed once, with the start destination decided by `AppEntry`. After that the root navigation reacts to events only: a sign-in on the Welcome screen opens `Route.Main`, a session that ends after being authenticated opens the Welcome screen. A guest choice stored on the Welcome screen moves nothing by itself.
- A sign-in from the guest profile does not navigate inside the shell: `App.kt` replaces `Route.Main` by a new one that carries `profileOrigin`, so that no tab keeps content loaded without a token. The new `AppShell` selects that tab and pushes the profile once (`rememberSaveable`, so a rotation does not push it again). `profileOrigin` is the name of the tab as a string, because the navigation library cannot read an enum argument outside Android.
- The profile is the only way to `SettingsRoute`, and the Account screen is pushed from the settings or from the profile ("Edit my profile"). Both hide the bar but keep the origin of the profile, so that the tab is selected again once the user is back on the profile. They close with a plain `popBackStack`, which shows the screen they were opened from.
- `MyQuizzesRoute` and `GameHistoryRoute` are pushed from the profile with its origin and keep the bottom bar, so they stay out of `HIDDEN_NAV_ROUTES`. They open a quiz detail and the creation form with the same origin, and "Explore quizzes" goes through `navigateToTab(Explore)`.
- The creation form sets `QuizCreatedResult.KEY` on the `savedStateHandle` of the previous entry when a quiz is created. My quizzes reads it once it is shown again and reloads; the other screens that open the form ignore it.
- A sign-in from the settings of a guest sends `SettingsEvent.SignedIn`, and the shell calls the same `onSignedInFromProfile(origin)` as the guest profile: the rebuilt shell shows the profile of the account, not the settings.
- A sign-out and an account deletion navigate nowhere themselves: `SessionRepository` sets the state to `Unauthenticated`, and `App.kt` replaces `Route.Main` by the Welcome screen, whatever the screen shown.
- AppShell shares the view model of the Games screen, as it does for the detail, to place the settings sheet over it. Games opens the favorites, the profile, the creation form and a detail with the origin `Games`.
- A full-screen flow without the bottom bar must be added to HIDDEN_NAV_ROUTES in AppShell; contentPadding then carries only the system bottom inset, and the screen handles the top inset and the keyboard itself.
- A pushed screen returns its result through the savedStateHandle of the previous back stack entry, and AppShell maps the types between the two features so that neither depends on the other.

## user-profiles

- `features/profile` is one screen on one route, `ProfileRoute`, with two contents chosen by `ProfileSource.profile`: the guest content when it is null, the account content otherwise. The avatar is always drawn and opens it for both; `AvatarButton` takes the profile, null for a guest, and is announced "open profile" in both cases.
- The figures of a guest are derived from `quiz_game`, through `QuizGameRepository.observeFinishedGames()`: the end time of the completed games visible to a guest. The profile shows no number of species, so the content of a game is not read.
- The games of the device are read for a guest only: the device holds a part of the games of an account. The figures of an account come from the API, `GET /user-profiles/me` (member-since date) and `GET /quiz-statistics?timeZone=` (finished games and the week), through `AccountProfileRepository` (`features/profile`). The week is built by the server in the IANA zone sent, `calendar.timeZone.id`; never compute a figure of an account from `quiz_game`.
- `ApiClient` builds `userProfiles` and `quizStatistics` itself over the HTTP client of the SDK, because the `PlantaludumClient` facade does not expose them yet. Move them to the facade when the SDK does.
- `account_profile` is a cache table with one row per account, keyed by the subject. `refresh()` calls both endpoints together and writes the row only when both answered, so the member-since date and the figures are from one moment. It asks `AccountGate` before the requests and before the write, and drops an answer whose `id` is not the subject. `observe()` follows the signed-in subject, so a row is never read for another account. `clearCache()` erases the table at sign-out, and `DeviceMaintenanceDao` at a wipe.
- A request that got no answer is `NO_INTERNET` in `PlantaludumAccountProfileRemoteDataSource`, as in the quiz detail: `safeCall` gives `UNKNOWN` for most failures of the connection, and the profile shows a message of its own for a missing connection.
- `ProfileState.Account` carries the username and the initials of the session in every state, and `AccountContent`: `Loading` only while nothing is kept and a request runs, `Loaded(figures, isStale)` as soon as a row is kept, `Error(kind)` after a failure with nothing kept. The failure belongs to one collection of the state, which restarts with the profile of the session, so nothing is carried to another account.
- The profile asks again when its state starts to be collected, at each resume, at "Retry" and at each `GameSync.gamesSent`. A resume or a retry during a request is dropped; a sync signal during a request is kept for a second request, because the first answer may predate the games sent.
- `AccountFigures` is ready to draw: the `MemberSince` duration, and the week as seven counts or null when the first day kept is not the Monday of the current week of the device. The finished games stay in that case.
- Calendar days are counted with kotlinx-datetime (`LocalDate` in a `TimeZone`), never with an offset or spans of 24 hours. `Calendar` (`core/domain`) gives the zone of the device and the current instant; inject it, and use `FixedCalendar` in tests. On Android below API 26 kotlinx-datetime needs core library desugaring, enabled in `:androidApp`.
- `guestFigures` (`features/profile/domain`) is pure: it takes the instant and a `TimeZone`, and gives the finished games of each day of the week, from Monday to Sunday whatever the locale. A game counts on the local date it ended. The view model reads the instant again each time the screen is resumed. `WeekCard` takes these seven counts and nothing of a guest.
- `memberSince` (`features/profile/domain`) is pure: two `LocalDate` give `Today`, then days up to 6, weeks below one calendar month, months below one calendar year, and years.
- The profile has no sign-out. The gear icon of its top bar opens the settings, for a guest and for an account.
- `WeekCard` and `FinishedGamesCard` (`presentation/components`) are the same components for a guest and an account. A week without an active day reads "No game".
- A sign-in from the profile sends `ProfileEvent.SignedIn`, and the shell asks `App.kt` to rebuild the main area (see app-navigation).
- The profile of an account has two more sections, "My quizzes" and "Game history", each a `ProfileSection` (`Loading`, `Loaded(content, isStale)`, `Failed`) fed by its own repository: `MyQuizzesRepository.observePreview()` (`features/my-quizzes`) and `GameHistoryRepository.observePreview()` (`features/quiz-play`). A guest has neither.
- Each section has its own `Refresher` beside the one of the figures, so no part of the profile waits for another and each fails alone. The three are asked on the same requests (collection start, resume, "Retry" of the figures, `gamesSent`); the "Retry" of a section asks for that section only. `isStale` is in the state but nothing draws it: a section kept stays shown as it is.
- `account_profile_section` is a cache table with one row per account and section (`AccountProfileSection`), whose content is JSON. `AccountSectionCache` (`core/data`) is the only reader and writer: it follows the signed-in subject, asks `AccountGate` before the request and before the write, and treats a row it cannot decode as absent. Add a section by adding a value to the enum and one cache, not a table. `clearCache()` erases the table at sign-out, and `DeviceMaintenanceDao` at a wipe.
- The JSON of a section is written by private classes next to its repository, not by the domain models. Give a default value to a new property and never rename one, or the rows kept become unreadable until the next refresh.
- "Photo credits" of the profile lists the photos of both sections. `PhotoCredit`, `PhotoCreditsSheet` and `PhotoCreditsButton` are in `core/ui/components`, shared with the Games screen, My quizzes and the Game history.

## my-quizzes

- `features/my-quizzes` lists the quizzes of the signed-in user from `GET /quizzes/search?author=<subject>`, through `QuizSearchRemoteDataSource.quizzesOfAuthor`: no term and no sort, so the server orders by creation date, latest first, and returns every visibility because the author is the caller. Nothing is requested without a subject.
- `MyQuiz` is a model of its own, with the visibility and the edit instant. The domain `Quiz` of Explore has neither, on purpose: its cards and cache tables never show them.
- A filter sends `visibility` (`GLOBAL`, `PRIVATE`, `UNLISTED`). `QuizVisibility.FRIENDS` exists to label a quiz, but has no filter. A visibility that this version does not know is read as private, from the API and from a row kept.
- `updatedAt` has no zone in the contract: `serverDateTime` reads it as UTC, the zone of the deployed server, and keeps an offset when there is one. A date that cannot be read is left out of the row.
- The number of "All" is the `totalElements` of the unfiltered first page. Under a filter the view model asks for it once, apart from the page shown, and again after a creation.
- The screen is network only, in pages of 20. The profile keeps the total and the 10 latest quizzes in `account_profile_section` (see user-profiles).
- One request of the list runs at a time: selecting a filter cancels the request of the former one, so its late answer never writes the state.
- `ExtendedFloatingActionButton` clears the semantics of its text. Give its icon the label as content description, otherwise the button has no name for a screen reader.

## app-settings

- `features/settings` holds two screens, Settings and Account, each with its view model. The Account screen is in this slice and not in `features/profile`, which becomes the public profile in batch 3.
- Both screens are built from the session of the device (`ProfileSource.profile`). The Settings screen sends no request. The Account screen adds one thing that the session does not hold, the "Member since" entry: its view model observes the row kept by `AccountProfileRepository` and asks for a refresh once when it is created. The entry is absent while no date is known, and a failed refresh shows nothing.
- The entry shows `LocaleFormatter.monthYear`, the month and the year in the language and the zone of the device. `AccountScreen` takes the formatter, so that a test fixes both.
- `SettingsEntry` (`features/settings/presentation/components`) is the entry of every group. Without `onClick` it is information ("About", the username). With `enabled = false` it keeps its click semantics and is announced as unavailable: this is how "Credits", "Privacy" and "Support the project" are drawn until their screens exist. Enable an entry by giving it a real `onClick` and removing `enabled = false`.
- The "Preferences" group of the mockup is not drawn, because a group without entry must not be shown. Add the group with its first entry.
- The version shown comes from `AppVersion` (`core/domain`), bound in each `platformModule`: the package info on Android, `CFBundleShortVersionString` on iOS. It is not a Gradle constant, because the iOS version lives in `Config.xcconfig`.
- The sign-out confirmation is `SignOutDialog` (`core/ui/components`) and `SignOutConfirmation` (`core/auth/service`), one instance per view model, as `AuthenticationAttempt`. `confirm()` does not suspend on purpose: it must answer before the next tap is handled, so that a double tap runs one sign-out.
- Both view models keep the account on screen once the session is closed, until `App.kt` leaves the main area: the Settings one through `leaving`, the Account one because it ignores a null profile. Otherwise the content of a guest would show for an instant.
- The Account view model runs one account action at a time and only translates the outcome of `SessionRepository.accountAction`: it never ends the session or erases anything itself (see user-session).

## quiz-play

- The rules live in `features/quiz-play/domain` as pure functions (generator, reducer, clock); the view model only connects them. Add a rule there with a seeded test, not in the view model.
- Photo sharing: a plant with one photo gives one question; otherwise two questions take `min(k, ceil(p / 2))` then `min(k, floor(p / 2))` photos after a shuffle, and no photo is repeated in a game. The generator accepts any number of photos per plant.
- The clock reads a monotonic `TimeSource` on demand; the ticker only refreshes the display and notices the end of the limit. The ticker job is tracked apart from the clock, because the clock is paused before the state changes when an answer is shown.
- The time runs only while a question with a visible photo waits for an answer, no confirmation is open and the screen is resumed. `GameScreenRoot` reports resume and pause; a new game starts paused until the first resume.
- `runTest` runs the pending tasks of the scheduler before it returns, so a view model test that ends with the time running never finishes. `GameViewModelTest.gameTest` puts every game in the background at the end.
- `GameRoute` carries the settings as flat values, because a route holds only simple types. The game and its result are one back stack entry, so leaving is one `popBackStack<GameRoute>(inclusive = true)`.
- `GameRoute.announcedPlants` is the number of plants that the settings sheet said the game would play; 0 means unknown, for a resumed game and for a route saved by an earlier version, and then no plant is reported as removed. The Games screen starts a game after its own checks and only passes the settings on, so `AppShell` keeps the number between the sheet and the navigation. A replay is compared with the plants of the game that just ended, not with the route.
- The quiz detail view model is created in `AppShell` with an explicit key and passed to the screen, so that the settings sheet reads the same state as the detail.
- The last settings are an opaque string for `UserPreferences`; `GameSettingsCodec` owns the format, and an unreadable value gives Intermediate.
- Durations use a non-breaking space before the unit (`20\u00A0s`), otherwise the unit wraps alone on a line.
- The offline snapshot of a favorite has one photo per plant at most: the detail shows a connection message instead of the settings, and the game treats it as a connection error.
- `GamePreparer` is the only way to the questions of a new game, for a first game and for a replay. The photos of the quiz detail are never used for a game, not even when the draw fails: they are the same at each game. A replay reuses the quiz in memory for the names only.
- A new game is written when its first question is shown, not when its preparation starts: the preparation, the message on the plants removed and the error states have no game on the device, so leaving them needs no confirmation and no cleanup. Until then `gameId` and the saved state still point to the game before.
- The view model keeps a status per photo from the question on screen to the last one, and loads them in the order of the game, `PHOTOS_LOADED_AT_ONCE` at a time. A photo that is queued already counts as loading. "Retry" starts its load at once, beyond that limit, because the player is looking at this photo.
- The screen composes the image of a photo only once its status is ready, so that Coil never downloads a photo twice at the same time. A ready photo is not a visible one: the page shown reports `OnPhotoVisible` when its painter succeeds, and only this opens the answers, starts the time and marks the photo as seen. A painter that fails on a ready photo reports `OnPhotoFailed`, which brings "Retry" back; this covers a photo that left the disk cache.
- Whether a photo was visible lives in `GameUiState.Playing` only and is never saved: a resumed question waits for its photo again, with its saved time. "Skip" reads it to choose between `Skip` and `PassWithoutPhoto`.
- A game whose questions were all passed without a photo is still `GameUiState.Finished`, so that "Replay" works as after any game; the screen reads `GameResult.hasQuestionThatCounts` to show the message instead of the result. The repository writes it as abandoned, so the system does not restore it and it is never sent.
- A photo is marked as seen from the question and from the comparison, never from the result, whose thumbnails can be photos that were not visible.
- The view model tests report a visible photo themselves: `perform` and `showPhoto` in `GameFixtures.kt` act as a screen that draws each photo at once, and the tests on the wait call `onAction` directly.
- A game is saved at its start, each time an answer is shown, on each "Continue", on pause and on leave, and it is completed when the result appears. An answer that is only selected is never saved. The id of the game goes to the `SavedStateHandle`, which wins over `resumedGameId` of the route: the system then restores the same game, finished or not.
- The writes of a game run one after the other in the application scope, not in `viewModelScope`, so that closing the screen does not cancel the last one. Leaving and "Replay" wait for the last write before they go on. A write that fails does not stop the game, which goes on in memory.
- Only one game can be resumed, so "Start the game" and "Replay" ask before a new game replaces it, with the same `AbandonGameDialog`. The view model that starts the game asks `QuizGameRepository.hasGameInProgress()`; nothing is abandoned before the new game is ready, in `QuizGameRepository.start`.
- The comparison of a mistake is a field of `GameUiState.Playing` and `Finished`, not a route, so the game stays one back stack entry. `GameScreen` owns the scroll state of the result, because the result leaves the composition while a mistake is compared.
- `comparison(questionIndex, plants)` in the domain chooses the photos from the questions alone, never from the progress of the game: the result must show the same photos as the game did.
- The system back goes through `GameAction.OnBack`, which closes a comparison first. The cross keeps `OnLeaveClick`.
- Existing quiz-play component tests remain in `iosTest`. They read labels with `stringResource` inside composition because device locales vary. Use `commonIntegrationTest` for new cross-layer scenarios, where `label()` does the same.

## quiz-game-history

- The Game history screen and the "Game history" section of the profile read the account from the API, `GET /quiz-games?status=COMPLETED`, through `GameHistoryRepository`. `quiz_game` does not feed them: the device holds only the games played on it and one restored game per quiz, so it is a part of the history of an account. `quiz_game` keeps feeding the Games screen and the figures of a guest.
- The screen (`presentation/history`) is network only: pages of 20, nothing kept. The profile keeps its 3 last games in `account_profile_section` (see user-profiles). `DefaultGameSync.restore` sends `status=COMPLETED` too, so an abandoned game never takes the place of a quiz.
- A null `quizName` in the answer is a quiz that is no longer available: `PastGame.quizName` is null, the row reads "Quiz unavailable", has no click and no photo credit. Never open a detail from such a row.
- `gamePeriod` (`features/quiz-play/domain`) is pure and takes the end instant, the current instant and a `TimeZone`: this week (from Monday), earlier this month, then a month, with its year when it is not the current one. Weeks and months are calendar ones of the device, never spans of days. The view model groups again at each resume, and a next page extends the last group instead of repeating its title.
- Month names come from `LocaleFormatter.monthName`, in the standalone form of the platform, not from string resources. "Earlier in" takes the name as given, and a month title capitalises it.
- `PastGameRow` is the row of the screen and of the profile, which hides the number of plants. Its score "7/8" is replaced for a screen reader by a text in words: a content description there would replace every other text of the row.
- A request that got no answer is `NO_INTERNET` through `answeredCall` (`core/data/HttpClientExt.kt`), so the screen words a missing connection apart from any other failure (`LoadFailure`).
- `ListLoading`, `ListMessage`, `NextPageFooter` and `OnNearEndOfList` (`core/ui/components/ListStates.kt`) are the states of a paged list, shared with My quizzes. A next page that failed is not asked again by the end of the list, only by its "Retry".
- `quiz_game` is a durable table: it stays out of `CacheMaintenanceDao.clearCache()`, so sign-out keeps the games, and it has no foreign key to the cache tables `quiz` and `taxon`. A row carries every plant, photo and question of its game, except a row restored from the account.
- Only `DefaultQuizGameRepository` reads the account for a screen. Every query of `QuizGameDao` takes the subject and keeps the rows of this account and those without an account; add a query the same way, never a filter in a screen. The queries of the sync are apart, in `QuizGameSyncDao`: they take an account that is never null.
- The owner of a game is the account signed in when it starts. A completed game without an owner joins the account that is signed in at the next `GameSync.sync()`, in one update before any request, so a guest game is hidden again after a sign-out. A guest game in progress keeps no owner until it is completed.
- `DefaultGameSync` is a send queue, not a sync engine: a finished game never changes and the server records an id once, so sending twice is safe and there is no conflict. One `sync()` runs at a time. It gives the guest games to the account, sends the completed games that are `PENDING`, the oldest first, then restores the games of the account once per process and account.
- `syncStatus` of a row: `200` and `201` give `SENT`; `400`, `404` and `409` give `REFUSED`, which is never sent again; a network failure, `401`, `403` or `429` stop the queue; any other answer leaves the game `PENDING` and the queue goes on. A row that cannot be read is also set to `REFUSED`. Abandoned games and the game in progress are never selected.
- The sync asks `AccountGate.currentSubject()` before each game and before it writes the restored games, and stops when the account is no longer the one it started for. Never send a game from a screen or with a subject read elsewhere.
- The body of a game is built from the saved outcomes, not from the columns: the `questionCount` column counts the questions passed without a photo, which the server must not receive. `plantCount` is the number of plants with a question, counted or not, because the server refuses fewer than 4. Always set `level` and `names`: the API refuses the default value that the SDK generates for them.
- `GameSync.gamesSent` emits once per `sync()` that recorded at least one game on the server, also when the queue stopped after it, and never for a pass that sent none. It replays nothing: collect it while a screen that shows figures of the account is shown.
- The triggers of the sync are the change of account and the return of the network (`GameSyncTriggers`), the return to the foreground (`AppShell`) and the end of a game (`GameViewModel`). They call `GameSync.requestSync()`, which runs in the application scope and returns at once: no screen waits for the server, and no failure is shown.
- A restored game is the last completed game of a quiz, read from `GET /quiz-games` in pages of 100 until 10 readable quizzes are found. Its row is `SENT`, has the photo of the quiz and an empty `contentJson`: it can be listed and replayed, but `toSavedGameOrNull()` gives null for it. Never load a completed game from a list. An id already on the device is ignored, and a failed read restores nothing and is tried again at the next trigger.
- The content of a game is JSON written by the classes of `features/quiz-play/data/local/SavedGameJson.kt`, not by the domain models. Never rename one of their properties, and give a default value to a new one, otherwise the games already saved become unreadable. A row that cannot be read is logged and treated as absent.
- `QuizGameDao.updateProgress` only touches a game in progress, so a late save cannot bring back a game that was abandoned or completed.
- The repository of the games is tested in `iosTest` on a real Room database, for the same reason as the migrations. `RoomMigration6To7Test` opens a v6 file with Room itself, which compares the migrated schema with the entities.
- The Games screen is `features/quiz-play/presentation/games`. Its three sections come from independent flows of the device (games, favorites through `FavoriteRepository`, profile), so no section waits for another, and nothing is requested when the tab opens.
- The network is used at a tap only. The resume card waits `ACCESS_CHECK_TIMEOUT` (3 s) for `QuizDetailRepository.load`: only `NotFound` abandons the game, every other outcome resumes it from the device, and the loaded quiz is never used, so the questions cannot change.
- The API answers the same 404 for a private quiz when the request has no token. `GamesViewModel.isGone` therefore asks `AccessTokenSource` first: a signed-in user without a valid token learns nothing from a 404, and the game resumes.
- The line of a recent quiz opens the detail of the quiz, and only navigates. Its replay button loads the quiz, because the settings need the photos of each plant. `GameSettingsSheet` takes `proposed`, the settings of the last finished game, instead of the last settings of the device. One `GameSettingsViewModel` serves every quiz of the Games entry, so `OnOpen` resets it.
- The day of a recent game comes from `LocaleFormatter.relativeDay`, which counts calendar days in the time zone of the device with `calendarDaysAgo` (kotlinx-datetime); the platforms only format the names. The screen reads the time again at each resume, so that "Today" does not outlive midnight.
- The resume card shows a photo of the question reached: nothing on it may name the plant, on screen or in the semantics. Its credit is over the photo; the smaller photos are credited in "Photo credits".
- Build a screen from Material 3 components (`Card`, `ListItem`, `IconButton`) and from `core/ui` (`SectionTitle`) before drawing anything by hand, so that the app looks the same everywhere.
