# Shared mobile integration tests

A scenario drives a production screen root through the real ViewModel, repositories, generated
SDK and Room database. Only the edges are replaced: the HTTP engine, the device network, the image loader, the
session, the place of the preferences file, the clock and the analytics service. The same source runs on an Android emulator and on an
iOS simulator.

## Run

Run from the mobile repository with the Android SDK, a running emulator visible to
`adb devices`, and an Apple Silicon Mac with Xcode and an iOS simulator runtime. The first iOS
build fetches the AppAuth Swift package from GitHub. The tests need the same GitHub Packages access
as the app build (see `AGENTS.md`). An API checkout next to this repository is optional: with it,
the tests use the sources of its SDK. No backend or Keycloak process is needed.

| Target | Command | XML under `shared/build/` |
| --- | --- | --- |
| Android host, no device | `./gradlew :shared:testAndroidHostTest` | `test-results/testAndroidHostTest/` |
| Android emulator | `./gradlew :shared:connectedAndroidTest` | `outputs/androidTest-results/connected/androidMain/` |
| iOS simulator | `./gradlew :shared:iosSimulatorArm64Test` | `test-results/iosSimulatorArm64Test/` |

One class on both devices:

```sh
./gradlew :shared:connectedAndroidTest '-Pandroid.testInstrumentationRunnerArguments.class=org.plantaludum.mobileapp.integration.features.quiz-detail.QuizDetailRetryTest'
./gradlew :shared:iosSimulatorArm64Test --tests 'org.plantaludum.mobileapp.integration.features.quiz-detail.QuizDetailRetryTest'
```

A successful build does not prove that a test ran. Check the test case by name in the XML of
both devices. Integration tests never appear in the host report: the host has no Android UI
and cannot load the bundled SQLite driver.

## Layout

Under `shared/src/commonIntegrationTest/kotlin/org/plantaludum/mobileapp/integration`:

| Path | Content |
| --- | --- |
| `features/<feature>/` | Scenarios, one class per behavior, with their JSON fixtures. Same directory names as `commonMain/.../features`. |
| `harness/IntegrationTest.kt` | `integrationTest { }` and its scope: `setScreen`, `label`, `awaitText`, `awaitNoText`, `awaitCalls`, `waitUntil`. |
| `harness/TestApp.kt` | The isolated application: Koin modules and the replaced edges. |
| `harness/ScriptedApi.kt` | `Reply` and the scripted HTTP engine. |
| `harness/TestImages.kt` | The fake image loader, which records every image request. |
| `harness/AccountProfileReplies.kt` | The replies of the two endpoints that the app asks for when a session starts and that a screen of a signed-in user asks for, and the avatar addresses. |
| `harness/ProfileSectionReplies.kt` | The replies of the two sections of the profile of a signed-in user, and the JSON of a quiz, a game and a page. |
| `harness/ShellReplies.kt` | The first page of Explore and the answers to what the app shell of a signed-in user sends by itself: the syncs and the profile of the account. |
| `harness/SpeciesDetailReplies.kt` | The replies of the four reads of a species detail (taxon, vernacular names, description, photos), the JSON of a taxon and of a photo, and the 404 of an unknown taxon. |
| `harness/ShellNavigation.kt` | `tapTab`, `awaitSelectedTab` and `awaitNoNavigationBar`, for the bottom bar of the app shell, and `openSettings`, through the profile. |
| `harness/*Test.kt` | Tests of the harness itself. |

`androidDeviceTest` and `iosTest` hold the `actual` Room builders, under the same
`integration/harness` package, and the tests of a platform `actual` that needs a device, such as
`DeviceInfoAndroidTest`. Never copy a scenario there. A scenario that needs the Android system back is
written in `androidDeviceTest` only, as `TabBackTest`: iOS has no back on the first screen of a tab.

## Add a scenario

Keep isolated logic (one ViewModel, one mapper, one repository with fakes) in `commonTest`.
Write an integration scenario for a user action that crosses layers.

1. Pick an observable scenario in the spec of the feature.
2. Create `features/<feature>/<Behavior>Test.kt`. Copy the shape of
   [QuizDetailRetryTest](../shared/src/commonIntegrationTest/kotlin/org/plantaludum/mobileapp/integration/features/quiz-detail/QuizDetailRetryTest.kt):

   ```kotlin
   @Test
   fun retryLoadsQuizAfterServerError() {
       val release = CompletableDeferred<Unit>()
       integrationTest(
           Reply(DETAIL_PATH, status = HttpStatusCode.InternalServerError),
           Reply(DETAIL_PATH, DETAIL_JSON, gate = release),
       ) {
           setScreen { QuizDetailScreenRoot(quizId = "q1") }
           awaitText(Res.string.feed_error)
           onNodeWithText(label(Res.string.feed_retry)).performClick()
           awaitText(Res.string.feed_loading)
           release.complete(Unit)
           awaitText("Flore")
           awaitCalls(2)
       }
   }
   ```

3. Run it on both devices and read both reports.

## Rules

- **Screen**: pass the production `<Screen>ScreenRoot` to `setScreen`, once per scenario, and
  let Koin resolve the ViewModel. A hand-built state or a fake repository bypasses the wiring
  under test.
- **HTTP**: list every expected answer as a `Reply`. The path is the encoded path and query
  that the SDK sends; the origin comes from BuildKonfig; the method defaults to GET and the
  status to 200. `offline = true` gives no answer at all, as without network. Answers of one route are served in the order given. Different routes are
  independent, so a screen may send them in any order. A request without a reply and a reply
  without a request both fail the scenario at the end, even when the data layer maps the
  exception to a domain error. `api.bodies` gives the body of each request of `api.calls`, in
  the same order. A request that the app sends by itself a number of times that depends on the
  device goes in `integrationTest(ambient = ...)`: an ambient reply answers its route as often
  as it is asked and is left out of `api.calls`.
- **App shell**: a scenario that crosses the navigation passes `AppShell()` to `setScreen`, as
  `ProfileTabTest` does. The shell opens on Explore, so give it `Reply(FEED_PATH, ...)`,
  and for a signed-in user `ambient = shellSyncReplies(subject)` (`harness/ShellReplies.kt`): the
  favorites and the games of the account are asked at the sign-in and at each resume, and the
  profile of the account once when the session starts. A scenario about that profile request
  scripts it with `accountProfileReplies(subject, ...)`: a scripted reply is served before an
  ambient one. The profile screen asks for its sections too, a number of times that depends on
  the device: a scenario that opens it uses `ambient = signedInReplies(subject)`
  (`features/shell/ShellFixtures.kt`). The network never changes (`FakeConnectivityObserver`).
- **Sign-in inside the main area**: it builds the shell again, which `App.kt` does and not the
  shell. Pass `AppNavHost(startDestination = Route.Main())` to `setScreen`, as `GuestSignInTest`
  does, after `app.storeConsent(true)`.
- **Consent**: the production consent to usage statistics runs in every scenario, over the
  preferences file and the scripted API. A scenario starts on a device that was never asked.
  The app reads the consent of the account at every sign-in: that read
  (`GET TestApp.CONSENT_PATH`) is answered "not answered" by the harness and left out of
  `api.calls`, so that a scenario about another screen does not script it. Give it a `Reply` to
  choose the answer of the account; it is then counted like any request. A `PUT` is never
  answered by the harness. Call `app.storeConsent(accepted)` for an answer given at an earlier
  launch, and `app.awaitConsentDecided()` before acting on a screen that changes the consent
  without going through the gate. To test the gate itself, pass `ConsentGate { ... }` to
  `setScreen`, as `ConsentTest` does.
- **Connection**: the production `ConnectionMonitor` runs in every scenario, visible, over
  `app.network`, a fake device network that starts connected. Call `app.network.setOnline(false)`
  before `setScreen` for an app opened without network, and `setOnline(true)` for its return.
  `setScreen` provides the state to the connection icon, as `App.kt` does. It provides the choice
  of the species names the same way, through the `ProvidePlantNameDisplay` of `App.kt`, so a
  scenario that changes the choice in the settings sees every screen follow it. The monitor checks the
  connection after any request that fails: that check (`GET TestApp.STATUS_PATH`) is answered
  `204` by the harness and left out of `api.calls`. Give it a `Reply` (`offline = true` or a
  `5xx`) for a service that is unreachable; it is then counted like any request. The next check
  would come 5 seconds later, which is the timeout of a wait: call `app.returnToForeground()` to
  start it at once. Find the icon and its dialog by their test tags
  (`core/ui/components/ConnectionStatusIcon.kt`), as `FeedConnectionTest` does. In a test
  without UI, use `runBlocking` and not `runTest` around a connection check: the virtual time
  would end the timeout of the status request before the scripted API answers.
- **Fixtures**: keep synthetic JSON as `private const` next to the scenario, and move it to a
  `<Feature>Fixtures.kt` of the same directory once a second class needs it. Check it against
  the DTO of the current SDK. Never paste a real token or account.
- **Timing**: wait on what the user sees, with `awaitText`, `awaitNoText`, `awaitCalls` or
  `waitUntil { }`. They share one timeout, `WAIT_TIMEOUT_MILLIS`. To observe a loading state,
  give the reply a `CompletableDeferred<Unit>` gate and complete it afterwards. No sleep, no
  `runTest` around `integrationTest`, no replaced `Dispatchers.Main`.
- **Texts**: read a translated label with `label(Res.string.x)` or `awaitText(Res.string.x)`,
  and a plural with `label(Res.plurals.x, quantity)`, after `setScreen`. Labels follow the locale of the device. Data from a fixture is matched
  literally. The API language is fixed to `TestApp.API_LANGUAGE`, a single preferred language.
- **State**: every scenario starts anonymous, without token, with a network, at time 0, with an empty
  preferences file (`DataStore<Preferences>`, deleted on close) and an empty database. The production
  `UserPreferences` and `AppAppearance` run over that file: read `app.get<DataStore<Preferences>>()` to
  check what a choice stored.
  Seed through the real DAO (`app.get<FavoriteDao>()`) before `setScreen`.
- **Session**: the production `SessionRepository` runs over `TestSession` (`app.session`), which
  stands for the authentication server and the browser and starts signed out. Sign in with
  `app.signIn("subject", username = ...)`, before or after `setScreen`. The profile screen and the
  Account screen of a signed-in user ask for the profile of the account when they open: give them
  `accountProfileReplies(subject, ...)` or `accountProfileOffline()` (`harness/AccountProfileReplies.kt`),
  whose week is the one of time 0 in UTC. The profile screen also asks for its two sections: add
  `profileSectionReplies(subject, ...)` or `profileSectionsOffline(subject)`
  (`harness/ProfileSectionReplies.kt`), once per opening and per return to the screen. The browser is out of
  reach, so say what it brings back: `app.session.signsInAs` for the login page (null closes it
  without signing in), `app.session.accountAction` for an account page (by default the browser is
  closed without an answer), `app.session.refusesRenewal` for a session that the server refuses,
  as after an account deletion. A sign-out and a device wipe are the production ones, over the
  database and the preferences file of the scenario: check their effect with `tablesWithRows()`
  after `fillEveryTable()` (`core/database/DatabaseTables.kt` of `commonTest`).
- **Navigation**: a scenario about what links screens passes the production `AppShell()` to
  `setScreen`. It opens on Explore, which asks for the first page of the feed: script
  `GET /api/v1/feed?page=0&size=20&includeTaxon=true&includeTaxonPreview=true&includeAuthor=true`.
  A quiz of that feed needs the taxon of each of its species, or no species at all. Move between tabs
  with `tapTab(TopLevelDestination.Games)`: the title of a screen has the same text as its tab. Call
  `app.storeConsent(true)` before `setScreen` to read the screen views in `app.analytics.screens`.
  The profile of another account asks for three answers when it opens: give it
  `userProfileReplies(userId, username, ...)` or `userProfileGoneReplies(userId)`
  (`harness/UserProfileReplies.kt`), once per opening.
- **Species detail**: a species detail asks for four answers when it opens: give it
  `speciesDetailReplies(taxonId, taxon = taxonJson(...))` (`harness/SpeciesDetailReplies.kt`),
  once per opening. Its defaults are a species without vernacular name, without description (the
  200 without sections that the API answers) and without photo; pass `names`, `description` and
  `photos` for more. The gallery is a new screen that asks again for the taxon and for the first
  page of the photos: add `Reply(taxonPath(id), ...)` and `Reply(taxonPhotosPath(id), ...)` for a
  scenario that opens it. `taxonNotFoundReply(id)` is the taxon read of an unknown species, after
  which the screen asks for nothing else. The description tree of a full sheet is a fixture of
  `features/species-detail/SpeciesDetailFixtures.kt`. The photo count of the header is inside the
  header button: find it with `useUnmergedTree = true`.
- **Analytics**: `app.analytics` is a `RecordingAnalytics` (`core/analytics` of `commonTest`)
  bound in place of the PostHog SDK. `calls` lists everything the app asked, in order.
  `events` and `screens` list what would have left the device: like the SDK, it starts
  disabled, and only what is asked while it is enabled counts as sent. Check a consent rule on
  `app.analytics.enabled` and on these lists, never on a request.
- **Images**: every URL loads a blank image without network. Pass
  `integrationTest(failingImages = setOf(url))` for a download failure. `app.imageRequests`
  lists every image the app asked for, with its address and the names of its HTTP headers.
  An avatar is hidden from the semantics tree, so check it there: give the profile reply an
  `avatarPath = avatarPath(userId)` and look for `avatarUrl(avatarPath(userId))`, as `AvatarTest`
  does. A reply without `avatarPath` is an account without avatar.
- **Koin**: never call `startKoin`. `TestApp` already loads the onboarding, explore, search,
  favorites, quiz-detail, quiz-play, quiz-create, species-select, species-detail, profile, my-quizzes, settings, feedback and credits modules. To show a screen
  again with a new ViewModel, as after a relaunch, pass `koinViewModel(key = ...)` with a new
  key, as `WelcomePhotosTest` does. Scenarios run one after the
  other; do not run two `TestApp` at once.

## Extend the harness

Change `harness/` rather than working around it in a scenario, and cover the change in
`harness/*Test.kt`.

- A new feature module: add it to the list in `TestApp`.
- A missing platform binding (`PlatformContext`, saved state): add a fake to
  `boundaries` in `TestApp`, the first time a scenario resolves it. GBIF is deliberately
  unbound, so a scenario cannot reach it by accident. The network observer is a
  `FakeConnectivityObserver` that never reports a network coming back.
- A new wait or finder used by two scenarios: add it to `IntegrationTestScope`.

Out of reach of this harness: native HTTP engines, real image downloads, the OAuth browser,
app startup and Room migrations (file-backed tests in `iosTest`).

## Troubleshooting

- **No device or no test found**: check `adb devices` and
  `xcrun simctl list devices available`, then the class filter. The Android filter takes the
  class name, the iOS filter a pattern.
- **iOS `actual` declarations missing**: `applyDefaultHierarchyTemplate()` must stay in
  `shared/build.gradle.kts`; a custom source set turns the default hierarchy off.
- **`NoDefinitionFoundException`**: see "Extend the harness". Add the production module before
  a fake.
- **`KoinApplication has not been started`**: a composable ran outside `setScreen`.
- **`Unexpected requests` / `Unused replies`**: the message lists the routes. Compare the path
  and query with `api.calls`.
- **Timeout**: check `api.calls`, an uncompleted gate, then the semantics tree
  (`onRoot().printToLog("TAG")`) before raising the timeout.

## Review checklist

- The scenario names a behavior of a spec and uses a production screen root.
- Replies, waits and fixtures follow the rules above; nothing sleeps.
- The test case is in both device reports. Report the result of each target; mark a target
  that could not run as unverified.
- This guide is updated with any change to the harness or the commands.
