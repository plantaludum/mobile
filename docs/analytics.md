# Usage statistics

The app sends usage statistics to PostHog (EU cloud, `https://eu.i.posthog.com`), only for a
person who agreed to it. This page lists what is sent, how to read it in PostHog, and how to add
an event. The reasons behind the code are in the `usage-analytics` section of
[the implementation notes](implementation-notes.md).

## Rules

- Nothing is sent, not even a request, before the person taps "Accept" on the consent page or
  turns the "Usage statistics" switch on. A build without a key sends nothing either.
- No event carries a name, an email, a text typed by the user, the title of a quiz or the name of
  a species. The only identifiers are the technical identifier of the account and quiz
  identifiers.
- A failure of the statistics never shows a message and never changes the result of an action.
- The names of events, properties and screens are fixed English identifiers. The figures already
  collected are read by these names: renaming one splits its history in two.

## What is sent

### Screen views

One event `$screen` each time a screen is shown, with the name of the screen in `$screen_name`.
The names are in `app/ScreenViews.kt`.

| `$screen_name` | Screen |
| --- | --- |
| `welcome` | Welcome |
| `explore`, `games`, `profile` | The three tabs. The profile is the one of a guest or of an account |
| `search` | Search, opened from Explore |
| `settings` | Settings |
| `account` | Account |
| `feedback` | Feedback form. Its thank-you state sends no view of its own |
| `credits` | Credits |
| `photo_credits` | "Photo credits and licences" page |
| `libraries` | Libraries page |
| `library` | Detail of a library. The view does not carry the identifier of the library |
| `acknowledgements` | Acknowledgements page |
| `my_quizzes` | Quizzes of the signed-in user |
| `game_history` | Game history of the signed-in user |
| `user_profile` | Public profile of another account. The view carries neither the id nor the username of the account |
| `public_quizzes` | Public quizzes of another account, without its id or its username either |
| `favorites` | Favorites |
| `quiz_detail` | Detail of a quiz |
| `quiz_create` | Creation form of a quiz |
| `quiz_edit` | Edit form of a quiz |
| `species_select` | Choice of the species of a quiz |
| `game` | A game: the question, the comparison and the result are one screen |
| `species_detail` | Detail of a species. The view carries neither the id nor a name of the species, and the sources sheet sends no view of its own |
| `species_gallery` | Photo gallery of a species, without its id or a name either. The grid, the list and the full-screen photo are one screen |

The consent page is not a screen and sends no view.

### Events of the app

Declared in `core/analytics/AnalyticsEvent.kt`, named in `core/analytics/AnalyticsNames.kt`.

| Event | Sent when | Properties |
| --- | --- | --- |
| `guest_entered` | The user continues without an account | none |
| `signed_up` | A sign-up succeeds | `origin` |
| `logged_in` | A sign-in succeeds, not when a session is restored at launch | `origin` |
| `logged_out` | The user signs out. A session refused by the server and an account deletion send nothing | none |
| `game_started` | A new game is saved, not when a game is resumed | `quiz_id`, `question_count` |
| `game_finished` | The result of a game is shown | `quiz_id`, `question_count`, `correct_count` |
| `quiz_created` | The API accepted a new quiz | `species_count` |
| `favorite_added` | The user adds a quiz to the favorites | `quiz_id` |
| `favorite_removed` | The user removes a quiz from the favorites | `quiz_id` |
| `search_performed` | The results of a search for a new term are shown, once per term | none, the term is never sent |

`origin` is the place where the authentication started: `welcome`, `guest_profile` or `settings`.

The entry that leads to the consent page (`guest_entered`, `signed_up` or `logged_in`) waits in
memory and is sent once the person accepts on that page. A refusal drops it, and so does the end
of the process.

### Events of the SDK

The SDK sends `Application Installed`, `Application Updated`, `Application Opened` and
`Application Backgrounded` by itself. Everything else that it could collect is turned off in
`RealPostHogSdk` (`core/analytics/PostHogAnalytics.kt`): its own screen views, deep links,
autocapture, surveys, feature flags and push notification events. Session replay is not
configured, so the SDK records none.

### Properties on every event

| Property | Value |
| --- | --- |
| `environment` | `dev` or `prod`, from the flavor of the build (see below) |
| `$os`, `$os_version`, `$app_version`, `$app_build`, `$device_type`, `$locale`, `$lib` and the like | Device and app information added by the SDK |
| `$geoip_*` | Approximate location of the IP address, added by PostHog when it receives the event. It is a setting of the PostHog project, not of the app |

## Who an event belongs to

- **Guest**: an identifier created on the device, with no person profile in PostHog.
- **Signed-in user**: the technical identifier of the account (the subject of the token), from
  the sign-in and at every launch with a session. The events sent before as a guest on the device
  are attached to the account.
- **End of a session or withdrawal**: the identifier is forgotten. What follows gets a new one,
  unrelated to the account and to the previous one.

## Consent

- The consent page is shown before the first entry into the main area, while no answer applies.
  The answer can be changed with the "Usage statistics" switch of the settings.
- The answer of a guest stays on the device. The answer of an account is also kept by the API
  (`GET` and `PUT /api/v1/usage-statistics-consent`): it is read when a session opens and wins
  over the one of the device, so a refusal given on one device applies on the others.
- When a session ends, the answer of the device is forgotten, so that it does not apply to the
  next person who uses the device.
- A withdrawal stops the recording at once. Events already queued by the SDK may still leave.

`ConsentController` is the only class that writes an answer, enables or disables `Analytics`,
and calls `identify` and `reset`.

## Builds

| Gradle property | Effect | Default |
| --- | --- | --- |
| `plantaludum.analytics.key` | PostHog project key. Without it the app binds `NoOpAnalytics` and the SDK is never set up | empty, in every flavor |
| `plantaludum.analytics.debug` | `true` makes the SDK log what it queues and sends | `false` |
| `buildkonfig.flavor` | `prod` sends `environment` `prod`; anything else sends `dev` | `dev` |

The key is a public project key, but it is never committed: a build made from the source alone
sends nothing. To send from your own builds, put it in `~/.gradle/gradle.properties`:

```properties
plantaludum.analytics.key=phc_...
```

or pass it to one build:

```sh
./gradlew :androidApp:installDebug -Pplantaludum.analytics.key=phc_... -Pplantaludum.analytics.debug=true
```

Xcode runs Gradle itself, so it reads `~/.gradle/gradle.properties` too. For one build from the
command line, add
`GRADLE_OPTS="-Dorg.gradle.project.plantaludum.analytics.key=phc_..."` to `xcodebuild`.

The flavor decides the environment, not the place where the build runs: a `prod` build run by a
developer counts as `prod`.

## Reading the figures in PostHog

The PostHog plan has one project, so development and production builds send to the same one.
The project sets them apart with its filter of internal and test users
(Settings > Product analytics > Internal and test users), which holds two rules:

- the person is not in the cohort "Internal / Test users";
- the event property `environment` is not `dev`.

New insights apply this filter by default. An insight with "Filter out internal and test users"
turned off, and a raw SQL query, count the development builds too: add
`properties.environment = 'prod'` to a SQL query.

## Checking on a device

1. Build with the key and `-Pplantaludum.analytics.debug=true`.
2. Read the log of the SDK: `adb logcat | grep PostHog` on Android, the Xcode console on iOS.
   Before an agreement there is no line at all. After it, each event is logged when it is
   queued, and a line `Flushed N events successfully` tells that PostHog accepted them.
3. The SDK sends a batch about every 30 seconds, and PostHog shows an event one to five minutes
   after it accepted it. In PostHog, open Activity and filter on `environment` = `dev`.

## Adding an event

1. Add a type to `AnalyticsEvent`, with typed properties. A `String` property is allowed only for
   a technical identifier: `AnalyticsEventTest` fails for another text, and for a type without a
   sample.
2. Add its name to `EventName`, its property names to `PropertyName`, and its cases to
   `eventName` and `properties` (`AnalyticsNames.kt`).
3. Call `analytics.capture(...)` where the action is known to have succeeded, without checking
   the consent: `Analytics` ignores the call when the person did not agree. Never call the
   PostHog SDK directly.
4. In the integration test of the feature, check what `RecordingAnalytics` received
   (see [the integration test guide](integration-tests.md)).
5. Add the event to this page and to the `usage-analytics` spec.

A new screen needs a name: every route of the shell implements `ShellRoute`, and the `when` of
`screenName` does not compile without it. Add the same name to `SCREEN_NAMES` and to the table
above.

## Known limits

- `posthog-kmp` 1.4.0 has no call to empty the queue of the SDK, so a withdrawal cannot cancel
  the events recorded just before it.
- On iOS, `posthog-kmp` 1.4.0 does not pass the push notification options to the native SDK,
  which asks iOS for a push token after an agreement. The app has no push entitlement, so the
  request fails and nothing is sent. Check this before adding push notifications.
- `reset()` makes the SDK send one `/flags` request for the new identifier, although feature
  flags are off.
