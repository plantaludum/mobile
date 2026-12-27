<div align="center">

<img src="docs/images/icon.png" alt="" width="160">

# Plantaludum

[![Android 7.0 or later](https://img.shields.io/badge/Android-7.0%2B-34A853?logo=android&logoColor=white)](#android)
[![iOS 18.2 or later](https://img.shields.io/badge/iOS-18.2%2B-000000?logo=apple&logoColor=white)](#ios)
[![Kotlin 2.4](https://img.shields.io/badge/Kotlin-2.4-7F52FF?logo=kotlin&logoColor=white)](https://kotlinlang.org/docs/multiplatform.html)
[![Compose Multiplatform 1.11](https://img.shields.io/badge/Compose_Multiplatform-1.11-4285F4?logo=jetpackcompose&logoColor=white)](https://www.jetbrains.com/compose-multiplatform/)
[![License: GPL-3.0-only](https://img.shields.io/badge/license-GPL--3.0--only-4B662C)](LICENSE)
[![Feedback welcome](https://img.shields.io/badge/feedback-welcome-FFCC00)](#feedback)

</div>

**Learn to recognize the plants around you.** Play a photo quiz, compare
lookalikes and put a name to the flowers you see on your next walk.

![Plantaludum on Android: explore a quiz, identify a plant, compare species and review your results](docs/images/plantaludum.png)

## What you can do

- **Explore quizzes.** Browse collections from the community or search for a plant quiz by title.
- **Practice identification.** Choose a difficulty, switch between common and scientific names or play against the clock.
- **Learn from a mistake.** Compare the plant you picked with the correct answer, then replay the quiz.
- **Build your own collection.** Save your favorite quizzes, and create your own with a Plantaludum account.

You can start playing as a guest. Our longer-term goal is to help people
record what they observe in the field and share their discoveries with
others who care about biodiversity.

## Install

Download the latest Android version from the [releases](https://github.com/plantaludum/mobile/releases):
open the file `plantaludum-<version>.apk` on your device and allow the installation. A newer
version installs over the previous one and keeps your games. The
[releases page of the documentation](docs/delivery/releases.md#the-fingerprint-of-the-certificate)
tells how to check that a file comes from this project.

## Run locally

The Android and iOS apps share their Kotlin code and Compose Multiplatform
UI in [shared](shared/src/). This repository builds on its own, with the published API SDK. To
work on the SDK and the app together, clone the [Plantaludum API](https://github.com/plantaludum/api)
alongside this repository: Gradle then uses the sources of `../api/sdk`.

Install a JDK and Android SDK Platform 36. For GitHub Packages access, set
`gpr.user` and `gpr.key` in `~/.gradle/gradle.properties`, or supply
`GITHUB_ACTOR` and `GITHUB_TOKEN` through your environment. Start the API
on port 8081 and Keycloak on port 8095 using the API README.

### Android

Start an emulator, then run from the repository root:

```sh
adb reverse tcp:8095 tcp:8095
./gradlew :androidApp:installDebug
```

Open Plantaludum on the emulator. The development build reaches the API
at `10.0.2.2:8081` and Keycloak through the reverse port mapping.

### iOS

On macOS, open [iosApp.xcodeproj](iosApp/iosApp.xcodeproj) in Xcode,
select a simulator and run the app. Xcode builds the shared framework
through Gradle.

## Tests

Run the host tests first, then the platform suites on an Android emulator
and an Apple Silicon Mac with an iOS simulator:

```sh
./gradlew :shared:testAndroidHostTest
./gradlew :shared:connectedAndroidTest
./gradlew :shared:iosSimulatorArm64Test
```

GitHub runs the host and iOS suites on every push. The [delivery documentation](docs/delivery/README.md)
describes these checks, how to reproduce a failure, the commit message rule and how a version is
published.

The [development guidelines](AGENTS.md) and [integration test guide](docs/integration-tests.md)
cover the project's conventions. See [README screenshots](docs/screenshots.md)
to refresh the banner.

## Feedback

Plantaludum is not open to code contributions for now, but any feedback is
welcome. Report a bug, suggest an idea or ask a question in the
[issues](https://github.com/plantaludum/mobile/issues),
or use the feedback form in the app.

## Photo credits

The photos in Plantaludum come from plant observations in datasets published
on [GBIF](https://www.gbif.org/), the Global Biodiversity Information Facility.
The app credits each photo with its author and license.

The screenshots above use four of these observation photos, cropped to fit the
app and shared under [CC BY-SA](https://creativecommons.org/licenses/by-sa/):

- [Liverleaf](https://bs.plantnet.org/image/o/66625e15d413c1964c195c427bee82c697e9ceb4) — Christel Muri
- [Cowslip](https://bs.plantnet.org/image/o/b55c0f92e0339362e2fa4e53f7b1176639dea37b) — Lucie Ernoult
- [Cornflower](https://bs.plantnet.org/image/o/42fe0a676a4b1c858767278de19241283dd943b6) — Graziano
- [Bluebell](https://bs.plantnet.org/image/o/3d91ba561e0d5bd05ff65988da761661f3143024) — Christian Henkel

## License

The code is licensed under the [GNU General Public License, version 3 only](LICENSE)
(`GPL-3.0-only`). Third-party photographs and other assets retain their own licenses.
