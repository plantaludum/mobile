# Releases

A stable version of the Android app is published by starting the workflow
[`.github/workflows/release.yml`](../../.github/workflows/release.yml) by hand, on `main`. One run
computes the version number, builds and signs the production app, then creates the tag
`v<version>` and the [GitHub Release](https://github.com/plantaludum/mobile/releases) with the
notes and the APK. No file is edited for a version, and the workflow pushes no commit.

Nothing else publishes a version: a push to `main` only runs the
[checks](continuous-integration.md). The iOS app is not published.

## Publish a version

1. Wait until the checks `commits` and `android` of the last commit of `main` are green. The check
   `ios` is not required: the published app is the Android one.
2. Open *Actions* → *Release* → *Run workflow*, keep the branch `main`, and run. Or, from a
   terminal:

   ```sh
   gh workflow run release.yml --ref main
   ```

3. The summary of the run shows the version and the notes. When the run is green, the release is on
   the [releases page](https://github.com/plantaludum/mobile/releases), with the file
   `plantaludum-<version>.apk`.

### Rehearse first

A rehearsal runs every step except the last one: it creates no tag and no release. Tick
*Rehearsal* in the form, or:

```sh
gh workflow run release.yml --ref main -f rehearsal=true
```

The summary of the run shows the version and the notes that a publication would give. The signed
app is the artifact `apk`, at the bottom of the summary page. A rehearsal and the publication of
the same commit give the same version, the same version code and the same notes.

Rehearse before the first publication, after a change to the workflow, to `cliff.toml` or to the
[shrinking rules](#walk-through-of-the-shrunk-build), and whenever you want to read the notes
before they are public.

### The three jobs

| Job | What it does | What it can reach |
| --- | --- | --- |
| `plan` | Refuses what must not be published, computes the version, the version code and the notes | Reads the repository and the checks |
| `build` | Builds the production app, signs it, verifies the signature and the version | Reads the repository and the packages, and receives the release key |
| `publish` | Creates the tag and the release with the APK. Skipped in a rehearsal | Writes to the repository, and never receives the release key |

### What the workflow refuses

| Refusal | Why | What to do |
| --- | --- | --- |
| `A version is published from main only` | The run was started on another branch | Start it on `main` |
| `The check '<name>' never ran`, `is not finished` or `did not pass` | A version is published only from a commit that the checks `commits` and `android` verified | Wait for the checks, or fix the commit and publish the next one |
| `Nothing to publish` | No commit since the last version raises the number | Nothing: there is no new version to publish |
| `The repository variable … is empty`, `The secret … is empty` | A [setting of the repository](#settings-on-github) is missing | Create it |
| `The app is not signed with the release key` | The certificate of the APK is not the one of `RELEASE_CERT_SHA256` | Check the four secrets of the environment `release` |
| `The tag v<version> already exists` | The version was already published | Nothing |

The names `commits` and `android` are those of the jobs of `ci.yml`. When a job is renamed there,
change `REQUIRED_CHECKS` in the `plan` job too. Otherwise the workflow refuses every commit and
names the check it does not find.

A commit pushed to two branches has two runs of each check. All the runs of a required check must
have passed.

The check `ios` does not stop a publication, whether it failed, is still running or never ran.
Read it before you publish all the same: the shared code is the one of the Android app, and a
failure there can be a defect that the Android tests do not see. To require it again, add `ios` to
`REQUIRED_CHECKS`.

## How the version number is computed

`scripts/release-plan.sh` computes it from the commits added since the last version, with
[git-cliff](https://git-cliff.org) and the rules of [`cliff.toml`](../../cliff.toml). The last
version is the highest tag `v<major>.<minor>.<patch>` that the commit holds.

| Commits since the last version | Example after 0.3.1 |
| --- | --- |
| At least one `feat` | 0.4.0 |
| At least one breaking change, whatever its type | 0.4.0 |
| Only `fix`, `perf` or `revert` | 0.3.2 |
| Only `docs`, `chore`, `ci`, `test`, `build`, `style` or `refactor` | Nothing to publish |
| No version yet | 0.1.0, whatever the commits |

The highest raise among the commits applies.

While the major number is 0, a breaking change raises the minor number. The workflow never moves
the version to 1.0.0 by itself: that is a decision, which changes `breaking_always_bump_major` in
`cliff.toml` and the `app-delivery` spec together.

To see what the next version would be, run the script. It reads the repository and changes nothing
in it:

```sh
scripts/release-plan.sh
```

It prints the version, the version code and the notes, and writes them in `build/release-plan/`.
It accepts a commit and an output folder: `scripts/release-plan.sh <commit> <folder>`. It exits
with 0 when the plan is written, 1 when there is nothing to publish, and 2 when it could not make
the plan.

The script needs git-cliff 2.14.2 and refuses another version, because the number and the notes
depend on its behaviour. Install that version from its
[release page](https://github.com/orhun/git-cliff/releases/tag/v2.14.2), or with
`cargo install git-cliff --version 2.14.2 --locked`. To raise it, change the version in
`scripts/release-plan.sh`, in the step *Install git-cliff* of `ci.yml` and of `release.yml` with
the checksum of the new archive, then run the tests.

After a change to the script or to `cliff.toml`, run its tests. Add a case there first when you
find a history that the script judges wrongly:

```sh
scripts/release-plan-test.sh
```

### The version code

Android accepts an update only when its version code is higher than the installed one. The version
code is the number of commits that the published commit holds (`git rev-list --count`), so it rises
with every commit of `main` and no file holds it.

It needs the whole history: the script refuses a shallow clone. It also refuses a version code that
is not higher than the one of a published version, which happens only when the history of `main`
was rewritten. Never rewrite the history of `main` below a published version.

A build made outside the workflow carries the version `0.0.0-dev` and the version code `1`.

## The release notes

The notes of a version are generated from the same commits, and live on the releases page only:
the repository holds no changelog file. The notes of the first version only say that it is the
first version.

One line per commit, under a heading per type:

| Heading | Commits |
| --- | --- |
| Features | `feat` |
| Fixes | `fix` |
| Performance | `perf` |
| Reverted | `revert` |
| Other changes | A breaking change of another type |

A line is the description of the commit, after its scope in bold. A breaking change starts with
**Breaking**. The other commits do not appear. The notes hold no date, no commit hash and no
author, so the same history always gives the same text.

### Write a commit that reads well in the notes

The description of a `feat`, `fix`, `perf` or `revert` commit is published as it is. The
[commit rule](continuous-integration.md#the-commit-rule) checks its form, not its content.

- Describe what changes for a player, not what changes in the code:
  `feat(quiz): rename a quiz`, not `feat(quiz): add RenameQuizUseCase`.
- Choose the type for what a player gets. A `feat` raises the minor number and a `fix` the patch
  number. A change that a player cannot see is a `refactor`, a `chore` or a `test`, and stays out
  of the notes.
- Use the scope for the part of the app: `quiz`, `game`, `profile`, `auth`.
- Mark a breaking change with `!`, on the commit that makes it: `feat(auth)!: drop the legacy
  session store`.
- Write the subject of a `revert` as the description of the reverted commit: `revert: rename a quiz`.
- Keep the details, and the Linear issue, in the body. The body is not published.

A published version cannot be reworded. Rehearse to read the notes before they are public.

## The production build

The `build` job runs:

```sh
./gradlew :androidApp:assembleRelease \
  -Pbuildkonfig.flavor=prod \
  -Pplantaludum.version.name=<version> \
  -Pplantaludum.version.code=<version code> \
  -Pplantaludum.analytics.key=<usage statistics key>
```

The app reaches the production API and authentication server, reports the environment `prod`, and
sends usage statistics once the user consented. Its code is shrunk with R8.

The `release` build type signs with the release key when these four environment variables are set,
with the debug key when none is, and fails when only some are:

| Variable | Content |
| --- | --- |
| `PLANTALUDUM_RELEASE_KEYSTORE_FILE` | Path of the keystore file |
| `PLANTALUDUM_RELEASE_KEYSTORE_PASSWORD` | Password of the keystore |
| `PLANTALUDUM_RELEASE_KEY_ALIAS` | Alias of the key |
| `PLANTALUDUM_RELEASE_KEY_PASSWORD` | Password of the key |

On your machine, without these variables, the same build type gives a shrunk app signed with the
debug key, which a device accepts:

```sh
./gradlew :androidApp:assembleRelease
adb install -r androidApp/build/outputs/apk/release/androidApp-release.apk
```

Such a build cannot be published: the workflow verifies the certificate of the APK. It cannot
update a published install either, because its key differs.

### Walk-through of the shrunk build

R8 removes the code that nothing seems to call. A class reached only by reflection (dependency
injection, serialization, the database) can be removed by mistake. The `android` check builds the
shrunk app on every push, so a failure at build time is reported there. A failure at run time is
only found by using the app: no test runs the shrunk build.

Walk through the shrunk build after adding or raising a library that relies on reflection, and
after a change to `androidApp/proguard-rules.pro`:

1. Start the API and Keycloak, and an emulator, as the [README](../../README.md#run-locally)
   describes, then install the build of the section above.
2. Sign in.
3. Open the feed and a quiz.
4. Play a whole game, up to its result.
5. Create a quiz.
6. Open the profile.
7. Open the settings: the *About* entry reads "Version 0.0.0-dev".
8. Send a feedback.

When a step fails, read the crash with `adb logcat -s AndroidRuntime:E`. The names in it are
shortened by R8: `androidApp/build/outputs/mapping/release/mapping.txt` gives the original ones.
Add the keep rule to `androidApp/proguard-rules.pro` with the reason it exists, and build again.
The libraries ship their own rules: the file only holds what the app needs beyond them.

## The release key

Every version is signed with the same key. Android accepts an update only when it is signed with
the key of the installed app.

**If the key is lost, the installed apps can never be updated again.** A new key makes a new app
for the system: every player must uninstall the app, which erases its local data, then install the
new one. Nobody can recreate a lost key.

**If the key leaks, anyone can sign an update that a device accepts.** The only answer is a new
key, with the same cost for the players.

The key and its passwords are never written in the repository, in an issue or in a message.

### Create the key

Once, on the machine of the maintainer, outside any repository:

```sh
keytool -genkeypair -v \
  -keystore plantaludum-release.jks -storetype PKCS12 \
  -alias plantaludum -keyalg RSA -keysize 4096 -validity 10000
```

`keytool` asks for a password and for the name of the owner. A PKCS12 keystore has one password for
the file and for the key: the secrets `RELEASE_KEYSTORE_PASSWORD` and `RELEASE_KEY_PASSWORD` hold
the same value.

### Keep two copies

Keep the keystore file and its password in two places outside GitHub, which do not fail together:
for example the password manager of the maintainer, and an encrypted drive kept elsewhere. GitHub
is not a copy: a secret can be replaced, never read back.

After each copy, check that it opens:

```sh
keytool -list -keystore <copy of plantaludum-release.jks>
```

### The fingerprint of the certificate

The SHA-256 fingerprint of the certificate is public. It lets anyone check that an APK comes from
this project:

```
d0a8919cbfa329678f512c9f65ef35ec82fcb7f357323df3d3a421aa6fbd9f91
```

Read it from the keystore:

```sh
keytool -exportcert -alias plantaludum -keystore plantaludum-release.jks | openssl dgst -sha256 -r | cut -d ' ' -f 1
```

Check a downloaded APK against it. `apksigner` is in the `build-tools/<version>` folder of the
Android SDK:

```sh
apksigner verify --print-certs plantaludum-<version>.apk
```

The line `certificate SHA-256 digest` must hold the fingerprint above.

### Replace the key

Replace the key only when it is lost or leaked. Create a new key, replace the four secrets and
`RELEASE_CERT_SHA256`, update the fingerprint above, and say in the notes of the next version that
it must be installed after uninstalling the previous one.

## Settings on GitHub

The workflow needs these settings of the `mobile` repository. None is in the repository.

**The environment `release`** (*Settings* → *Environments*). Its *Deployment branches and tags*
rule is *Selected branches and tags*, with `main` only: a run on another branch, a pull request or
a fork cannot read its secrets. Only the `build` job names the environment. It holds four secrets:

| Secret | Content |
| --- | --- |
| `RELEASE_KEYSTORE_BASE64` | The keystore file, in base64 |
| `RELEASE_KEYSTORE_PASSWORD` | Password of the keystore |
| `RELEASE_KEY_ALIAS` | Alias of the key: `plantaludum` |
| `RELEASE_KEY_PASSWORD` | Password of the key |

Once the environment exists, from the folder that holds the keystore. `gh` asks for each value
without showing it:

```sh
base64 < plantaludum-release.jks | gh secret set RELEASE_KEYSTORE_BASE64 --env release --repo plantaludum/mobile
gh secret set RELEASE_KEYSTORE_PASSWORD --env release --repo plantaludum/mobile
gh secret set RELEASE_KEY_ALIAS --env release --repo plantaludum/mobile
gh secret set RELEASE_KEY_PASSWORD --env release --repo plantaludum/mobile
```

**Two repository variables** (*Settings* → *Secrets and variables* → *Actions* → *Variables*).
They are not secrets:

| Variable | Content |
| --- | --- |
| `RELEASE_CERT_SHA256` | The [fingerprint of the certificate](#the-fingerprint-of-the-certificate). Colons and uppercase letters are accepted |
| `ANALYTICS_KEY` | The PostHog project key of the [usage statistics](../analytics.md). It is public: every published app holds it |

```sh
gh variable set RELEASE_CERT_SHA256 --repo plantaludum/mobile --body <fingerprint>
gh variable set ANALYTICS_KEY --repo plantaludum/mobile --body <PostHog project key>
```

**A tag ruleset** (*Settings* → *Rules* → *Rulesets* → *New tag ruleset*): target the tags `v*`,
with *Restrict updates* and *Restrict deletions*. A published version then keeps pointing at the
commit it was built from. Creating a tag stays allowed: the workflow needs it.

Keep these properties of the workflow:

- Reference the four secrets in the `build` job only, and never in `ci.yml`.
- Give `contents: write` to the `publish` job only, and never check out the repository there.
- Keep the trigger `workflow_dispatch` alone: no push, no tag and no pull request starts it.
- Pass the values of the event to a script through `env:`, and pin each action to a commit SHA,
  as in [the continuous integration](continuous-integration.md#access-to-github-packages).

## Clean up a failed publication

A run that fails in `plan` or in `build` leaves nothing: start again once the cause is fixed.

In `publish`, `gh` creates a draft release, uploads the APK, then publishes the release, and GitHub
creates the tag at that moment. When a step fails before that, the job deletes the draft. If a
draft stays, for example because the run was cancelled, delete it by hand, then start again:

```sh
gh release list --repo plantaludum/mobile
gh release delete v<version> --yes --repo plantaludum/mobile
```

A published version stays published. When a version is broken, fix it with a `fix` commit and
publish the next version: it installs over the broken one. Do not delete a version that players
may have installed.

## Database migrations

**A migration of the local database that a published version holds is never edited.** A player who
installed that version already ran it, and Room never runs it again: an edit would only reach the
new installs, and the two groups of devices would hold different databases under the same version
number.

To correct a defect in a shipped migration, add a new migration, with its test and the exported
schema, as for any change of an entity.

A migration that no published version holds can still be edited. Once a version exists, its tag
tells which schemas were added since:

```sh
git diff --stat "$(git describe --tags --match 'v*' --abbrev=0)" -- shared/schemas
```
