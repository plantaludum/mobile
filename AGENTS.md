# Project Guidelines

Plantaludum mobile is a Kotlin Multiplatform app (Android, iOS) with a shared Compose
Multiplatform UI.

## Specs and changes

Specs and changes live in the `plantaludum` OpenSpec store, the `specs` repository cloned next
to this one. `openspec/config.yaml` points to it, so `openspec` commands run from here use it.

- Start a feature from its Linear issue with the `openspec-propose` skill. It creates the
  feature branch in the store and in each affected repository.
- Specs describe the current behavior. When the code and a spec disagree, reconcile them
  explicitly.
- Read the section of `docs/implementation-notes.md` for each capability you change. Keep it up to date.
- Load the `writing-code-comments` skill before you add or edit a code comment.

## Modules

- `:shared`: all shared code and the Compose UI. Targets: Android, `iosArm64`,
  `iosSimulatorArm64`. The Xcode project builds the static iOS framework `Shared` through a
  Gradle build phase (`embedAndSignAppleFrameworkForXcode`). AppAuth for iOS is a Swift package
  declared in `swiftPMDependencies {}` of `shared/build.gradle.kts`, and its APIs are imported
  from `swiftPMImport.Plantaludum.shared`.
- `:androidApp`: Android entry point.
- `iosApp/`: Xcode project, not a Gradle module. Open `iosApp.xcodeproj`. It links the Swift
  packages of `:shared` through the generated package `iosApp/KotlinMultiplatformLinkedPackage`.
- API SDK: the build uses the sources of `../api/sdk` when that checkout exists, and the version of
  `gradle/libs.versions.toml` published on GitHub Packages otherwise. It prints which one. Next to
  `../api`, `-Pplantaludum.api.sdk=published` forces the published one: use it for a final
  validation, because the GitHub checks only have that one. For a change that touches both
  repositories, the API lands and its SDK is published first, then the version is raised here
  ([the API SDK of a build](docs/delivery/continuous-integration.md#the-api-sdk-of-a-build)).

Shared code lives in `commonMain`. `androidMain` and `iosMain` only hold platform adaptations
(`actual`). Never duplicate business logic between platforms.

## Source map

Under `shared/src/commonMain/kotlin/org/plantaludum/mobileapp`:

- `app/`: root composable, type-safe routes, app shell.
- `core/<concern>/`: reusable infrastructure (auth, data, database, domain, i18n, preferences,
  security, ui). Features only hold thin wrappers around it.
- `features/<feature>/`: vertical slices. Directory names are kebab-case, escaped with
  backticks in Kotlin packages.

## Feature slice

- `data/`: DTOs, mappers, remote data source, `Default<X>Repository`.
- `domain/`: models and repository interface.
- `presentation/<screen>/`: the MVI screen. Reusable parts go in `components/`.
- `di/<Feature>Module.kt`: Koin module.

Each screen has:

- `<Screen>State`: immutable data class.
- `<Screen>Action`: sealed interface of user intents.
- `<Screen>ViewModel`: exposes a `StateFlow` and a single `onAction(action)`.
- `<Screen>ScreenRoot`, which collects the state, and a stateless `<Screen>Screen(state, onAction)`
  with a `@Preview`.

Repositories return `core/domain/Result`, not exceptions. Errors implement `core/domain/Error`.

## Rules

- **Koin**: declare ViewModels and bindings in the module of their feature, and register each
  feature module in `core/di/initKoin.kt`. A missing binding fails at runtime, not at compile time.
- **Dependencies**: declare every version in `gradle/libs.versions.toml`, never in a module build.
- **API calls**: use the generated SDK through the existing data layer. No ad hoc HTTP route or
  duplicated DTO in a feature.
- **Swift packages**: when a package of `swiftPMDependencies {}` is added, removed or changes
  version, build once and commit the regenerated `iosApp/KotlinMultiplatformLinkedPackage/`,
  `.swiftpm-locks/` and the `Package.resolved` of `iosApp.xcodeproj` with the build script. The
  first Xcode build after such a change fails once with "Synthetic project regenerated": build
  again.
- **Configuration**: `BuildKonfig` supplies Keycloak and API URLs. Never hardcode one. The flavor
  is `dev` by default; use `-Pbuildkonfig.flavor=prod` for production.
- **Version**: no file holds the version of the Android app. `versionName` is the Gradle property
  `plantaludum.version.name` and `versionCode` is `plantaludum.version.code`. Without them, a
  build is `0.0.0-dev` with the code `1`. The release workflow computes both and passes them
  ([Releases](docs/delivery/releases.md)). Never write a version in a build file.
- **Release build**: `:androidApp:assembleRelease` shrinks the code with R8, with the rules of
  `androidApp/proguard-rules.pro`. It signs with the release key when the four variables
  `PLANTALUDUM_RELEASE_KEYSTORE_FILE`, `PLANTALUDUM_RELEASE_KEYSTORE_PASSWORD`,
  `PLANTALUDUM_RELEASE_KEY_ALIAS` and `PLANTALUDUM_RELEASE_KEY_PASSWORD` are set, with the debug
  key when none is, and fails when only some are. Never write a keystore or a password in the
  repository. After adding or raising a library that relies on reflection, redo
  [the walk-through of the shrunk build](docs/delivery/releases.md#walk-through-of-the-shrunk-build).
- **Usage statistics**: `BuildKonfig.ANALYTICS_KEY` is empty unless the build passes
  `-Pplantaludum.analytics.key=<PostHog project key>`, in every flavor. Without a key, nothing
  is sent: the app binds an `Analytics` that does nothing. Never commit a key. Add
  `-Pplantaludum.analytics.debug=true` to make the SDK log what it queues and sends. Every event
  carries `environment`: `dev`, or `prod` with `-Pbuildkonfig.flavor=prod`. Send events only
  through `core/analytics/Analytics`, never through the PostHog SDK directly. Read
  [the usage statistics guide](docs/analytics.md) before adding or renaming an event or a
  screen, and keep its tables up to date.
- **Persistence**: one Room database. Network first, then cache as a best-effort fallback. Do not
  turn it into an offline sync engine without a dedicated spec. Any entity change needs a
  migration, its test, and the exported schema in `shared/schemas`. Never edit a migration that a
  published version holds: add a new one ([Database migrations](docs/delivery/releases.md#database-migrations)).
- **Strings**: edit `shared/src/commonMain/composeResources`, and keep `values`, `values-en` and
  `values-fr` in sync. Do not run `scripts/copy-values.sh`: it replaces these files with the much
  smaller Android ones. Never hardcode scientific or vernacular names.
- **Screens**: handle loading, empty, error, retry, partial or cached data, back navigation and
  basic accessibility.
- **Images**: always show the attribution of a remote photo.
- **Design**: the Figma page `0:1` (Maquette) is the visual reference. The spec wins over the
  mockup on behavior.

## Commands

Run Gradle from the repository root.

- Android build: `./gradlew :androidApp:assembleDebug`
- Shared tests on the host: `./gradlew :shared:testAndroidHostTest`
- Shared integration tests on an Android emulator: `./gradlew :shared:connectedAndroidTest`
- Shared tests on iOS: `./gradlew :shared:iosSimulatorArm64Test`
- Commit messages of the branch: `scripts/check-commits.sh`
- Shrunk Android build, signed with the debug key: `./gradlew :androidApp:assembleRelease`
- Next version, version code and release notes: `scripts/release-plan.sh`

GitHub runs these commands on each push, except the tests on an Android emulator and the release
plan, of which it runs the tests. Read
[the continuous integration page](docs/delivery/continuous-integration.md) for the commit rule and
to reproduce a failed check, and [the releases page](docs/delivery/releases.md) before changing
the release workflow, `cliff.toml` or the release scripts.

The GBIF SDK and the published API SDK come from GitHub Packages. They need `gpr.user` and `gpr.key` in `~/.gradle/gradle.properties`,
or `GITHUB_ACTOR` and `GITHUB_TOKEN`.

The `dev` flavor expects the API on port 8081, at `10.0.2.2` from the Android emulator. Start it from
`../api` with `SERVER_PORT=8081 mvn -pl server spring-boot:run`. Keycloak stays on `localhost:8095`
through `adb reverse`.

The app caches taxa for 30 days. After an enrichment of the API data, clear the app data to see the
new names and photos.

To scaffold code, run `npm install && npm link` once in `dev/generator`. Then, from the root, use
`yo plantaludum:feature <name>` or `yo plantaludum:screen <feature> <screen>`, and register the
Koin module by hand.

## Before a task is done

Read [the integration test guide](docs/integration-tests.md) before changing mobile behavior.
For changes and regressions spanning layers, add or update one shared scenario written with
`integrationTest { }` under `commonIntegrationTest/.../integration/features/<feature>/`. Extend
`integration/harness/` instead of duplicating scenarios or containers.
Run the Android connected and iOS simulator suites and report the scenario and result on each target.
Mark unavailable targets unverified. If shared integration coverage does not apply, explain why.
Keep the guide current whenever the infrastructure changes.

1. Add or update tests for ViewModel, repository and cache logic.
2. Run `:shared:testAndroidHostTest`.
3. Run `:shared:iosSimulatorArm64Test` when common or iOS code changed.
4. Run `:androidApp:assembleDebug` before a merge.
5. Check in Xcode any change to the native iOS integration.
6. Run `scripts/check-commits.sh` once the work is committed, before a push.
