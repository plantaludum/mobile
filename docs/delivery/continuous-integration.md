# Continuous integration

The workflow [`.github/workflows/ci.yml`](../../.github/workflows/ci.yml) verifies every commit
pushed to a branch of the repository, and every pull request opened from a fork. A pull request
opened from a branch of the repository shows the checks of the push of its last commit.

It reports after the push: it does not prevent a commit from reaching a branch.

## The three checks

| Check | What it verifies |
| --- | --- |
| `commits` | The messages of the new commits follow the [commit rule](#the-commit-rule). It first runs `shellcheck` on the scripts of the rule and of the [release plan](releases.md#how-the-version-number-is-computed), and their tests |
| `android` | The Android app builds, also with the [code shrinking of a published version](releases.md#the-production-build), and the shared tests that need no device pass |
| `ios` | The shared code builds for iOS, and the shared tests and the [integration scenarios](../integration-tests.md) pass on an iOS simulator |

`commits` examines only what the push adds:

| Event | Commits examined |
| --- | --- |
| Pull request from a fork | Those of the pull request |
| Push to an existing branch | Those added since the previous push |
| First push of a branch, or push that rewrites its history | Those that `main` does not hold |

A push that rewrites the history of `main` can leave no way to know which commits are new. The
check then fails instead of passing without examining anything.

`android` and `ios` also fail when their suite ends without a test result, and `ios` when no
integration scenario is in the results. The step `Require test results` prints how many tests ran.

The workflow does not verify:

- the integration scenarios on an Android emulator: run them locally, as the
  [integration test guide](../integration-tests.md#run) describes;
- the Xcode project `iosApp`: build it in Xcode after a change to the native iOS integration.

On a branch other than `main`, a new push cancels the run of the previous one. On `main`, every
push keeps its own result.

## Read a failure

Open the failing check from the commit or the pull request on GitHub, then the step in red.

- **Check the commit messages**: the log lists each rejected commit with the reason. See
  [Fix a rejected commit](#fix-a-rejected-commit).
- **Build the Android app and run the tests without a device**, or **Build the shared code for iOS
  and run the tests on a simulator**: search the log for `FAILED`. Gradle names each failing test
  or scenario there, or the task that does not compile. A failure of `:androidApp:minifyReleaseWithR8` is a
  shrinking error: see [the walk-through of the shrunk build](releases.md#walk-through-of-the-shrunk-build).
- **Require test results**: the suite ran nothing. Read the log of the step before it.
- **`Could not find org.plantaludum:plantaludum-api-kotlin-sdk`**, or an unresolved reference to
  something the SDK of your `api` checkout has: the app needs a version of the SDK that is not
  published. See [Publish a new version of the SDK](#publish-a-new-version-of-the-sdk).

When `android` or `ios` fails after its tests started, the run holds the HTML and XML reports as
the artifact `android-test-reports` or `ios-test-reports`, at the bottom of its *Summary* page.

A test that fails and then passes without any change is flaky. Run the job again once, and open an
issue for the test if it passes. The workflow never retries by itself, because a retry would hide
the defect.

## Reproduce locally

You need the tools of the [README](../../README.md#run-locally) with JDK 21, the version of the
workflow. `ios` also needs an Apple Silicon Mac with Xcode and an iOS simulator runtime. Run these
commands from the root of the repository.

The commit check, on the commits that `origin/main` does not hold:

```sh
git fetch origin main
scripts/check-commits.sh
```

It also accepts a range, such as `scripts/check-commits.sh HEAD~3..HEAD`. It exits with 0 when
every commit conforms, 1 when it rejects at least one, and 2 when it could not run.

The `android` check, then the `ios` check. Next to an `api` checkout, the option
`-Pplantaludum.api.sdk=published` gives the [SDK of the workflow](#the-api-sdk-of-a-build):

```sh
./gradlew :androidApp:assembleDebug :androidApp:assembleRelease :shared:testAndroidHostTest --rerun -Pplantaludum.api.sdk=published
./gradlew :shared:iosSimulatorArm64Test --rerun -Pplantaludum.api.sdk=published
```

`--rerun` runs the tests even when Gradle holds their result for the same sources.

One test class, without a device, then on the simulator:

```sh
./gradlew :shared:testAndroidHostTest --tests 'org.plantaludum.mobileapp.features.explore.presentation.feed.SpeciesCardLayoutTest'
./gradlew :shared:iosSimulatorArm64Test --tests 'org.plantaludum.mobileapp.integration.features.quiz-detail.QuizDetailRetryTest'
```

After a change to `scripts/check-commits.sh`, run its tests. Add a case there first when you find a
message that the rule judges wrongly:

```sh
scripts/check-commits-test.sh
```

The script and its tests are the ones of the `api` repository, except for the path of this page.
Make a change to the rule in both repositories.

After a change to `scripts/release-plan.sh` or to `cliff.toml`, run `scripts/release-plan-test.sh`.
It needs the version of git-cliff that [the releases page](releases.md#how-the-version-number-is-computed)
names.

## The commit rule

A commit message follows the
[conventional commits](https://www.conventionalcommits.org/en/v1.0.0/):

```
<type>(<scope>)!: <description>

<body>
```

- `<type>` is one of `feat`, `fix`, `docs`, `test`, `chore`, `refactor`, `perf`, `build`, `ci`,
  `style` and `revert`.
- `(<scope>)` is optional. It holds lowercase letters, digits and hyphens: a feature such as `quiz`
  or `my-quizzes`, or `navigation`, `auth`, `ci`.
- `!` is optional. It marks a breaking change.
- Exactly one space follows the colon, and the subject does not end with a space.
- The subject holds no Linear issue identifier. Put it in the body, on a line such as
  `Refs: PLANT-123`.
- An empty line separates the subject from the body.

| Accepted | |
| --- | --- |
| `feat(quiz): rename a quiz` | |
| `feat(auth)!: drop the legacy session store` | Breaking change |
| `revert: rename a quiz` | Revert, with the subject of the reverted commit |

| Rejected | Why |
| --- | --- |
| `Rename a quiz` | No type |
| `feature: rename a quiz` | Unknown type |
| `feat(Quiz): rename a quiz` | Uppercase letter in the scope |
| `feat(explore,search): rename a quiz` | Two scopes |
| `feat(quiz): rename a quiz (PLANT-123)` | Issue identifier in the subject |
| `Revert "feat(quiz): rename a quiz"` | Subject written by `git revert`: rewrite it |
| `fixup! feat(quiz): rename a quiz` | Commit to squash before pushing |

Merge commits are not examined.

Thirteen commits of `main` predate the rule and break it. They stay as they are: the check
examines new commits only.

## Fix a rejected commit

The last commit:

```sh
git commit --amend
```

An older commit of your branch: mark it `reword` in the list that opens, or `fixup` to merge a
`fixup!` commit into the one above it.

```sh
git rebase -i origin/main
```

Run `scripts/check-commits.sh` again, then push. If the branch was already pushed, use
`git push --force-with-lease`.

Do not rewrite a commit that is already on `main`. Its check stays red, and the next push is judged
on its own commits.

### Check before each push

Git can run the check for you. This hook is optional, and a clone does not install it. It applies to
every worktree of the clone:

```sh
hook="$(git rev-parse --git-path hooks)/pre-push"
printf '#!/bin/sh\nexec scripts/check-commits.sh\n' > "$hook"
chmod +x "$hook"
```

The command replaces an existing `pre-push` hook.

## The API SDK of a build

| `../api/sdk` | Option | SDK used |
| --- | --- | --- |
| Present | None | The sources of that checkout, whatever version `gradle/libs.versions.toml` names |
| Present | `-Pplantaludum.api.sdk=published` | The published version that `gradle/libs.versions.toml` names |
| Absent | Any | The published version that `gradle/libs.versions.toml` names |

Every build prints the one it uses, at the start of its output:

```
API SDK: sources of /path/to/api/sdk
API SDK: published version 0.21.0
```

The sources let you develop a change of the API and its counterpart in the app together, without
publishing anything. The workflow has no `api` checkout, so it always uses the published version. A
build can therefore pass on your machine and fail on GitHub. Before you push a change that needs
something new in the SDK, build with the published version:

```sh
./gradlew :androidApp:assembleDebug -Pplantaludum.api.sdk=published
```

### Publish a new version of the SDK

A change that touches both repositories lands in this order:

1. The change of the API, with the regenerated SDK, reaches `main` of `api`.
2. A tag `sdk-v<version>` on that commit publishes the SDK. `<version>` is the one at the top of
   `sdk/CHANGELOG.md` in `api`. The tag starts the workflow *Publish SDK to GitHub Packages*:

   ```sh
   git tag sdk-v<version> <commit>
   git push origin sdk-v<version>
   ```

3. In this repository, `plantaludum-apiSdk` in `gradle/libs.versions.toml` takes that version.
4. The change of the app is pushed.

If the app was pushed too early, publish the SDK, then run the failed jobs again. If the version
was not raised, raise it in a new commit.

## Access to GitHub Packages

The build downloads the API SDK and the GBIF client from GitHub Packages, which asks for a token
even for a public Maven package. The workflow uses the token that GitHub creates for each run and
that expires with it. The workflow limits this token to reading the repository and the packages, so
there is no secret to create, store or renew.

On your machine, Gradle reads `gpr.user` and `gpr.key` from `~/.gradle/gradle.properties`, or
`GITHUB_ACTOR` and `GITHUB_TOKEN` from the environment. `gpr.key` is a personal access token
(classic) with the scope `read:packages`. The error `Received status code 401` means that the token
is missing or expired.

The code of a pull request from a fork receives nothing more than the read-only token of its run.
Keep it that way:

- Never use the `pull_request_target` event. It gives the secrets of the repository and a token that
  can write to a run that a fork triggers.
- Reference no secret other than `GITHUB_TOKEN` in this workflow. It passes no usage statistics key
  either, so nothing is sent by the app it builds.
- Pass the values of the event to a script through `env:`, never with `${{ }}` inside `run:`. A
  branch name is text chosen by its author, and it would run as code.
- Pin each action to a commit SHA, with its version in a comment.

One setting on GitHub completes the workflow: the Actions settings of the `mobile` repository
require an approval before they run the workflow of any outside contributor.

## The macOS image of the `ios` check

The job runs on `macos-26`. The image is named by its version, and not `macos-latest`, so that a new
major version of Xcode arrives with a commit and not by surprise.

Raise it when the Kotlin version of the project supports the Xcode of the newer image:

1. Compare the Kotlin version of `gradle/libs.versions.toml` with the
   [compatibility table](https://kotlinlang.org/docs/multiplatform/multiplatform-compatibility-guide.html#version-compatibility),
   and the Xcode versions of the [runner images](https://github.com/actions/runner-images#available-images).
2. Change `runs-on` in the `ios` job, and push it on a branch.
3. Check that `ios` is green. Its step *List the simulators* prints the Xcode version and the
   devices of the image. Gradle chooses the device by itself.
