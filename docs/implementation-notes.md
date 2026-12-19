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
- All tabs share one flat nested NavHost, so a pushed screen belongs to no tab: add a new route to EXPLORE_PUSHED_ROUTES, or give it an origin as QuizDetailRoute does, otherwise no tab is selected.
- A full-screen flow without the bottom bar must be added to HIDDEN_NAV_ROUTES in AppShell; contentPadding then carries only the system bottom inset, and the screen handles the top inset and the keyboard itself.
- A pushed screen returns its result through the savedStateHandle of the previous back stack entry, and AppShell maps the types between the two features so that neither depends on the other.
